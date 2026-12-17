package com.auranite.keepersofthestonesthree.equipment.client;

import com.auranite.keepersofthestonesthree.KeepersOfTheStonesIIIMod;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Player;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;

import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Client-side copy of active stone outline colors, keyed by player UUID. */
@EventBusSubscriber(modid = KeepersOfTheStonesIIIMod.MODID, value = Dist.CLIENT)
public final class StoneGlowClient {
    private static final Map<UUID, Integer> COLORS = new ConcurrentHashMap<>();
    private static final Set<UUID> PENDING_CLEAR = ConcurrentHashMap.newKeySet();

    private StoneGlowClient() {}

    public static void setColor(UUID playerId, int color) {
        if (color < 0) {
            Player player = Minecraft.getInstance().level == null ? null
                    : Minecraft.getInstance().level.getPlayerByUUID(playerId);
            if (player == null || !player.isCurrentlyGlowing()) {
                clear(playerId);
            } else {
                // The glow flag can reach the client a tick after the custom payload.
                PENDING_CLEAR.add(playerId);
            }
        } else {
            PENDING_CLEAR.remove(playerId);
            COLORS.put(playerId, color & 0xFFFFFF);
        }
    }

    public static Integer color(UUID playerId, boolean glowing) {
        Integer color = COLORS.get(playerId);
        if (color == null) return null;
        if (PENDING_CLEAR.contains(playerId)) {
            if (glowing) return color;
            clear(playerId);
            return null;
        }
        return color;
    }

    private static void clear(UUID playerId) {
        COLORS.remove(playerId);
        PENDING_CLEAR.remove(playerId);
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
        COLORS.clear();
        PENDING_CLEAR.clear();
    }

    @SubscribeEvent
    public static void onEnterWorld(ClientPlayerNetworkEvent.LoggingIn event) {
        COLORS.clear();
        PENDING_CLEAR.clear();
    }
}
