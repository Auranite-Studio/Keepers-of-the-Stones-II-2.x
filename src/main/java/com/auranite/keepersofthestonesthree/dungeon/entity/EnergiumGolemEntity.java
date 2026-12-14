package com.auranite.keepersofthestonesthree.dungeon.entity;

import com.auranite.keepersofthestonesthree.dungeon.DungeonEntities;
import com.auranite.keepersofthestonesthree.registry.Kots3Effects;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.BossEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.*;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

public final class EnergiumGolemEntity extends DungeonBoss {
    private static final TagKey<Block> UNBREAKABLE = BlockTags.create(ResourceLocation.parse("c:unbreakable"));

    public EnergiumGolemEntity(EntityType<EnergiumGolemEntity> type, Level level) {
        super(type, level, BossEvent.BossBarColor.YELLOW);
        goalSelector.addGoal(4, new LookAtPlayerGoal(this, Player.class, 6));
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createMonsterAttributes().add(Attributes.MOVEMENT_SPEED, 0.25).add(Attributes.MAX_HEALTH, 500)
                .add(Attributes.ARMOR, 47.5).add(Attributes.ATTACK_DAMAGE, 22).add(Attributes.FOLLOW_RANGE, 32)
                .add(Attributes.STEP_HEIGHT, 1).add(Attributes.ATTACK_KNOCKBACK, 1.25);
    }

    @Override
    protected boolean startAttack(double range) {
        show(range <= 5.5 ? Motion.SLAM : Motion.CORE);
        return true;
    }

    @Override
    protected void tickAttack() {
        lockFacing();
        if (motion() == Motion.SLAM) {
            if (attackTick >= 8 && attackTick <= 19) strike(damage("energium_golem_ds"), 9, 5.5, 3, 1.1, 0);
            if (attackTick >= 27) finishAttack();
        } else {
            if (attackTick == 25) playSound(SoundEvents.EVOKER_CAST_SPELL);
            if (attackTick >= 25 && attackTick <= 36) {
                var source = damage("energium_golem_ds");
                breathe(DungeonEntities.CORE.get(), 3, 16, target -> hitCore(target, source));
            }
            if (attackTick >= 42) finishAttack();
        }
    }

    @Override
    protected void affectTerrain(Vec3 point) {
        if (!level().getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING)) return;
        var pos = BlockPos.containing(point);
        var state = level().getBlockState(pos);
        if (!state.isAir() && !state.is(UNBREAKABLE) && state.getDestroySpeed(level(), pos) >= 0) level().destroyBlock(pos, false);
    }

    void hitCore(Entity target, DamageSource source) {
        if (target instanceof LivingEntity living && firstHit(target) && living.hurt(source, 24)) {
            living.addEffect(new MobEffectInstance(Kots3Effects.LOCK, 200));
        }
    }

    @Override protected void playStepSound(BlockPos pos, BlockState state) { playSound(SoundEvents.IRON_GOLEM_STEP, 0.15F, 1); }
    @Override protected SoundEvent getHurtSound(DamageSource source) { return SoundEvents.IRON_GOLEM_HURT; }
    @Override protected SoundEvent getDeathSound() { return SoundEvents.IRON_GOLEM_DEATH; }
}
