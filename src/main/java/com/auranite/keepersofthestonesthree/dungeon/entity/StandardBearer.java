package com.auranite.keepersofthestonesthree.dungeon.entity;

import com.auranite.abloom.init.AbloomModAttributes;
import java.util.Comparator;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import org.joml.Vector3f;

public final class StandardBearer extends WatchMob {
    private static final int RADIUS = 8;
    private static final AttributeModifier RALLY = new AttributeModifier(ResourceLocation.parse("kots:rally"),
            0.20, AttributeModifier.Operation.ADD_VALUE);
    private static final DustParticleOptions DUST = new DustParticleOptions(new Vector3f(0.65F, 0.09F, 0.22F), 1);
    private int cooldown;

    public StandardBearer(EntityType<? extends StandardBearer> type, Level level) {
        super(type, level);
    }

    static void updateProtection(Mob mob) {
        if (!(mob instanceof WatchMob || mob instanceof CursedGuard || mob instanceof CursedKeeperEntity)) return;
        var resistance = mob.getAttribute(AbloomModAttributes.ALL_RESIST_MOD);
        boolean active = resistance.hasModifier(RALLY.id());
        if (!active && mob.tickCount % 4 != 0) return;
        boolean protectedNow = !mob.level().getEntitiesOfClass(StandardBearer.class, mob.getBoundingBox().inflate(RADIUS),
                bearer -> bearer.isAlive() && bearer.action() == Pose.RALLY && bearer.distanceToSqr(mob) <= RADIUS * RADIUS).isEmpty();
        if (!active && protectedNow) resistance.addTransientModifier(RALLY);
        if (active && !protectedNow) resistance.removeModifier(RALLY.id());
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        if (cooldown > 0) cooldown--;
        elapsed++;
        if (action() == Pose.FOLD) {
            if (elapsed >= 10) start(Pose.IDLE);
            return;
        }
        var guard = level().getEntitiesOfClass(CursedGuard.class, getBoundingBox().inflate(32), CursedGuard::isAlive)
                .stream().min(Comparator.comparingDouble(this::distanceToSqr)).orElse(null);
        Player enemy = level().getNearestPlayer(getX(), getY(), getZ(), 20,
                e -> e instanceof Player p && eligible(p) && hasLineOfSight(p));
        boolean separated = guard != null && distanceToSqr(guard) > RADIUS * RADIUS;
        if (action() == Pose.IDLE) {
            setSprinting(false);
            if (enemy != null && cooldown == 0 && !separated) {
                start(Pose.PLANT);
                getLookControl().setLookAt(enemy);
            } else if (guard != null && distanceToSqr(guard) > 9) {
                setSprinting(true);
                approach(guard.position(), 1.1);
            }
        } else if (enemy == null || separated) {
            fold();
        } else if (action() == Pose.PLANT && elapsed >= 12) {
            start(Pose.RALLY);
            playSound(SoundEvents.CHAIN_PLACE, 1, 0.7F);
        } else if (action() == Pose.RALLY && elapsed % 6 == 0) {
            for (int i = 0; i < 32; i++) {
                double angle = i * Math.PI / 16 + elapsed * 0.01;
                ((ServerLevel) level()).sendParticles(DUST, getX() + Math.cos(angle) * RADIUS, getY() + 0.2,
                        getZ() + Math.sin(angle) * RADIUS, 1, 0, 0.1, 0, 0);
            }
        }
    }

    private void fold() {
        start(Pose.FOLD);
        cooldown = 80;
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        boolean damaged = super.hurt(source, amount);
        if (damaged && !level().isClientSide && (action() == Pose.RALLY || action() == Pose.PLANT)) fold();
        return damaged;
    }
}
