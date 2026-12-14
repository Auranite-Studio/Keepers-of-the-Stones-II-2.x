package com.auranite.keepersofthestonesthree.dungeon.entity;

import net.minecraft.network.syncher.*;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public abstract class WatchMob extends PathfinderMob {
    public enum Pose {
        IDLE, WALK, RUN, SNIFF, CROUCH, POUNCE, SLIDE, PLANT, RALLY, FOLD, SWING, RING, INSPECT, REFUSE, DUCK, STRIKE
    }

    private static final Pose[] POSES = Pose.values();
    private static final EntityDataAccessor<Integer> ACTION = SynchedEntityData.defineId(WatchMob.class, EntityDataSerializers.INT);
    public final AnimationState animation = new AnimationState();
    private Pose lastPose;
    protected int elapsed;

    WatchMob(EntityType<? extends WatchMob> type, Level level) {
        super(type, level);
    }

    public static AttributeSupplier attributes(double health, double speed, double damage) {
        return createMobAttributes().add(Attributes.MAX_HEALTH, health).add(Attributes.MOVEMENT_SPEED, speed)
                .add(Attributes.ATTACK_DAMAGE, damage).add(Attributes.FOLLOW_RANGE, 32).build();
    }

    @Override
    protected void defineSynchedData(SynchedEntityData.Builder builder) {
        super.defineSynchedData(builder);
        builder.define(ACTION, 0);
    }

    protected final Pose action() { return POSES[entityData.get(ACTION)]; }

    protected final void start(Pose pose) {
        elapsed = 0;
        entityData.set(ACTION, pose.ordinal());
        getNavigation().stop();
        setZza(0);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        StandardBearer.updateProtection(this);
    }

    public Pose animationPose() {
        if (action() != Pose.IDLE || walkAnimation.speed() < 0.025F) return action();
        return isSprinting() ? Pose.RUN : Pose.WALK;
    }

    @Override
    public void tick() {
        super.tick();
        if (level().isClientSide && animationPose() != lastPose) {
            lastPose = animationPose();
            animation.start(tickCount);
        }
    }

    protected boolean eligible(Player player) {
        return level().getDifficulty() != Difficulty.PEACEFUL && player.isAlive() && !player.isSpectator()
                && !player.isCreative() && !isAlliedTo(player);
    }

    protected void approach(Vec3 point, double speed) {
        if (tickCount % 10 == 0 || getNavigation().isDone() && tickCount % 4 == 0) {
            getNavigation().moveTo(point.x, point.y, point.z, speed);
        }
    }
}
