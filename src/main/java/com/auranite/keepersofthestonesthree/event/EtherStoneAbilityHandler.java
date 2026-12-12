package com.auranite.keepersofthestonesthree.event;

import com.auranite.abloom.handler.ElementDamageHandler;
import com.auranite.abloom.init.AbloomModAttributes;
import com.auranite.abloom.util.ElementType;
import com.auranite.abloom.util.ElementalWeaponUtils;
import com.auranite.abloom.util.IElementalType;
import com.auranite.keepersofthestonesthree.ability.EtherStoneState;
import com.auranite.keepersofthestonesthree.item.Kots3Items;
import com.auranite.keepersofthestonesthree.network.SyncEtherEnergyPayload;
import net.minecraft.core.Holder;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.level.Level;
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
import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Supplier;

public class EtherStoneAbilityHandler {
    private static final String TAG_STATE = "Kots3EtherState";
    private static final ResourceLocation FREQUENCY_ID = ResourceLocation.parse("kots:ether_stone_frequency");
    private static final ResourceLocation OVERWORLD_DAMAGE_ID = ResourceLocation.parse("kots:ether_stone_overworld_damage");
    private static final ResourceLocation OTHER_DAMAGE_ID = ResourceLocation.parse("kots:ether_stone_other_damage");
    private static final ResourceLocation BUILDUP_ID = ResourceLocation.parse("kots:ether_stone_buildup");
    private static final ResourceLocation CRIT_CHANCE_ID = ResourceLocation.parse("kots:ether_stone_critical_chance");
    private static final Map<UUID, EtherStoneState> STATES = new HashMap<>();
    private static final Map<UUID, SyncEtherEnergyPayload> LAST_SYNCED = new HashMap<>();
    private static final Map<DamageKey, Attack> PENDING_HITS = new HashMap<>();
    private static final Set<UUID> RESERVED_STRIKES = new HashSet<>();
    private static final ThreadLocal<Attack> CURRENT_ATTACK = new ThreadLocal<>();

    private record DamageKey(LivingEntity target, DamageSource source) {}

    private static final class Attack {
        final LivingEntity target;
        final ServerPlayer player;
        final EtherStoneState state;
        boolean etherDamage;
        boolean strikeReserved;
        boolean completed;
        int resonances;

        Attack(LivingEntity target, ServerPlayer player) {
            this.target = target;
            this.player = player;
            this.state = updateActivation(player);
        }
    }

    private static EtherStoneState getState(ServerPlayer player) {
        return STATES.computeIfAbsent(player.getUUID(), id -> {
            CompoundTag tag = player.getPersistentData().getCompound(TAG_STATE);
            return new EtherStoneState(tag.getBoolean("StoneActive"), tag.getInt("EtherEnergy"), tag.getBoolean("StrikeArmed"));
        });
    }

    private static boolean hasActiveStone(ServerPlayer player) {
        return player.isAlive() && !player.isSpectator()
                && ElementalStoneCuriosHandler.hasEtherStoneEquipped(player);
    }

    private static EtherStoneState updateActivation(ServerPlayer player) {
        EtherStoneState state = getState(player);
        if (state.setStoneActive(hasActiveStone(player))) saveState(player, state);
        else syncEnergy(player, state);
        updateModifiers(player, state.isStoneActive());
        return state;
    }

    private static void saveState(ServerPlayer player, EtherStoneState state) {
        if (state.isStoneActive()) {
            if (RESERVED_STRIKES.contains(player.getUUID())) return;
            CompoundTag tag = new CompoundTag();
            tag.putBoolean("StoneActive", true);
            tag.putInt("EtherEnergy", state.getEnergy());
            tag.putBoolean("StrikeArmed", state.isStrikeArmed());
            player.getPersistentData().put(TAG_STATE, tag);
        } else {
            player.getPersistentData().remove(TAG_STATE);
        }
        syncEnergy(player, state);
    }

    private static void updateModifiers(ServerPlayer player, boolean active) {
        boolean overworld = player.level().dimension().equals(Level.OVERWORLD);
        setModifier(player, AbloomModAttributes.RESONANCE_FREQUENCY_BONUS, FREQUENCY_ID, 45, active);
        setModifier(player, AbloomModAttributes.ETHER_DMG_BONUS, OVERWORLD_DAMAGE_ID, 0.20, active && overworld);
        setModifier(player, AbloomModAttributes.ETHER_DMG_BONUS, OTHER_DAMAGE_ID, 0.40, active && !overworld);
        setModifier(player, AbloomModAttributes.RESONANCE_ACCUMULATION_BUILDUP, BUILDUP_ID, 0.40, active && overworld);
        setModifier(player, AbloomModAttributes.CRIT_CHANCE, CRIT_CHANCE_ID, 0.12, active && !overworld);
    }

    private static void setModifier(ServerPlayer player, Holder<Attribute> attribute, ResourceLocation id,
                                    double amount, boolean enabled) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance == null) return;
        if (enabled) {
            if (!instance.hasModifier(id)) instance.addTransientModifier(new AttributeModifier(id, amount, AttributeModifier.Operation.ADD_VALUE));
        } else {
            instance.removeModifier(id);
        }
    }

    /** Keep the resolved Abloom element until the corresponding Post event confirms health damage. */
    public static float trackWeaponDamage(LivingEntity target, DamageSource source, Supplier<Float> action) {
        if (!(source.getEntity() instanceof ServerPlayer player) || !hasActiveStone(player) || !canHit(player, target)) {
            return withoutAttackContext(action);
        }
        Attack attack = new Attack(target, player);
        Attack previous = CURRENT_ATTACK.get();
        CURRENT_ATTACK.set(attack);
        try {
            float result = action.get();
            if (attack.etherDamage) {
                Attack replaced = PENDING_HITS.put(new DamageKey(target, source), attack);
                if (replaced != null) cancelAttack(replaced);
            }
            return result;
        } catch (RuntimeException | Error failure) {
            cancelAttack(attack);
            throw failure;
        } finally {
            restoreContext(previous);
        }
    }

    public static void trackDirectDamage(Entity target, IElementalType type, Entity attacker, float amount, Runnable action) {
        if (!(target instanceof LivingEntity livingTarget) || !(attacker instanceof ServerPlayer player)
                || type != ElementType.ETHER || !hasActiveStone(player) || !canHit(player, livingTarget)) {
            withoutAttackContext(() -> {
                action.run();
                return null;
            });
            return;
        }
        Attack attack = new Attack(livingTarget, player);
        attack.etherDamage = true;
        if (amount > 0 && Float.isFinite(amount)) reserveStrike(attack);
        Attack previous = CURRENT_ATTACK.get();
        CURRENT_ATTACK.set(attack);
        try {
            action.run();
        } finally {
            restoreContext(previous);
            if (!attack.completed) cancelAttack(attack);
        }
    }

    private static void restoreContext(Attack previous) {
        if (previous == null) CURRENT_ATTACK.remove();
        else CURRENT_ATTACK.set(previous);
    }

    private static <T> T withoutAttackContext(Supplier<T> action) {
        Attack previous = CURRENT_ATTACK.get();
        if (previous == null) return action.get();
        CURRENT_ATTACK.remove();
        try {
            return action.get();
        } finally {
            restoreContext(previous);
        }
    }

    /** Abloom has already resolved stages, enchantments and prismatic conversion at this point. */
    public static boolean prepareWeaponStrike(LivingEntity target, IElementalType type) {
        Attack attack = CURRENT_ATTACK.get();
        if (attack == null || attack.target != target) return false;
        attack.etherDamage = type == ElementType.ETHER;
        if (attack.etherDamage) reserveStrike(attack);
        return attack.strikeReserved;
    }

    private static void reserveStrike(Attack attack) {
        if (attack.state.isStrikeArmed() && attack.player.getMainHandItem().is(Kots3Items.ETHER_GLAIVE.get())
                && RESERVED_STRIKES.add(attack.player.getUUID())) {
            attack.strikeReserved = true;
        }
    }

    private static void releaseReservation(Attack attack) {
        if (attack.strikeReserved) RESERVED_STRIKES.remove(attack.player.getUUID());
    }

    public static boolean tryToggleStrike(ServerPlayer player) {
        if (!player.getMainHandItem().is(Kots3Items.ETHER_GLAIVE.get()) || RESERVED_STRIKES.contains(player.getUUID())) return false;
        EtherStoneState state = updateActivation(player);
        boolean changed = state.isStrikeArmed() ? state.cancelStrike() : state.armStrike();
        if (changed) saveState(player, state);
        return changed;
    }

    public static boolean isApplyingEtherStrike(LivingEntity target, LivingEntity attacker) {
        Attack attack = CURRENT_ATTACK.get();
        return attack != null && attack.strikeReserved && attack.target == target && attack.player == attacker;
    }

    public static boolean isApplyingEtherStrike() {
        Attack attack = CURRENT_ATTACK.get();
        return attack != null && attack.strikeReserved;
    }

    public static float applyDirectStrike(LivingEntity target, LivingEntity attacker, IElementalType type, float damage) {
        if (!isApplyingEtherStrike(target, attacker) || type != ElementType.ETHER) return damage;
        float frequency = ElementalWeaponUtils.getResonanceFrequency(attacker.getMainHandItem())
                + (float) attacker.getAttributeValue(AbloomModAttributes.RESONANCE_FREQUENCY_BONUS);
        return ElementDamageHandler.triggerShatteredResonanceExplosion(target, type, damage, frequency, attacker);
    }

    public static void onEtherResonance(LivingEntity attacker, LivingEntity target) {
        if (!(attacker instanceof ServerPlayer player) || !canHit(player, target)) return;
        EtherStoneState state = updateActivation(player);
        if (!state.isStoneActive()) return;
        Attack attack = CURRENT_ATTACK.get();
        if (attack != null && attack.player == player && attack.target == target && attack.etherDamage) {
            attack.resonances++;
        } else {
            if (state.restoreEnergy(EtherStoneState.RESONANCE_ENERGY)) saveState(player, state);
        }
    }

    private static void cancelAttack(Attack attack) {
        if (attack.completed) return;
        attack.completed = true;
        releaseReservation(attack);
        saveState(attack.player, attack.state);
    }

    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public void beforeDamage(LivingDamageEvent.Pre event) {
        if (event.getSource().getEntity() instanceof ServerPlayer player) updateActivation(player);
    }

    @SubscribeEvent
    public void afterDamage(LivingDamageEvent.Post event) {
        Attack attack = PENDING_HITS.remove(new DamageKey(event.getEntity(), event.getSource()));
        if (attack == null) {
            Attack current = CURRENT_ATTACK.get();
            if (current != null && current.target == event.getEntity() && current.player == event.getSource().getEntity()) attack = current;
        }
        if (attack == null || attack.completed || !attack.etherDamage) return;
        if (event.getNewDamage() <= 0 || !hasActiveStone(attack.player) || !canHit(attack.player, attack.target)) {
            cancelAttack(attack);
            return;
        }
        attack.completed = true;
        releaseReservation(attack);
        if (attack.strikeReserved) {
            attack.state.triggerStrike();
        } else {
            if (attack.resonances > 0) attack.state.restoreEnergy((int) Math.min(EtherStoneState.MAX_ENERGY,
                    (long) attack.resonances * EtherStoneState.RESONANCE_ENERGY));
            attack.state.restoreEnergy(EtherStoneState.HIT_ENERGY);
        }
        saveState(attack.player, attack.state);
    }

    private static boolean canHit(ServerPlayer player, LivingEntity target) {
        return target != player && !target.isSpectator()
                && !player.isAlliedTo(target) && !target.isAlliedTo(player)
                && !player.isPassengerOfSameVehicle(target)
                && (!(target instanceof ServerPlayer other) || player.canHarmPlayer(other))
                && (!(target instanceof TamableAnimal pet) || !player.getUUID().equals(pet.getOwnerUUID()));
    }

    private static void clearPending(UUID playerId) {
        Iterator<Attack> iterator = PENDING_HITS.values().iterator();
        while (iterator.hasNext()) {
            Attack attack = iterator.next();
            if (attack.player.getUUID().equals(playerId)) {
                iterator.remove();
                cancelAttack(attack);
            }
        }
    }

    private static void syncEnergy(ServerPlayer player, EtherStoneState state) {
        if (state.isStoneActive() && RESERVED_STRIKES.contains(player.getUUID())) return;
        SyncEtherEnergyPayload previous = LAST_SYNCED.get(player.getUUID());
        if (previous != null && previous.stoneActive() == state.isStoneActive() && previous.energy() == state.getEnergy()
                && previous.strikeArmed() == state.isStrikeArmed()) return;
        SyncEtherEnergyPayload payload = new SyncEtherEnergyPayload(state.isStoneActive(), state.getEnergy(), state.isStrikeArmed());
        PacketDistributor.sendToPlayer(player, payload);
        LAST_SYNCED.put(player.getUUID(), payload);
    }

    @SubscribeEvent
    public void onServerTick(ServerTickEvent.Post event) {
        for (Attack attack : PENDING_HITS.values()) cancelAttack(attack);
        PENDING_HITS.clear();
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
            clearPending(player.getUUID());
            EtherStoneState state = getState(player);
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
            clearPending(player.getUUID());
            updateModifiers(player, false);
            STATES.remove(player.getUUID());
            LAST_SYNCED.remove(player.getUUID());
        }
    }

    @SubscribeEvent
    public void onPlayerClone(PlayerEvent.Clone event) {
        UUID id = event.getEntity().getUUID();
        clearPending(event.getOriginal().getUUID());
        clearPending(id);
        STATES.remove(id);
        LAST_SYNCED.remove(id);
        if (!event.isWasDeath() && event.getOriginal().getPersistentData().contains(TAG_STATE)) {
            event.getEntity().getPersistentData().put(TAG_STATE, event.getOriginal().getPersistentData().getCompound(TAG_STATE).copy());
        } else {
            event.getEntity().getPersistentData().remove(TAG_STATE);
        }
    }

    @SubscribeEvent
    public void onDimensionChange(PlayerEvent.PlayerChangedDimensionEvent event) {
        if (event.getEntity() instanceof ServerPlayer player) {
            clearPending(player.getUUID());
            updateActivation(player);
        }
    }

    @SubscribeEvent
    public void onServerStopped(ServerStoppedEvent event) {
        PENDING_HITS.clear();
        RESERVED_STRIKES.clear();
        STATES.clear();
        LAST_SYNCED.clear();
        CURRENT_ATTACK.remove();
    }
}
