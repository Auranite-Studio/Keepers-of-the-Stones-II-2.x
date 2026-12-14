package com.auranite.keepersofthestonesthree.dungeon.entity;

import com.auranite.keepersofthestonesthree.dungeon.DungeonEntities;
import com.auranite.keepersofthestonesthree.materials.MaterialItem;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.Arrow;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;

public final class CursedKeeperEntity extends DungeonBoss {
    private static final EntityDimensions HOVERING = EntityDimensions.scalable(1.1F, 2.8F).withEyeHeight(2.45F);

    @Override
    protected EntityDimensions getDefaultDimensions(Pose pose) {
        int action = entityData.get(MOTION);
        if (action == Motion.HOVER.ordinal() || action == Motion.SUMMON.ordinal()) return HOVERING;
        return super.getDefaultDimensions(pose);
    }

    @Override
    public void onSyncedDataUpdated(EntityDataAccessor<?> key) {
        super.onSyncedDataUpdated(key);
        if (MOTION.equals(key)) refreshDimensions();
    }

    private enum Spell {
        FIRE(Motion.FIRE, 70), WIND(Motion.WIND, 344), EARTH(Motion.EARTH, 80), WATER(Motion.WATER, 90);

        final Motion motion;
        final int duration;

        Spell(Motion motion, int duration) {
            this.motion = motion;
            this.duration = duration;
        }
    }

    private boolean grounded;
    private int windShield;
    private Spell spell;

    public CursedKeeperEntity(EntityType<CursedKeeperEntity> type, Level level) {
        super(type, level, BossEvent.BossBarColor.PURPLE);
        goalSelector.addGoal(6, new FloatGoal(this));
        show(Motion.DORMANT);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createMonsterAttributes().add(Attributes.MOVEMENT_SPEED, 0.25).add(Attributes.MAX_HEALTH, 700)
                .add(Attributes.ARMOR, 35).add(Attributes.ATTACK_DAMAGE, 22).add(Attributes.FOLLOW_RANGE, 128)
                .add(Attributes.ATTACK_KNOCKBACK, 0.25);
    }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        if ((!grounded || windShield > 0) && source.getEntity() instanceof Player) return false;
        return super.hurt(source, amount);
    }

    @Override
    protected boolean startAttack(double range) {
        if (!grounded) return true;
        // Independent rolls, in the same order as the original encounter.
        if (random.nextFloat() < 0.7F) spell = Spell.FIRE;
        else if (random.nextFloat() < 0.3F) spell = Spell.WIND;
        else if (random.nextFloat() < 0.3F) spell = Spell.EARTH;
        else if (random.nextFloat() < (getHealth() <= 350 ? 0.3F : 0.6F)) spell = Spell.WATER;
        else {
            finishAttack();
            return false;
        }
        return true;
    }

    @Override
    protected void tickAttack() {
        if (!grounded || spell != Spell.FIRE) addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 3, 5, false, false));
        if (!grounded) {
            tickWaves();
            return;
        }
        if (attackTick == 15) show(spell.motion);
        switch (spell) {
            case FIRE -> fireBreath();
            case WIND -> {
                if (attackTick == 44) windShield = 300;
                else if (windShield > 0) tickShield();
            }
            case EARTH -> { if (attackTick == 60) raiseSpikes(); }
            case WATER -> {
                if (attackTick == 70) addEffect(new MobEffectInstance(MobEffects.REGENERATION, 50, 6, false, false));
            }
        }
        if (attackTick >= spell.duration) {
            spell = null;
            finishAttack();
        }
    }

    private void tickWaves() {
        switch (KeeperWaves.at(attackTick)) {
            case AWAKEN -> show(Motion.AWAKEN);
            case HOVER -> show(Motion.HOVER);
            case CAST -> show(Motion.SUMMON);
            case KNIGHT -> summon(DungeonEntities.CURSED_KNIGHT.get());
            case SQUIRE -> summon(DungeonEntities.CURSED_SQUIRE.get());
            case FALL -> {
                addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, 60, 255, false, false));
                show(Motion.FALL);
            }
            case LAND -> {
                grounded = true;
                finishAttack();
            }
            case NONE -> {}
        }
    }

    private void summon(EntityType<?> type) {
        var guard = type.spawn((ServerLevel) level(), blockPosition(), MobSpawnType.MOB_SUMMONED);
        if (guard != null) guard.setYRot(random.nextFloat() * 360);
    }

    private void fireBreath() {
        lockFacing();
        if (attackTick == 36) playSound(SoundEvents.FIRECHARGE_USE);
        if (attackTick < 36 || attackTick > 61) return;
        var source = damage("elemental_powers");
        breathe(ParticleTypes.FLAME, 1, 10, victim -> {
            if (!blocked(victim, source, 10) && victim.hurt(source, 9)) {
                victim.igniteForSeconds(10);
            }
        });
    }

    private void tickShield() {
        windShield--;
        var center = position().add(0, 1, 0);
        var level = (ServerLevel) level();
        for (int i = 0; i < 24; i++) {
            double angle = Math.PI * 2 * i / 24;
            level.sendParticles(ParticleTypes.CLOUD, center.x + 1.5 * Math.cos(angle), center.y,
                    center.z + 1.5 * Math.sin(angle), 1, 0, 0.65, 0, 0);
        }
        if (!level.getEntitiesOfClass(Arrow.class, AABB.ofSize(center, 1.5, 1.5, 1.5)).isEmpty()) return;
        for (Entity entity : level.getEntities(this, AABB.ofSize(center, 4, 4, 4))) {
            entity.setDeltaMovement(entity.position().subtract(position()).normalize().scale(1.5));
            entity.hurtMarked = true;
        }
    }

    private void raiseSpikes() {
        playSound(SoundEvents.DEEPSLATE_TILES_BREAK);
        var spike = Blocks.POINTED_DRIPSTONE.defaultBlockState();
        for (Player player : level().getEntitiesOfClass(Player.class, AABB.ofSize(position(), 16, 16, 16))) {
            if (!canStrike(player) || !hasLineOfSight(player)) continue;
            var feet = player.blockPosition();
            if (!level().isEmptyBlock(feet)) continue;
            for (int i = 0; i < 2; i++) {
                var pos = feet.above(i);
                if (!level().isEmptyBlock(pos)) break;
                level().levelEvent(2001, pos, Block.getId(spike));
                level().setBlockAndUpdate(pos, spike);
            }
            player.hurt(damage("elemental_powers"), 24);
        }
    }

    @Override
    protected void dropCustomDeathLoot(ServerLevel level, DamageSource source, boolean recentlyHit) {
        super.dropCustomDeathLoot(level, source, recentlyHit);
        spawnAtLocation(MaterialItem.item("luck_coin"));
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        tag.putBoolean("Grounded", grounded);
        tag.putInt("WindShield", windShield);
        if (spell != null) tag.putString("Spell", spell.name());
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        grounded = tag.getBoolean("Grounded");
        windShield = tag.getInt("WindShield");
        spell = null;
        for (Spell candidate : Spell.values()) if (candidate.name().equals(tag.getString("Spell"))) spell = candidate;
        if (grounded && spell == null && attackTick > 0) finishAttack();
    }
}
