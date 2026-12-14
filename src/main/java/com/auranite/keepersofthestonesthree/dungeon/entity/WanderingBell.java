package com.auranite.keepersofthestonesthree.dungeon.entity;

import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public final class WanderingBell extends WatchMob {
    private int cooldown;
    private Player listener;

    public WanderingBell(EntityType<? extends WanderingBell> type, Level level) {
        super(type, level);
        setNoGravity(true);
        setPersistenceRequired();
    }

    @Override public boolean isPushable() { return false; }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        setDeltaMovement(Vec3.ZERO);
        Player nearby = level().getNearestPlayer(getX(), getY(), getZ(), 7,
                e -> e instanceof Player p && eligible(p) && !p.isShiftKeyDown() && hasLineOfSight(p));
        beat(nearby);
    }

    void beat(Player nearby) {
        if (cooldown > 0) cooldown--;
        elapsed++;
        if (action() == Pose.RING) {
            if (elapsed >= 20) start(Pose.IDLE);
        } else if (action() == Pose.SWING) {
            if (!listener.isAlive() || listener.level() != level() || !eligible(listener) || distanceToSqr(listener) > 144) {
                resetRhythm();
            } else if (elapsed >= 36) {
                start(Pose.RING);
                playSound(SoundEvents.BELL_BLOCK, 3, 0.75F);
                for (var hound : level().getEntitiesOfClass(CursedHound.class, getBoundingBox().inflate(48))) {
                    hound.hear(listener.position());
                }
                listener = null;
                cooldown = 160;
            }
        } else if (cooldown == 0 && nearby != null && eligible(nearby) && !nearby.isShiftKeyDown()) {
            listener = nearby;
            start(Pose.SWING);
        }
    }

    private void resetRhythm() {
        listener = null;
        start(Pose.IDLE);
        cooldown = 60;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean damaged = super.hurt(source, amount);
        if (damaged && !level().isClientSide && action() == Pose.SWING) resetRhythm();
        return damaged;
    }
}
