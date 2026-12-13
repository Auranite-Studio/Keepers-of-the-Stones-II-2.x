package com.auranite.keepersofthestonesthree.materials.client;

import com.auranite.keepersofthestonesthree.materials.MaterialItem;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

@EventBusSubscriber(modid = "kots", value = Dist.CLIENT)
public final class ShieldProperties {
    @SubscribeEvent
    public static void registerShield(FMLClientSetupEvent event) {
        event.enqueueWork(() -> ItemProperties.register(MaterialItem.item("energium_shield"), ResourceLocation.withDefaultNamespace("blocking"),
                (stack, level, entity, seed) -> entity != null && entity.isUsingItem() && entity.getUseItem() == stack ? 1 : 0));
    }
}
