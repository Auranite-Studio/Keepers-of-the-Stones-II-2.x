package com.auranite.keepersofthestonesthree.dungeon.entity;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.AttributeSupplier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.Level;

public final class CursedKnightEntity extends CursedGuard {
    public CursedKnightEntity(EntityType<CursedKnightEntity> type, Level level) {
        super(type, level, 3, 50);
    }

    public static AttributeSupplier.Builder createAttributes() {
        return createMonsterAttributes().add(Attributes.MOVEMENT_SPEED, 0.15).add(Attributes.MAX_HEALTH, 100)
                .add(Attributes.ARMOR, 17.5).add(Attributes.ATTACK_DAMAGE, 12).add(Attributes.FOLLOW_RANGE, 32)
                .add(Attributes.KNOCKBACK_RESISTANCE, 1);
    }

    @Override protected int recoveryTicks() { return 12; }
    @Override protected void tickAttack() { bite(9, 14, 22, 31, 14, 5); }
}
