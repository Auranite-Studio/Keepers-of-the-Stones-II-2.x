package com.auranite.keepersofthestonesthree.elements.lightning.client;

import com.auranite.keepersofthestonesthree.elements.lightning.network.SyncLightningStatePayload;
import com.auranite.keepersofthestonesthree.elements.lightning.state.LightningStoneState;
import com.auranite.keepersofthestonesthree.registry.Kots3Items;
import com.mojang.blaze3d.systems.RenderSystem;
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
public final class LightningChargeOverlay {
    private static final int WIDTH = 138;
    private static final int HEIGHT = 18;
    private static final int FILL_WIDTH = 108;
    private static final ResourceLocation FRAME = ResourceLocation.parse("kots:textures/gui/lightning_charge_frame.png");
    private static final ResourceLocation FILL = ResourceLocation.parse("kots:textures/gui/lightning_charge_fill.png");
    private static final ResourceLocation READY_FILL = ResourceLocation.parse("kots:textures/gui/lightning_charge_fill_ready.png");
    private static final ResourceLocation ICON = ResourceLocation.parse("kots:textures/gui/lightning_element.png");
    private static final ResourceLocation EMPTY_ICON = ResourceLocation.parse("kots:textures/gui/lightning_element_empty.png");

    private LightningChargeOverlay() {}

    @SubscribeEvent
    public static void registerLayers(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.EXPERIENCE_LEVEL, ResourceLocation.parse("kots:lightning_charge"),
                LightningChargeOverlay::render);
    }

    private static void render(GuiGraphics graphics, DeltaTracker deltaTracker) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.options.hideGui || minecraft.player == null || !minecraft.player.isAlive()
                || minecraft.player.isSpectator() || !minecraft.player.isHolding(Kots3Items.LIGHTNING_FALCHION.get())
                || !minecraft.player.getPersistentData().contains(SyncLightningStatePayload.CLIENT_TAG)) return;
        int charge = Math.clamp(minecraft.player.getPersistentData().getInt(SyncLightningStatePayload.CLIENT_TAG),
                0, LightningStoneState.MAX_CHARGE);
        int x = (graphics.guiWidth() - WIDTH) / 2;
        int y = graphics.guiHeight() - 79;
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        try {
            graphics.blit(FRAME, x, y, 0.0F, 0.0F, WIDTH, HEIGHT, WIDTH, HEIGHT);
            int filled = charge * FILL_WIDTH / LightningStoneState.MAX_CHARGE;
            if (filled > 0) {
                graphics.blit(charge == LightningStoneState.MAX_CHARGE ? READY_FILL : FILL,
                        x + 22, y + 6, 0.0F, 0.0F, filled, 6, FILL_WIDTH, 6);
            }
            graphics.blit(charge > 0 ? ICON : EMPTY_ICON, x, y + 1, 0.0F, 0.0F, 16, 16, 16, 16);
        } finally {
            RenderSystem.disableBlend();
        }
    }
}
