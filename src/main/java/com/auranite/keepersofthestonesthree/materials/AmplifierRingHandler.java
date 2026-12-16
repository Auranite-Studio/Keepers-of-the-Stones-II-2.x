package com.auranite.keepersofthestonesthree.materials;

import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.SubscribeEvent;
import top.theillusivec4.curios.api.event.CurioAttributeModifierEvent;
import top.theillusivec4.curios.api.event.CurioChangeEvent;

/** Rolls the amplifier ring's characteristics on first equip and exposes them while worn. */
public final class AmplifierRingHandler {
    @SubscribeEvent
    public void onCurioChange(CurioChangeEvent event) {
        if (event.getEntity().level().isClientSide) return;
        if (!"ring".equals(event.getIdentifier())) return;
        ItemStack ring = event.getTo();
        if (!ring.is(MaterialItem.item("amplifier_ring"))) return;
        AmplifierRingStats.rollIfMissing(ring, event.getEntity().getRandom());
    }

    @SubscribeEvent
    public void onAttributeModifiers(CurioAttributeModifierEvent event) {
        ItemStack stack = event.getItemStack();
        if (!stack.is(MaterialItem.item("amplifier_ring"))) return;
        for (AmplifierRingStats.Roll roll : AmplifierRingStats.read(stack)) {
            event.addModifier(roll.attribute(), roll.modifier());
        }
    }
}
