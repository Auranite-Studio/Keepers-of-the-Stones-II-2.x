package com.auranite.keepersofthestonesthree.elements.ice.server;

import static com.auranite.keepersofthestonesthree.combat.CombatTargets.canHit;
import static com.auranite.keepersofthestonesthree.combat.StoneAttributeModifiers.setModifier;

import com.auranite.abloom.handler.ElementDamageHandler;
import com.auranite.abloom.handler.ElementalCombatListener;
import com.auranite.abloom.init.AbloomModAttributes;
import com.auranite.abloom.init.AbloomModEffects;
import com.auranite.abloom.util.ElementType;
import com.auranite.keepersofthestonesthree.animation.AbilityAnimation;
import com.auranite.keepersofthestonesthree.elements.ice.item.IceSpearItem;
import com.auranite.keepersofthestonesthree.elements.ice.network.SyncIceStatePayload;
import com.auranite.keepersofthestonesthree.elements.ice.state.IceStoneState;
import com.auranite.keepersofthestonesthree.equipment.ElementalStoneCuriosHandler;
import com.auranite.keepersofthestonesthree.registry.Kots3Effects;
import com.auranite.keepersofthestonesthree.registry.Kots3Items;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;

public class IceStoneAbilityHandler {
    private static final String TAG_STATE = "Kots3IceState";
    private static final ResourceLocation SHRED_ID = ResourceLocation.parse("kots:ice_stone_shred");
    private static final ResourceLocation BUILDUP_ID = ResourceLocation.parse("kots:ice_stone_buildup");
    private static final ResourceLocation FREQUENCY_ID = ResourceLocation.parse("kots:ice_stone_frequency");
    private static final double BEAM_LENGTH = 8.0;
    private static final double BEAM_RADIUS = 0.65;
    private static final Map<UUID, IceStoneState> STATES = new HashMap<>();
    private static final Map<UUID, SyncIceStatePayload> LAST_SYNCED = new HashMap<>();
    private static final ThreadLocal<BeamDamage> BEAM_DAMAGE = new ThreadLocal<>();
    private static final ThreadLocal<FrozenHit> FROZEN_HIT = new ThreadLocal<>();
    private static final Map<DamageKey, FrozenHit> FROZEN_WEAPON_HITS = new HashMap<>();

    private record DamageKey(LivingEntity target, DamageSource source) {}

    private static final class FrozenHit {
        final ElementalCombatListener.Hit hit;
        boolean confirmed;

        FrozenHit(ElementalCombatListener.Hit hit) { this.hit = hit; }
    }

    private record BeamDamage(LivingEntity target, ServerPlayer attacker) {}

    private static IceStoneState getState(ServerPlayer player) {
        return STATES.computeIfAbsent(player.getUUID(), id -> {
            CompoundTag tag = player.getPersistentData().getCompound(TAG_STATE);
            return new IceStoneState(tag.getBoolean("StoneActive"), tag.getInt("FreezePoints"));
        });
    }

    private static void saveState(ServerPlayer player, IceStoneState state) {
        if (state.isStoneActive()) {
            CompoundTag tag = new CompoundTag();
            tag.putBoolean("StoneActive", true);
            tag.putInt("FreezePoints", state.getFreezePoints());
            player.getPersistentData().put(TAG_STATE, tag);
        } else {
            player.getPersistentData().remove(TAG_STATE);
        }
        syncState(player, state);
    }

    private static void syncState(ServerPlayer player, IceStoneState state) {
        SyncIceStatePayload previous = LAST_SYNCED.get(player.getUUID());
        if (previous != null && previous.stoneActive() == state.isStoneActive()
                && previous.freezePoints() == state.getFreezePoints()) return;
        SyncIceStatePayload payload = new SyncIceStatePayload(state.isStoneActive(), state.getFreezePoints());
        PacketDistributor.sendToPlayer(player, payload);
        LAST_SYNCED.put(player.getUUID(), payload);
    }

    private static boolean hasActiveStone(ServerPlayer player) {
        return player.isAlive() && !player.isSpectator()
                && ElementalStoneCuriosHandler.hasIceStoneEquipped(player);
    }

    private static IceStoneState updateActivation(ServerPlayer player) {
        IceStoneState state = getState(player);
        boolean casting = state.isAbilityActive();
        if (state.setStoneActive(hasActiveStone(player))) {
            if (casting) AbilityAnimation.FROST_BEAM.stop(player);
            saveState(player, state);
        } else {
            syncState(player, state);
        }
        updateModifiers(player, state.isStoneActive());
        return state;
    }

    private static void updateModifiers(ServerPlayer player, boolean active) {
        boolean frozen = active && player.level().getBiome(player.blockPosition()).value().getBaseTemperature() < 0.15F;
        setModifier(player, AbloomModAttributes.ICE_RES_SHRED, SHRED_ID, 0.075, active);
        setModifier(player, AbloomModAttributes.RESONANCE_ACCUMULATION_BUILDUP, BUILDUP_ID, 0.20, frozen);
        setModifier(player, AbloomModAttributes.RESONANCE_FREQUENCY_BONUS, FREQUENCY_ID, 100, frozen);
    }

    public static boolean tryUseFrostBeam(ServerPlayer player) {
        if (!player.getMainHandItem().is(Kots3Items.ICE_SPEAR.get())) return false;
        IceStoneState state = updateActivation(player);
        if (!state.startFrostBeam()) return false;
        saveState(player, state);
        AbilityAnimation.FROST_BEAM.play(player);
        player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.BREEZE_SHOOT,
                SoundSource.PLAYERS, 1.0F, 1.2F);
        return true;
    }

    public static boolean isApplyingFrostBeam(LivingEntity target, LivingEntity attacker) {
        BeamDamage damage = BEAM_DAMAGE.get();
        return damage != null && damage.target() == target && damage.attacker() == attacker;
    }

    public static float trackFrozenHit(ElementalCombatListener.Hit hit, Supplier<Float> next) {
        FrozenHit previous = FROZEN_HIT.get();
        FrozenHit current = hit.type() == ElementType.ICE && hit.target().hasEffect(AbloomModEffects.FREEZE)
                && hit.attacker() instanceof ServerPlayer player && hasActiveStone(player)
                && canHit(player, hit.target()) ? new FrozenHit(hit) : null;
        if (!hit.direct()) {
            DamageKey key = new DamageKey(hit.target(), hit.source());
            if (current == null) FROZEN_WEAPON_HITS.remove(key);
            else FROZEN_WEAPON_HITS.put(key, current);
            return next.get();
        }
        FROZEN_HIT.set(current);
        try {
            return next.get();
        } finally {
            if (previous == null) FROZEN_HIT.remove();
            else FROZEN_HIT.set(previous);
        }
    }

    /** Both threshold and shattered ice resonance award two points. */
    public static void onIceResonance(LivingEntity attacker, LivingEntity target) {
        if (attacker instanceof ServerPlayer player && canHit(player, target)) {
            IceStoneState state = updateActivation(player);
            if (state.recordIceResonance()) saveState(player, state);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void beforeDamage(LivingDamageEvent.Pre event) {
        if (event.getSource().getEntity() instanceof LivingEntity attacker && attacker.hasEffect(Kots3Effects.DEEP_FREEZE)) {
            event.setNewDamage(event.getNewDamage() * 0.9F);
        }
    }

    @SubscribeEvent
    public void afterDamage(LivingDamageEvent.Post event) {
        FrozenHit frozen = FROZEN_WEAPON_HITS.remove(new DamageKey(event.getEntity(), event.getSource()));
        if (frozen == null) frozen = FROZEN_HIT.get();
        if (event.getNewDamage() > 0 && frozen != null && !frozen.confirmed
                && frozen.hit.target() == event.getEntity() && frozen.hit.source() == event.getSource()) {
            frozen.confirmed = true;
            ServerPlayer player = (ServerPlayer) frozen.hit.attacker();
            IceStoneState state = updateActivation(player);
            if (state.recordFrozenHit()) saveState(player, state);
        }
        if (event.getNewDamage() > 0 && event.getSource().getEntity() instanceof ServerPlayer player
                && isApplyingFrostBeam(event.getEntity(), player)) {
            event.getEntity().addEffect(new MobEffectInstance(Kots3Effects.DEEP_FREEZE, 100, 0), player);
        }
    }

    private static void emitFrostBeam(ServerPlayer player, boolean damagePulse) {
        var level = player.serverLevel();
        Vec3 origin = player.getEyePosition();
        Vec3 end = level.clip(new ClipContext(origin, origin.add(player.getLookAngle().scale(BEAM_LENGTH)),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getLocation();
        Vec3 stream = end.subtract(origin);
        if (stream.lengthSqr() < 0.000001) return;
        Vec3 direction = stream.normalize();
        for (double distance = 0.4; distance < stream.length(); distance += 0.4) {
            Vec3 point = origin.add(direction.scale(distance));
            level.sendParticles(ParticleTypes.SNOWFLAKE, point.x, point.y, point.z, 2, 0.12, 0.12, 0.12, 0.01);
        }
        if (!damagePulse) return;
        LivingEntity firstHit = null;
        for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class,
                new AABB(origin, end).inflate(BEAM_RADIUS), entity -> entity.isAlive() && canHit(player, entity))) {
            AABB hitbox = target.getBoundingBox().inflate(BEAM_RADIUS);
            if ((!hitbox.contains(origin) && hitbox.clip(origin, end).isEmpty()) || !player.hasLineOfSight(target)) continue;
            if (firstHit == null) firstHit = target;
            BeamDamage previous = BEAM_DAMAGE.get();
            BEAM_DAMAGE.set(new BeamDamage(target, player));
            try {
                ElementDamageHandler.dealElementDamage(target, ElementType.ICE,
                        IceSpearItem.BASE_ATTACK_DAMAGE * IceStoneState.DAMAGE_MULTIPLIER, 0.0F, player, false);
            } finally {
                if (previous == null) BEAM_DAMAGE.remove();
                else BEAM_DAMAGE.set(previous);
            }
        }
        if (firstHit != null) {
            level.playSound(null, firstHit.blockPosition(), SoundEvents.AMETHYST_CLUSTER_BREAK,
                    SoundSource.PLAYERS, 0.8F, 1.2F);
        }
    }

    private static void cancelAbility(ServerPlayer player, IceStoneState state) {
        if (state.isAbilityActive()) AbilityAnimation.FROST_BEAM.stop(player);
        state.cancelAbility();
    }

    @SubscribeEvent
    public void onPlayerTick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player)) return;
        IceStoneState state = updateActivation(player);
        if (!state.isAbilityActive()) return;
        if (!player.getMainHandItem().is(Kots3Items.ICE_SPEAR.get())) {
            cancelAbility(player, state);
            return;
        }
        boolean pulse = state.tickAbility();
        if (pulse || player.tickCount % 2 == 0) emitFrostBeam(player, pulse);
        if (player.tickCount % 10 == 0) {
            player.serverLevel().playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME,
                    SoundSource.PLAYERS, 0.5F, 1.8F);
        }
        if (!state.isAbilityActive()) AbilityAnimation.FROST_BEAM.stop(player);
    }

    @SubscribeEvent
    public void onPlayerLogin(PlayerEvent.PlayerLoggedInEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            LAST_SYNCED.remove(player.getUUID());
            updateActivation(player);
        }
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public void onPlayerDeath(LivingDeathEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            IceStoneState state = getState(player);
            cancelAbility(player, state);
            state.setStoneActive(false);
            saveState(player, state);
            updateModifiers(player, false);
            STATES.remove(player.getUUID());
            LAST_SYNCED.remove(player.getUUID());
        }
    }

    @SubscribeEvent
    public void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            cancelAbility(player, getState(player));
            updateModifiers(player, false);
            STATES.remove(player.getUUID());
            LAST_SYNCED.remove(player.getUUID());
        }
    }

    @SubscribeEvent
    public void onPlayerClone(PlayerEvent.Clone event) {
        STATES.remove(event.getEntity().getUUID());
        LAST_SYNCED.remove(event.getEntity().getUUID());
        if (!event.isWasDeath() && event.getOriginal().getPersistentData().contains(TAG_STATE)) {
            event.getEntity().getPersistentData().put(TAG_STATE,
                    event.getOriginal().getPersistentData().getCompound(TAG_STATE).copy());
        } else {
            event.getEntity().getPersistentData().remove(TAG_STATE);
        }
    }

    @SubscribeEvent
    public void onDimensionChange(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            cancelAbility(player, getState(player));
            LAST_SYNCED.remove(player.getUUID());
            updateActivation(player);
        }
    }

    @SubscribeEvent
    public void onServerTick(ServerTickEvent.Post event) {
        FROZEN_WEAPON_HITS.clear();
    }

    @SubscribeEvent
    public void onServerStopped(ServerStoppedEvent event) {
        STATES.clear();
        LAST_SYNCED.clear();
        BEAM_DAMAGE.remove();
        FROZEN_HIT.remove();
        FROZEN_WEAPON_HITS.clear();
    }
}
