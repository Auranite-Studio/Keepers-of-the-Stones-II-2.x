package com.auranite.keepersofthestonesthree.combat;

import net.minecraft.core.Holder;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;

/** Adds or removes a stone's own temporary modifier without changing other attribute sources. */
public final class StoneAttributeModifiers {
    private StoneAttributeModifiers() {}

    public static void setModifier(ServerPlayer player, Holder<Attribute> attribute, ResourceLocation id,
                                   double amount, boolean enabled) {
        AttributeInstance instance = player.getAttribute(attribute);
        if (instance == null) return;
        if (enabled) {
            if (!instance.hasModifier(id)) {
                instance.addTransientModifier(new AttributeModifier(id, amount, AttributeModifier.Operation.ADD_VALUE));
            }
        } else {
            instance.removeModifier(id);
        }
    }
}
