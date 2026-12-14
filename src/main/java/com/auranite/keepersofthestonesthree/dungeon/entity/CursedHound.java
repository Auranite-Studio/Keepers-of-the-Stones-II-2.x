package com.auranite.keepersofthestonesthree.dungeon.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public final class CursedHound extends WatchMob {
    private static final ResourceKey<Biome> PLAINS = ResourceKey.create(Registries.BIOME, ResourceLocation.parse("kots:cursed_plains"));
    private Vec3 trail;
    private Vec3 direction;
    private int memory;
    private int recovery;
    private boolean hit;
    private boolean chainStep;

    public CursedHound(EntityType<? extends CursedHound> type, Level level) {
        super(type, level);
        goalSelector.addGoal(1, new FloatGoal(this));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.75) {
            @Override public boolean canUse() { return action() == Pose.IDLE && trail == null && super.canUse(); }
            @Override public boolean canContinueToUse() { return trail == null && super.canContinueToUse(); }
        });
    }

    @Override protected boolean shouldDespawnInPeaceful() { return true; }

    @Override
    public boolean checkSpawnRules(LevelAccessor level, MobSpawnType reason) {
        if (!super.checkSpawnRules(level, reason)) return false;
        if (reason != MobSpawnType.NATURAL) return true;
        if (getBlockY() < level.getHeight(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, getBlockX(), getBlockZ())) return false;
        // Spawn weights alone cannot limit a biome's only monster type.
        int limit = level.getBiome(blockPosition()).is(PLAINS) ? 1 : 2;
        return level.getEntitiesOfClass(CursedHound.class, getBoundingBox().inflate(36)).size() < limit;
    }

    @Override
    protected void playStepSound(BlockPos pos, BlockState state) {
        if (action() != Pose.IDLE) return;
        super.playStepSound(pos, state);
        chainStep = !chainStep;
        if (chainStep) {
            playSound(SoundEvents.CHAIN_STEP, isSprinting() ? 0.13F : 0.08F, 0.95F + random.nextFloat() * 0.1F);
        }
    }

    void hear(Vec3 position) {
        trail = position;
        memory = 180;
        if (action() == Pose.SNIFF) start(Pose.IDLE);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        elapsed++;
        if (recovery > 0) recovery--;
        if (action() == Pose.CROUCH || action() == Pose.POUNCE) {
            leap();
            return;
        }
        if (action() == Pose.SLIDE) {
            if (elapsed > 5 && trail != null) lookAtPoint(trail, 7);
            if (elapsed >= 18) start(Pose.IDLE);
            return;
        }
        Player player = level().getNearestPlayer(getX(), getY(), getZ(), 24,
                e -> e instanceof Player p && eligible(p) && (p.isSprinting() || distanceToSqr(p) <= 144 && hasLineOfSight(p)));
        if (player != null) {
            hear(player.position());
            setSprinting(player.isSprinting());
            double range = distanceToSqr(player);
            if (range <= 16 && recovery == 0 && hasLineOfSight(player) && onGround()) {
                direction = trail.subtract(position()).multiply(1, 0, 1).normalize();
                start(Pose.CROUCH);
                setSprinting(false);
                hit = false;
                return;
            }
            Vec3 goal = trail;
            if (isSprinting() && range > 25) {
                Vec3 forward = player.getLookAngle().multiply(1, 0, 1).normalize();
                goal = trail.add(forward.z * 3, 0, -forward.x * 3);
            }
            approach(goal, 1.1);
        } else if (action() == Pose.SNIFF) {
            if (elapsed >= 32) start(Pose.IDLE);
        } else if (trail != null) {
            setSprinting(false);
            if (--memory <= 0 || distanceToSqr(trail) < 2.25) {
                trail = null;
                start(Pose.SNIFF);
                playSound(SoundEvents.FOX_SNIFF, 0.7F, 0.8F);
            } else approach(trail, 1.15);
        }
    }

    private void lookAtPoint(Vec3 point, float speed) {
        getLookControl().setLookAt(point.x, getEyeY(), point.z, speed, 10);
        setYRot(net.minecraft.util.Mth.approachDegrees(getYRot(),
                (float) Math.toDegrees(Math.atan2(getX() - point.x, point.z - getZ())), speed));
        setYBodyRot(getYRot());
    }

    private void leap() {
        lookAtPoint(position().add(direction), 45);
        if (action() == Pose.CROUCH) {
            if (elapsed < 12) return;
            start(Pose.POUNCE);
            setDeltaMovement(direction.scale(0.78).add(0, 0.31, 0));
            playSound(SoundEvents.WOLF_GROWL, 0.8F, 0.8F);
        }
        if (!hit) {
            for (Player p : level().getEntitiesOfClass(Player.class, getBoundingBox().inflate(0.4, 0.15, 0.4), this::eligible)) {
                if (hasLineOfSight(p)) {
                    hit = doHurtTarget(p);
                    if (hit) break;
                }
            }
        }
        if (elapsed >= 8) {
            recovery = 24;
            start(hit ? Pose.IDLE : Pose.SLIDE);
            if (!hit && !horizontalCollision) setDeltaMovement(direction.scale(0.46).add(0, getDeltaMovement().y, 0));
        }
    }
}
