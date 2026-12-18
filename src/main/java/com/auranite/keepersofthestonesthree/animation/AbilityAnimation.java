package com.auranite.keepersofthestonesthree.animation;

import com.auranite.keepersofthestonesthree.network.PlayerAnimationPayload;
import net.minecraft.server.level.ServerPlayer;

public enum AbilityAnimation {
    FLAME_TONGUE("flame_tongue"),
    WIND_GUST("wind_gust"),
    EARTH_PREPARE("earth_prepare"),
    EARTHQUAKE("earthquake"),
    HEAL_SELF("heal_self"),
    HEAL_TARGET("heal_target"),
    ETHER_PREPARE("ether_prepare"),
    ETHER_STRIKE("ether_strike"),
    FROST_BEAM("frost_beam"),
    DISCHARGE("discharge");

    public static final String PREFIX = "kots:animation.player.ability.";
    public static final String STOP_PREFIX = "stop:";
    public final String id;

    AbilityAnimation(String name) {
        id = PREFIX + name;
    }

    public void play(ServerPlayer player) {
        PlayerAnimationPayload.play(player, id, true, false);
    }

    public void stop(ServerPlayer player) {
        PlayerAnimationPayload.play(player, STOP_PREFIX + id, false, false);
    }
}
