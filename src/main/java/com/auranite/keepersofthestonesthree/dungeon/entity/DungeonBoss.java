package com.auranite.keepersofthestonesthree.dungeon.entity;

import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.server.level.*;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.*;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.projectile.ThrownPotion;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForgeMod;

import java.util.function.Consumer;

abstract class DungeonBoss extends DungeonMob {
    private final ServerBossEvent bar;

    DungeonBoss(EntityType<? extends DungeonBoss> type, Level level, BossEvent.BossBarColor color) {
        super(type, level);
        bar = new ServerBossEvent(getDisplayName(), color, BossEvent.BossBarOverlay.NOTCHED_10);
        xpReward = 1000;
        setPersistenceRequired();
    }

    @Override protected int recoveryTicks() { return 26; }
    @Override public boolean ignoreExplosion(Explosion explosion) { return true; }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if (source.getDirectEntity() instanceof ThrownPotion || source.getDirectEntity() instanceof AreaEffectCloud
                || source.typeHolder().is(NeoForgeMod.POISON_DAMAGE) || source.is(DamageTypes.CACTUS)
                || source.is(DamageTypes.DROWN) || source.is(DamageTypes.LIGHTNING_BOLT) || source.is(DamageTypes.EXPLOSION)
                || source.is(DamageTypes.PLAYER_EXPLOSION) || source.is(DamageTypes.FALLING_ANVIL)
                || source.is(DamageTypes.DRAGON_BREATH)) return false;
        return super.hurt(source, amount);
    }

    @Override
    public void startSeenByPlayer(ServerPlayer player) {
        super.startSeenByPlayer(player);
        bar.addPlayer(player);
    }

    @Override
    public void stopSeenByPlayer(ServerPlayer player) {
        super.stopSeenByPlayer(player);
        bar.removePlayer(player);
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        bar.setProgress(getHealth() / getMaxHealth());
    }

    @Override
    public void die(DamageSource source) {
        if (dead) return;
        super.die(source);
        if (dead) DungeonRewards.grant(this);
    }

    // Resolve the continuous cone independently of particle density.
    protected void breathe(SimpleParticleType particle, int first, int last, Consumer<Entity> onHit) {
        var level = (ServerLevel) level();
        Vec3 origin = position().add(0, 1.5, 0);
        Vec3 direction = getLookAngle();
        for (Entity target : level.getEntities(this, getBoundingBox().inflate(last, 1.5, last), this::canStrike)) {
            Vec3 offset = target.position().subtract(position());
            double distance = offset.horizontalDistance();
            if (distance >= first && distance <= last && Math.abs(offset.y) <= 1.5
                    && direction.dot(offset) >= distance * Math.cos(Math.PI / 4) && hasLineOfSight(target)) {
                onHit.accept(target);
            }
        }
        for (int distance = first; distance <= last; distance++) {
            int count = distance + 2;
            double spread = 0.075 + distance * 0.05;
            for (int i = 0; i < count; i++) {
                double angle = Math.toRadians(getYRot() + 45 + 90.0 * i / (count - 1));
                Vec3 point = origin.add(Math.cos(angle) * distance, 0, Math.sin(angle) * distance);
                level.sendParticles(particle, point.x, point.y, point.z, 5, spread, spread, spread, 0);
                affectTerrain(point);
            }
        }
    }

    protected void affectTerrain(Vec3 point) {}
}
