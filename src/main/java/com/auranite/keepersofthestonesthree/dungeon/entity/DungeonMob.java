package com.auranite.keepersofthestonesthree.dungeon.entity;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.*;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.damagesource.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.*;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.entity.vehicle.Minecart;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public abstract class DungeonMob extends Monster {
    public enum Motion {
        IDLE, WALK, RUN, DEATH, BITE, SLAM, CORE, DORMANT, AWAKEN, HOVER, SUMMON, FALL, FIRE, WIND, EARTH, WATER
    }

    protected static final EntityDataAccessor<Integer> MOTION = SynchedEntityData.defineId(DungeonMob.class, EntityDataSerializers.INT);
    public final AnimationState animation = new AnimationState();
    private Motion lastMotion;
    private int patience;
    private boolean engaged;
    private int cooldown;
    private float attackYaw;
    private final Set<UUID> struck = new HashSet<>();
    protected int attackTick;

    protected DungeonMob(EntityType<? extends DungeonMob> type, Level level) {
        super(type, level);
    }

    @Override
    protected void registerGoals() {
        boolean boss = this instanceof DungeonBoss;
        targetSelector.addGoal(1, new NearestAttackableTargetGoal<>(this, Player.class, boss, !boss));
        targetSelector.addGoal(3, new HurtByTargetGoal(this));
        goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.2, true) {
            // Navigation only. The entity applies damage during the active frames of its attack.
            @Override protected boolean canPerformAttack(LivingEntity target) { return false; }
            @Override public void tick() { if (attackTick == 0) super.tick(); }
        });
        goalSelector.addGoal(5, new RandomStrollGoal(this, 0.8));
        goalSelector.addGoal(6, new RandomLookAroundGoal(this));
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(MOTION, Motion.IDLE.ordinal());
    }

    protected final void show(Motion motion) {
        entityData.set(MOTION, motion.ordinal());
    }

    protected Motion restingMotion() { return Motion.IDLE; }

    private static final Motion[] MOTIONS = Motion.values();

    public final Motion motion() {
        if (!isAlive()) return Motion.DEATH;
        Motion action = MOTIONS[entityData.get(MOTION)];
        if (action != Motion.IDLE && action != Motion.DORMANT) return action;
        if (getDeltaMovement().horizontalDistanceSqr() < 1.0E-6) return action;
        return isSprinting() ? Motion.RUN : Motion.WALK;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide && motion() != lastMotion) {
            lastMotion = motion();
            animation.start(tickCount);
        }
    }

    protected abstract int recoveryTicks();
    protected abstract boolean startAttack(double range);
    protected abstract void tickAttack();

    protected void finishAttack() {
        struck.clear();
        attackTick = 0;
        cooldown = recoveryTicks();
        show(restingMotion());
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        StandardBearer.updateProtection(this);
        for (Entity vehicle : level().getEntities(this, AABB.ofSize(position(), 1, 1, 1),
                e -> e instanceof Boat || e instanceof Minecart)) vehicle.hurt(damageSources().generic(), 1000);

        LivingEntity target = getTarget();
        if (target != null) {
            patience = 0;
            if (!engaged) {
                engaged = true;
                cooldown = 25 + recoveryTicks();
                setSprinting(!(this instanceof CursedKeeperEntity));
            }
        } else if (engaged && ++patience >= 100 && attackTick == 0) {
            engaged = false;
            setSprinting(false);
        }
        if (attackTick == 0) {
            if (!engaged) return;
            if (cooldown > 0) {
                cooldown--;
                return;
            }
            if (target == null || !canStrike(target) || !hasLineOfSight(target)) return;
            Vec3 offset = target.position().subtract(position());
            double range = offset.horizontalDistance();
            if (range > 12.65 || Math.abs(offset.y) > 1.5 || !startAttack(range)) return;
            attackYaw = range < 1.0E-5 ? getYRot() : (float) Math.toDegrees(Math.atan2(-offset.x, offset.z));
            getNavigation().stop();
            setZza(0);
            lockFacing();
        }
        attackTick++;
        tickAttack();
    }

    protected final DamageSource damage(String id) {
        return damageSources().source(ResourceKey.create(Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath("kots", id)), this);
    }

    protected final void lockFacing() {
        setYRot(attackYaw);
        setYHeadRot(attackYaw);
        setYBodyRot(attackYaw);
        setXRot(0);
    }

    protected final void strike(DamageSource source, float amount, double reach, double width, double lift, int shieldThreshold) {
        Vec3 direction = getLookAngle();
        AABB sweep = getBoundingBox().inflate(reach, 1.5, reach);
        for (Entity victim : level().getEntities(this, sweep, this::canStrike)) {
            Vec3 offset = victim.position().subtract(position());
            double forward = offset.dot(direction);
            double side = offset.x * direction.z - offset.z * direction.x;
            if (forward < 0 || forward > reach || Math.abs(side) > (width + victim.getBbWidth()) / 2
                    || Math.abs(offset.y) > 1.5 || !hasLineOfSight(victim) || !firstHit(victim)) continue;
            if (shieldThreshold > 0 && blocked(victim, source, shieldThreshold)) continue;
            if (victim.hurt(source, amount)) {
                victim.setDeltaMovement(direction.x * 0.5, lift, direction.z * 0.5);
                victim.hurtMarked = true;
            }
        }
    }

    protected final boolean firstHit(Entity target) {
        return struck.add(target.getUUID());
    }

    protected final boolean canStrike(Entity entity) {
        return entity instanceof LivingEntity living && canAttack(living) && !isAlliedTo(living)
                && !(living instanceof Player player && (player.isCreative() || player.isSpectator()));
    }

    protected static boolean blocked(Entity target, DamageSource source, int threshold) {
        if (!(target instanceof LivingEntity living) || !living.isDamageSourceBlocked(source)) return false;
        if (!(source.getEntity() instanceof DungeonBoss boss) || boss.firstHit(target)) {
            living.level().broadcastEntityEvent(living, EntityEvent.ATTACK_BLOCKED);
        }
        var shield = living.getUseItem();
        if (threshold > 1) {
            String key = "kots:shield_hits/" + source.getMsgId();
            int hits = shield.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getInt(key) + 1;
            CustomData.update(DataComponents.CUSTOM_DATA, shield, tag -> tag.putInt(key, hits % threshold));
            if (hits < threshold) return true;
        }
        shield.hurtAndBreak(1, living, getSlotForHand(living.getUsedItemHand()));
        if (shield.isEmpty()) living.stopUsingItem();
        return true;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.getDirectEntity() instanceof AbstractArrow || source.is(DamageTypes.IN_FIRE)
                || source.is(DamageTypes.FALL) || source.is(DamageTypes.WITHER) || source.is(DamageTypes.WITHER_SKULL)) return false;
        return super.hurt(source, amount);
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Engaged", engaged);
        tag.putInt("Patience", patience);
        tag.putInt("Cooldown", cooldown);
        tag.putInt("AttackTick", attackTick);
        tag.putFloat("AttackYaw", attackYaw);
        tag.putString("MotionState", MOTIONS[entityData.get(MOTION)].name());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        engaged = tag.getBoolean("Engaged");
        setSprinting(engaged && !(this instanceof CursedKeeperEntity));
        patience = tag.getInt("Patience");
        cooldown = tag.getInt("Cooldown");
        attackTick = tag.getInt("AttackTick");
        attackYaw = tag.getFloat("AttackYaw");
        for (Motion motion : MOTIONS) if (motion.name().equals(tag.getString("MotionState"))) show(motion);
    }
}
