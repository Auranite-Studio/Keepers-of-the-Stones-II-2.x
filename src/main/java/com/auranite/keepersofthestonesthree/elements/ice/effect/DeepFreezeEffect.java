package com.auranite.keepersofthestonesthree.elements.ice.effect;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;

public final class DeepFreezeEffect extends MobEffect {
    public DeepFreezeEffect() {
        super(MobEffectCategory.HARMFUL, 0x8DDDEB);
        addAttributeModifier(Attributes.MOVEMENT_SPEED, ResourceLocation.parse("kots:deep_freeze_speed"),
                -0.75, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL);
    }
}
