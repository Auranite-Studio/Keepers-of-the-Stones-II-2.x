package com.auranite.keepersofthestonesthree.dungeon.entity;

import net.minecraft.commands.arguments.EntityAnchorArgument;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.*;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.goal.*;
import net.minecraft.world.entity.ai.goal.target.*;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.entity.vehicle.Minecart;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public abstract class DungeonMob extends Monster {
    public enum Motion {
        IDLE, WALK, RUN, DEATH, BITE, SLAM, CORE, DORMANT, AWAKEN, HOVER, SUMMON, FALL, FIRE, WIND, EARTH, WATER
    }

    private static final EntityDataAccessor<Integer> MOTION = SynchedEntityData.defineId(DungeonMob.class, EntityDataSerializers.INT);
    public final AnimationState animation = new AnimationState();
    private Motion lastMotion;
    private int patience;
    private boolean engaged;
    private int cooldown;
    private float attackYaw;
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
        attackTick = 0;
        cooldown = recoveryTicks();
        show(restingMotion());
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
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
            if (target != null) lookAt(EntityAnchorArgument.Anchor.EYES, target.position());
            if (cooldown > 0) {
                cooldown--;
                return;
            }
            if (target == null) return;
            double range = targetRange(target);
            if (range < 0 || !startAttack(range)) return;
            attackYaw = getYRot();
        }
        attackTick++;
        tickAttack();
    }

    // Match the original 15 samples along the look vector without querying the world for each one.
    private double targetRange(LivingEntity target) {
        Vec3 forward = getLookAngle().multiply(1, 0, 1);
        Vec3 origin = position().add(0, 1.75, 0);
        AABB bounds = target.getBoundingBox().inflate(0.375);
        double range = -1;
        for (int i = 0; i < 15; i++) {
            double sample = 0.75 + 0.85 * i;
            if (bounds.contains(origin.add(forward.scale(sample)))) range = sample;
        }
        return range;
    }

    protected final DamageSource damage(String id) {
        return damageSources().source(ResourceKey.create(Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath("kots", id)));
    }

    protected final void lockFacing() {
        setYRot(attackYaw);
        setYHeadRot(attackYaw);
        setYBodyRot(attackYaw);
        setXRot(0);
    }

    protected final void strike(DamageSource source, float amount, double spacing, double width, double lift, int shieldThreshold) {
        Vec3 direction = getLookAngle();
        Vec3 start = position().add(0, 1.75, 0).add(direction.scale(0.25));
        AABB sweep = AABB.ofSize(start, width, width, width).expandTowards(direction.scale(3 * spacing));
        for (Entity victim : level().getEntities(this, sweep, DungeonMob::canStrike)) {
            AABB bounds = victim.getBoundingBox().inflate(width / 2);
            for (int i = 0; i < 4; i++) {
                if (!bounds.contains(start.add(direction.scale(i * spacing)))) continue;
                if (shieldThreshold > 0 && blocked(victim, shieldThreshold)) continue;
                victim.hurt(source, amount);
                victim.setDeltaMovement(direction.x * 0.5, lift, direction.z * 0.5);
                break;
            }
        }
    }

    protected static boolean canStrike(Entity entity) {
        return !(entity instanceof net.minecraft.world.entity.item.ItemEntity) && !entity.isSpectator();
    }

    protected static boolean blocked(Entity target, int threshold) {
        if (!(target instanceof LivingEntity living) || !living.isBlocking()) return false;
        var shield = living.getUseItem();
        if (!(shield.getItem() instanceof ShieldItem)) return true;
        if (threshold > 1) {
            int hits = shield.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getInt("shieldDamageCooldown") + 1;
            CustomData.update(DataComponents.CUSTOM_DATA, shield, tag -> tag.putInt("shieldDamageCooldown", hits % threshold));
            if (hits < threshold) return true;
        }
        shield.hurtAndBreak(1, living, getSlotForHand(living.getUsedItemHand()));
        living.playSound(SoundEvents.SHIELD_BLOCK);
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
