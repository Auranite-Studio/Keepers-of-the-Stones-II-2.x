package com.auranite.keepersofthestonesthree.elements.ice.client;

import com.auranite.keepersofthestonesthree.elements.ice.network.SyncIceStatePayload;
import com.auranite.keepersofthestonesthree.elements.ice.state.IceStoneState;
import com.auranite.keepersofthestonesthree.registry.Kots3Items;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

@EventBusSubscriber(modid = "kots", value = Dist.CLIENT)
public final class IceStoneOverlay {
    private static final int ICON_SIZE = 16;
    private static final int ICON_GAP = 2;
    private static final ResourceLocation FULL = ResourceLocation.parse("kots:textures/gui/freeze_full.png");
    private static final ResourceLocation EMPTY = ResourceLocation.parse("kots:textures/gui/freeze_empty.png");

    private IceStoneOverlay() {}

    @SubscribeEvent
    public static void registerLayers(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.EXPERIENCE_LEVEL,
                ResourceLocation.parse("kots:freeze_points"), IceStoneOverlay::render);
    }

    private static void render(GuiGraphics graphics, DeltaTracker deltaTracker) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.options.hideGui || minecraft.player == null || !minecraft.player.isAlive()
                || minecraft.player.isSpectator() || !minecraft.player.isHolding(Kots3Items.ICE_SPEAR.get())
                || !minecraft.player.getPersistentData().contains(SyncIceStatePayload.CLIENT_TAG)) return;
        int points = minecraft.player.getPersistentData().getInt(SyncIceStatePayload.CLIENT_TAG);
        int width = IceStoneState.MAX_FREEZE_POINTS * ICON_SIZE + (IceStoneState.MAX_FREEZE_POINTS - 1) * ICON_GAP;
        int x = (graphics.guiWidth() - width) / 2;
        int y = graphics.guiHeight() - 78;
        for (int i = 0; i < IceStoneState.MAX_FREEZE_POINTS; i++) {
            graphics.blit(i < points ? FULL : EMPTY, x + i * (ICON_SIZE + ICON_GAP), y,
                    0.0F, 0.0F, ICON_SIZE, ICON_SIZE, ICON_SIZE, ICON_SIZE);
        }
    }
}
