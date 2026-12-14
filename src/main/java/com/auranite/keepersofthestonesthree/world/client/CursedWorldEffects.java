package com.auranite.keepersofthestonesthree.world.client;

import net.minecraft.client.renderer.DimensionSpecialEffects;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterDimensionSpecialEffectsEvent;

@EventBusSubscriber(modid = "kots", value = Dist.CLIENT)
public final class CursedWorldEffects extends DimensionSpecialEffects {
    private static final Vec3 FOG = Vec3.fromRGB24(0xAB9BB9);

    private CursedWorldEffects() {
        super(128, true, SkyType.NORMAL, false, false);
    }

    @SubscribeEvent
    static void register(RegisterDimensionSpecialEffectsEvent event) {
        event.register(ResourceLocation.parse("kots:cursed_world"), new CursedWorldEffects());
    }

    @Override
    public Vec3 getBrightnessDependentFogColor(Vec3 color, float sunHeight) {
        return FOG;
    }

    @Override
    public boolean isFoggyAt(int x, int z) {
        return true;
    }
}
