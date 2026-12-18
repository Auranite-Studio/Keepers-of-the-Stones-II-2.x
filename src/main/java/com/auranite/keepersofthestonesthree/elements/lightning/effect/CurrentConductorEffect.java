package com.auranite.keepersofthestonesthree.elements.lightning.effect;

import com.auranite.abloom.init.AbloomModAttributes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;

public final class CurrentConductorEffect extends MobEffect {
    public CurrentConductorEffect() {
        super(MobEffectCategory.HARMFUL, 0xD86DF5);
        addAttributeModifier(AbloomModAttributes.ELECTRIC_RESIST_MOD,
                ResourceLocation.parse("kots:current_conductor_resistance"), -0.08, AttributeModifier.Operation.ADD_VALUE);
    }
}
