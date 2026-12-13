package com.auranite.keepersofthestonesthree.elements.ether.client;

import com.auranite.keepersofthestonesthree.elements.ether.state.EtherStoneState;
import com.auranite.keepersofthestonesthree.registry.Kots3Items;
import com.auranite.keepersofthestonesthree.elements.ether.network.SyncEtherEnergyPayload;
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
public final class EtherEnergyOverlay {
    private static final int WIDTH = 138;
    private static final int HEIGHT = 18;
    private static final int ICON_SIZE = 16;
    private static final int FILL_X = 22;
    private static final int FILL_Y = 6;
    private static final int FILL_WIDTH = 108;
    private static final int FILL_HEIGHT = 6;
    private static final ResourceLocation FRAME = ResourceLocation.parse("kots:textures/gui/ether_energy_frame.png");
    private static final ResourceLocation ARMED_FRAME = ResourceLocation.parse("kots:textures/gui/ether_energy_frame_armed.png");
    private static final ResourceLocation FILL = ResourceLocation.parse("kots:textures/gui/ether_energy_fill.png");
    private static final ResourceLocation READY_FILL = ResourceLocation.parse("kots:textures/gui/ether_energy_fill_ready.png");
    private static final ResourceLocation ICON = ResourceLocation.parse("kots:textures/gui/ether_element.png");
    private static final ResourceLocation EMPTY_ICON = ResourceLocation.parse("kots:textures/gui/ether_element_empty.png");

    private EtherEnergyOverlay() {}

    @SubscribeEvent
    public static void registerLayers(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.EXPERIENCE_LEVEL, ResourceLocation.parse("kots:ether_energy"),
                EtherEnergyOverlay::render);
    }

    private static void render(GuiGraphics graphics, DeltaTracker deltaTracker) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.options.hideGui || minecraft.player == null || !minecraft.player.isAlive()
                || minecraft.player.isSpectator() || !minecraft.player.isHolding(Kots3Items.ETHER_GLAIVE.get())
                || !minecraft.player.getPersistentData().contains(SyncEtherEnergyPayload.CLIENT_TAG)) return;
        int energy = Math.clamp(minecraft.player.getPersistentData().getInt(SyncEtherEnergyPayload.CLIENT_TAG), 0, EtherStoneState.MAX_ENERGY);
        int x = (graphics.guiWidth() - WIDTH) / 2;
        int y = graphics.guiHeight() - 79;
        boolean ready = energy >= EtherStoneState.STRIKE_COST;
        boolean armed = minecraft.player.getPersistentData().getBoolean(SyncEtherEnergyPayload.CLIENT_ARMED_TAG);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        try {
            graphics.blit(armed ? ARMED_FRAME : FRAME, x, y, 0.0F, 0.0F, WIDTH, HEIGHT, WIDTH, HEIGHT);
            int filled = energy * FILL_WIDTH / EtherStoneState.MAX_ENERGY;
            if (filled > 0) {
                graphics.blit(ready ? READY_FILL : FILL, x + FILL_X, y + FILL_Y,
                        0.0F, 0.0F, filled, FILL_HEIGHT, FILL_WIDTH, FILL_HEIGHT);
                if (armed && minecraft.level != null) {
                    renderShimmer(graphics, x + FILL_X, y + FILL_Y, filled, minecraft.level.getGameTime());
                }
            }
            int threshold = x + FILL_X + EtherStoneState.STRIKE_COST * FILL_WIDTH / EtherStoneState.MAX_ENERGY;
            graphics.fill(threshold, y + 3, threshold + 1, y + 15, armed ? 0xFFFFDB80 : 0xFFE5F5E8);
            graphics.blit(energy > 0 ? ICON : EMPTY_ICON, x, y + 1, 0.0F, 0.0F, ICON_SIZE, ICON_SIZE, ICON_SIZE, ICON_SIZE);
        } finally {
            RenderSystem.disableBlend();
        }
    }

    private static void renderShimmer(GuiGraphics graphics, int x, int y, int filled, long gameTime) {
        int shine = (int) (gameTime % 96) * (FILL_WIDTH + 24) / 96 - 12;
        if (shine < 2 || shine >= filled) return;
        graphics.fill(x + shine, y + 1, x + shine + 1, y + 3, 0xA8ECFFF1);
        graphics.fill(x + shine - 1, y + 3, x + shine, y + 5, 0xA8ECFFF1);
    }
}
