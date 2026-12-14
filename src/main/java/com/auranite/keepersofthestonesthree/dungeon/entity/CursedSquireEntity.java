package com.auranite.keepersofthestonesthree.dungeon.entity;

import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.LeapAtTargetGoal;
import net.minecraft.world.level.Level;

public final class CursedSquireEntity extends CursedGuard {
    public CursedSquireEntity(EntityType<CursedSquireEntity> type, Level level) {
        super(type, level, 1.5, 25);
        goalSelector.addGoal(4, new LeapAtTargetGoal(this, 1));
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createMonsterAttributes().add(Attributes.MOVEMENT_SPEED, 0.3).add(Attributes.MAX_HEALTH, 50)
                .add(Attributes.ARMOR, 12).add(Attributes.ATTACK_DAMAGE, 6).add(Attributes.FOLLOW_RANGE, 16)
                .add(Attributes.KNOCKBACK_RESISTANCE, 0.5);
    }

    @Override protected int recoveryTicks() { return 5; }
    @Override protected void tickAttack() { bite(3, 7, 8, 12, 7, 1); }

    @Override
    public boolean hurt(DamageSource source, float amount) {
        return !source.is(DamageTypes.DRAGON_BREATH) && super.hurt(source, amount);
    }
}
