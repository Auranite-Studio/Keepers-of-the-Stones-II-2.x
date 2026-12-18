package com.auranite.keepersofthestonesthree.elements.lightning.server;

import static com.auranite.keepersofthestonesthree.combat.CombatTargets.canHit;
import static com.auranite.keepersofthestonesthree.combat.StoneAttributeModifiers.setModifier;

import com.auranite.abloom.handler.ElementDamageHandler;
import com.auranite.abloom.handler.ElementalCombatListener.Hit;
import com.auranite.abloom.init.AbloomModAttributes;
import com.auranite.abloom.util.ElementType;
import com.auranite.keepersofthestonesthree.animation.AbilityAnimation;
import com.auranite.keepersofthestonesthree.elements.lightning.item.LightningFalchionItem;
import com.auranite.keepersofthestonesthree.elements.lightning.network.SyncLightningStatePayload;
import com.auranite.keepersofthestonesthree.elements.lightning.state.LightningStoneState;
import com.auranite.keepersofthestonesthree.equipment.ElementalStoneCuriosHandler;
import com.auranite.keepersofthestonesthree.registry.Kots3Effects;
import com.auranite.keepersofthestonesthree.registry.Kots3Items;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Supplier;

public class LightningStoneAbilityHandler {
    private static final String TAG_STATE = "Kots3LightningState";
    private static final ResourceLocation CRIT_ID = ResourceLocation.parse("kots:lightning_stone_crit");
    private static final ResourceLocation WEATHER_ID = ResourceLocation.parse("kots:lightning_stone_weather");
    private static final double RANGE = 8.0;
    private static final Map<UUID, LightningStoneState> STATES = new HashMap<>();
    private static final Map<UUID, SyncLightningStatePayload> LAST_SYNCED = new HashMap<>();
    private static final Map<DamageKey, ServerPlayer> DOUBLE_CRITICAL_HITS = new HashMap<>();
    private static final ThreadLocal<Discharge> DISCHARGE = new ThreadLocal<>();

    private record DamageKey(LivingEntity target, DamageSource source) {}
    private record Discharge(LivingEntity target, ServerPlayer attacker) {}

    private static LightningStoneState getState(ServerPlayer player) {
        return STATES.computeIfAbsent(player.getUUID(), id -> {
            CompoundTag tag = player.getPersistentData().getCompound(TAG_STATE);
            return new LightningStoneState(tag.getBoolean("StoneActive"), tag.getInt("Charge"));
        });
    }

    private static void saveState(ServerPlayer player, LightningStoneState state) {
        if (state.isStoneActive()) {
            CompoundTag tag = new CompoundTag();
            tag.putBoolean("StoneActive", true);
            tag.putInt("Charge", state.getCharge());
            player.getPersistentData().put(TAG_STATE, tag);
        } else {
            player.getPersistentData().remove(TAG_STATE);
        }
        syncState(player, state);
    }

    private static void syncState(ServerPlayer player, LightningStoneState state) {
        SyncLightningStatePayload payload = new SyncLightningStatePayload(state.isStoneActive(), state.getCharge());
        if (payload.equals(LAST_SYNCED.get(player.getUUID()))) return;
        PacketDistributor.sendToPlayer(player, payload);
        LAST_SYNCED.put(player.getUUID(), payload);
    }

    private static boolean hasActiveStone(ServerPlayer player) {
        return player.isAlive() && !player.isSpectator()
                && ElementalStoneCuriosHandler.hasLightningStoneEquipped(player);
    }

    private static void updateModifiers(ServerPlayer player, boolean active) {
        setModifier(player, AbloomModAttributes.CRIT_CHANCE, CRIT_ID, 0.72, active);
        setModifier(player, AbloomModAttributes.ELECTRIC_DMG_BONUS, WEATHER_ID, 0.07,
                active && (player.level().isRaining() || player.level().isThundering()));
    }

    private static LightningStoneState updateActivation(ServerPlayer player) {
        LightningStoneState state = getState(player);
        if (state.setStoneActive(hasActiveStone(player))) saveState(player, state);
        else syncState(player, state);
        updateModifiers(player, state.isStoneActive());
        return state;
    }

    public static boolean isApplyingDischarge(LivingEntity target, LivingEntity attacker) {
        Discharge discharge = DISCHARGE.get();
        return discharge != null && discharge.target() == target && discharge.attacker() == attacker;
    }

    public static float trackHit(Hit hit, Supplier<Float> next) {
        DamageKey key = new DamageKey(hit.target(), hit.source());
        DOUBLE_CRITICAL_HITS.remove(key);
        try {
            return next.get();
        } finally {
            if (hit.direct()) DOUBLE_CRITICAL_HITS.remove(key);
        }
    }

    public static void recordCritical(Hit hit, boolean doubleCritical) {
        if (doubleCritical && hit.attacker() instanceof ServerPlayer player && hasActiveStone(player)
                && canHit(player, hit.target()) && !isApplyingDischarge(hit.target(), player)) {
            DOUBLE_CRITICAL_HITS.put(new DamageKey(hit.target(), hit.source()), player);
        }
    }

    public static void onElectricResonance(LivingEntity attacker, LivingEntity target) {
        if (attacker instanceof ServerPlayer player && hasActiveStone(player) && canHit(player, target)
                && !isApplyingDischarge(target, player)) {
            LightningStoneState state = updateActivation(player);
            if (state.recordElectricResonance()) saveState(player, state);
        }
    }

    @SubscribeEvent
    public void afterDamage(LivingDamageEvent.Post event) {
        ServerPlayer player = DOUBLE_CRITICAL_HITS.remove(new DamageKey(event.getEntity(), event.getSource()));
        if (event.getNewDamage() <= 0) return;
        if (player != null) {
            LightningStoneState state = updateActivation(player);
            if (state.recordDoubleCritical()) saveState(player, state);
        }
        if (event.getSource().getEntity() instanceof ServerPlayer attacker
                && isApplyingDischarge(event.getEntity(), attacker)) {
            event.getEntity().addEffect(new MobEffectInstance(Kots3Effects.CURRENT_CONDUCTOR, 140), attacker);
        }
    }

    /** Select the nearest living entity before the first wall. */
    private static LivingEntity findTarget(ServerPlayer player) {
        Vec3 origin = player.getEyePosition();
        Vec3 end = player.level().clip(new ClipContext(origin, origin.add(player.getLookAngle().scale(RANGE)),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player)).getLocation();
        LivingEntity closest = null;
        double distance = origin.distanceToSqr(end);
        for (LivingEntity target : player.level().getEntitiesOfClass(LivingEntity.class, new AABB(origin, end).inflate(1),
                entity -> entity != player && entity.isAlive() && !entity.isSpectator() && entity.isPickable())) {
            AABB box = target.getBoundingBox().inflate(target.getPickRadius());
            Vec3 point = box.contains(origin) ? origin : box.clip(origin, end).orElse(null);
            if (point != null && origin.distanceToSqr(point) < distance) {
                distance = origin.distanceToSqr(point);
                closest = target;
            }
        }
        return closest;
    }

    public static boolean tryUseDischarge(ServerPlayer player) {
        LivingEntity target = findTarget(player);
        return target != null && tryUseDischarge(player, target);
    }

    public static boolean tryUseDischarge(ServerPlayer player, LivingEntity target) {
        if (!player.getMainHandItem().is(Kots3Items.LIGHTNING_FALCHION.get()) || !hasActiveStone(player)
                || !target.isAlive() || target instanceof ArmorStand || target.level() != player.level()
                || !canHit(player, target) || !player.hasLineOfSight(target)
                || target.getBoundingBox().distanceToSqr(player.getEyePosition()) > RANGE * RANGE) return false;
        LightningStoneState state = updateActivation(player);
        if (!state.spendCharge()) return false;
        saveState(player, state);
        AbilityAnimation.DISCHARGE.play(player);

        // A visual bolt avoids vanilla fire, extra physical damage and mob transformations.
        LightningBolt bolt = EntityType.LIGHTNING_BOLT.create(player.serverLevel());
        if (bolt != null) {
            bolt.moveTo(target.position());
            bolt.setVisualOnly(true);
            player.serverLevel().addFreshEntity(bolt);
        }
        Discharge previous = DISCHARGE.get();
        DISCHARGE.set(new Discharge(target, player));
        int invulnerableTime = target.invulnerableTime;
        try {
            target.invulnerableTime = 0;
            ElementDamageHandler.dealElementDamage(target, ElementType.ELECTRIC,
                    LightningFalchionItem.BASE_ATTACK_DAMAGE * LightningStoneState.DAMAGE_MULTIPLIER, 0, player, false);
        } finally {
            target.invulnerableTime = Math.max(invulnerableTime, target.invulnerableTime);
            if (previous == null) DISCHARGE.remove();
            else DISCHARGE.set(previous);
        }
        return true;
    }

    private static boolean handleInteraction(Player player, InteractionHand hand, Entity entity) {
        if (hand != InteractionHand.MAIN_HAND || !player.getMainHandItem().is(Kots3Items.LIGHTNING_FALCHION.get())
                || !player.isAlive() || player.isSpectator() || !(entity instanceof LivingEntity target)
                || target instanceof ArmorStand) return false;
        if (!player.isUsingItem()) {
            player.startUsingItem(hand);
            if (player instanceof ServerPlayer serverPlayer) tryUseDischarge(serverPlayer, target);
        }
        return true;
    }

    @SubscribeEvent
    public void onEntityInteractSpecific(PlayerInteractEvent.EntityInteractSpecific event) {
        if (handleInteraction(event.getEntity(), event.getHand(), event.getTarget())) {
            event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide));
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void onEntityInteract(PlayerInteractEvent.EntityInteract event) {
        if (handleInteraction(event.getEntity(), event.getHand(), event.getTarget())) {
            event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide));
            event.setCanceled(true);
        }
    }

    @SubscribeEvent
    public void onPlayerTick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player) updateActivation(player);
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
            LightningStoneState state = getState(player);
            state.setStoneActive(false);
            saveState(player, state);
            clearPlayer(player);
        }
    }

    private static void clearPlayer(ServerPlayer player) {
        updateModifiers(player, false);
        STATES.remove(player.getUUID());
        LAST_SYNCED.remove(player.getUUID());
        DOUBLE_CRITICAL_HITS.values().removeIf(attacker -> attacker == player);
    }

    @SubscribeEvent
    public void onPlayerLogout(PlayerEvent.PlayerLoggedOutEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) clearPlayer(player);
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
            LAST_SYNCED.remove(player.getUUID());
            updateActivation(player);
        }
    }

    @SubscribeEvent
    public void onServerTick(ServerTickEvent.Post event) {
        DOUBLE_CRITICAL_HITS.clear();
    }

    @SubscribeEvent
    public void onServerStopped(ServerStoppedEvent event) {
        STATES.clear();
        LAST_SYNCED.clear();
        DOUBLE_CRITICAL_HITS.clear();
        DISCHARGE.remove();
    }
}
