package com.auranite.keepersofthestonesthree.world.client;

import com.auranite.keepersofthestonesthree.equipment.ElementalStoneCuriosHandler;
import com.auranite.keepersofthestonesthree.network.CurseProgressPayload;
import com.auranite.keepersofthestonesthree.registry.Kots3Effects;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.particle.ParticleRenderType;
import net.minecraft.client.particle.SpriteSet;
import net.minecraft.client.particle.TextureSheetParticle;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterParticleProvidersEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

@EventBusSubscriber(modid = "kots", value = Dist.CLIENT)
public final class CurseVisuals {
    private static final ResourceLocation FRAME = ResourceLocation.parse("kots:textures/gui/curse_frame.png");
    private static final ResourceLocation FILL = ResourceLocation.parse("kots:textures/gui/curse_fill.png");
    private static final int WIDTH = 138;
    private static final int HEIGHT = 18;
    private static final int FILL_WIDTH = 108;
    private static final int FILL_HEIGHT = 6;

    @SubscribeEvent
    static void registerOverlay(RegisterGuiLayersEvent event) {
        event.registerAbove(VanillaGuiLayers.EXPERIENCE_LEVEL, ResourceLocation.parse("kots:curse_progress"), (graphics, delta) -> {
            var minecraft = Minecraft.getInstance();
            var player = minecraft.player;
            if (minecraft.options.hideGui || player == null || player.isSpectator() || !player.isAlive()
                    || !player.hasEffect(Kots3Effects.CURSE)) return;
            int x = (graphics.guiWidth() - WIDTH) / 2;
            int y = graphics.guiHeight() - (player.isHolding(ElementalStoneCuriosHandler::isBoundWeapon) ? 99 : 79);
            graphics.blit(FRAME, x, y, 0, 0, WIDTH, HEIGHT, WIDTH, HEIGHT);

            int percent = Math.clamp(player.getPersistentData().getInt(CurseProgressPayload.CLIENT_TAG), 0, 100);
            if (percent == 0) return;
            int left = x + 22;
            int top = y + 6;
            int filled = percent * FILL_WIDTH / 100;
            graphics.blit(FILL, left, top, 0, 0, filled, FILL_HEIGHT, FILL_WIDTH, FILL_HEIGHT);
            if (percent >= 80) {
                double phase = (player.tickCount % 20 + delta.getGameTimeDeltaPartialTick(false)) * Math.PI / 10;
                int alpha = (int) (56 * (1 - Math.cos(phase)));
                graphics.fill(left, top, left + filled, top + FILL_HEIGHT, (alpha << 24) | 0xC45770);
            }
            graphics.fill(left + filled - 1, top, left + filled, top + FILL_HEIGHT, 0xFFF5EEF8);
        });
    }

    @SubscribeEvent
    static void registerParticles(RegisterParticleProvidersEvent event) {
        event.registerSpriteSet(Kots3Effects.CURSED_PORTAL.get(), sprites -> (type, level, x, y, z, vx, vy, vz) ->
                new CurseParticle(level, x, y, z, sprites));
    }

    private static final class CurseParticle extends TextureSheetParticle {
        private static final int FRAME_COUNT = 8;
        private static final int TICKS_PER_FRAME = 2;
        private final SpriteSet sprites;

        CurseParticle(ClientLevel level, double x, double y, double z, SpriteSet sprites) {
            super(level, x, y, z);
            this.sprites = sprites;
            lifetime = FRAME_COUNT * TICKS_PER_FRAME;
            setSpriteFromAge(sprites);
        }

        @Override public int getLightColor(float partialTick) { return 15728880; }
        @Override public ParticleRenderType getRenderType() { return ParticleRenderType.PARTICLE_SHEET_OPAQUE; }

        @Override
        public void tick() {
            super.tick();
            if (!removed && age < lifetime && age % TICKS_PER_FRAME == 0) {
                setSprite(sprites.get(age / TICKS_PER_FRAME, FRAME_COUNT - 1));
            }
        }
    }
}
