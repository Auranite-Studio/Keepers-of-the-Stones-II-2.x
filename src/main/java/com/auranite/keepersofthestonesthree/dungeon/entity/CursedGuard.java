package com.auranite.keepersofthestonesthree.dungeon.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

abstract class CursedGuard extends DungeonMob {
    private final String id;
    private final double reach;

    CursedGuard(EntityType<? extends CursedGuard> type, Level level, double reach, int experience) {
        super(type, level);
        this.id = BuiltInRegistries.ENTITY_TYPE.getKey(type).getPath();
        this.reach = reach;
        xpReward = experience;
    }

    @Override
    protected boolean startAttack(double range) {
        if (range > reach) return false;
        show(Motion.BITE);
        return true;
    }

    protected final void bite(int soundTick, int firstHit, int lastHit, int duration, float damage, int shieldThreshold) {
        lockFacing();
        if (attackTick == soundTick) playSound(sound("attack"));
        if (attackTick >= firstHit && attackTick <= lastHit) {
            strike(damage(id + "_ds"), damage, reach / 4, 1, 0.25, shieldThreshold);
        }
        if (attackTick >= duration) finishAttack();
    }

    private SoundEvent sound(String action) {
        return BuiltInRegistries.SOUND_EVENT.get(ResourceLocation.fromNamespaceAndPath("kots", id + "." + action));
    }

    @Override protected void playStepSound(BlockPos pos, BlockState state) { playSound(sound("walk"), 0.15F, 1); }
    @Override protected SoundEvent getHurtSound(DamageSource source) { return sound("hurt"); }
    @Override protected SoundEvent getDeathSound() { return sound("death"); }
}
