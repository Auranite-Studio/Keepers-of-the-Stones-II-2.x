package com.auranite.keepersofthestonesthree.materials;

import com.auranite.keepersofthestonesthree.registry.Kots3Items;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import com.auranite.keepersofthestonesthree.registry.Kots3Effects;

public final class TemporaryPowers {
    private static final String KEY = "Kots3TemporaryPowers";

    static void regenerate(Level level, BlockPos pos) {
        AABB area = new AABB(pos).inflate(24);
        for (var player : level.players()) {
            if (!area.contains(player.position()) || player.isSpectator() || player.hasEffect(Kots3Effects.STAR_REGENERATION)
                    || !MaterialItem.equipped(player).isEmpty()) continue;
            var data = player.getPersistentData();
            int maximum = data.contains("Kots3MaxStarPoints") ? data.getInt("Kots3MaxStarPoints") : 100;
            int points = data.getInt("Kots3StarPoints");
            if (points >= maximum || data.getLong("Kots3NextStarTick") > level.getGameTime()) continue;
            data.putInt("Kots3StarPoints", Math.min(maximum, points + 5));
            data.putLong("Kots3NextStarTick", level.getGameTime() + 100);
        }
    }

    static void grant(ServerPlayer player, String element) {
        if (!Kots3Items.ELEMENTS.contains(element)) return;
        long now = player.server.overworld().getGameTime();
        CompoundTag powers = player.getPersistentData().getCompound(KEY);
        for (String id : Kots3Items.ELEMENTS) {
            if (powers.getCompound(id).getLong("Until") <= now) powers.remove(id);
        }
        if (powers.size() >= 3 || powers.contains(element)) return;
        CompoundTag power = new CompoundTag();
        power.putLong("Until", now + 3000);
        power.putInt("Power", 100);
        powers.put(element, power);
        player.getPersistentData().put(KEY, powers);
    }

    private static String element(Item stone) {
        String id = BuiltInRegistries.ITEM.getKey(stone).getPath();
        return id.substring(0, id.length() - "_stone".length());
    }

    public static boolean needsWeapon(ServerPlayer player, Item stone) {
        if (!active(player, stone)) return false;
        return !player.getPersistentData().getCompound(KEY).getCompound(element(stone)).getBoolean("Granted");
    }

    public static void markGranted(ServerPlayer player, Item stone) {
        player.getPersistentData().getCompound(KEY).getCompound(element(stone)).putBoolean("Granted", true);
    }

    public static void reconcile(ServerPlayer player, boolean login) {
        var data = player.getPersistentData();
        if (!data.contains(KEY)) return;
        var powers = data.getCompound(KEY);
        boolean reset = login || !MaterialItem.equipped(player).isEmpty();
        for (String id : Kots3Items.ELEMENTS) {
            if (!powers.contains(id)) continue;
            var power = powers.getCompound(id);
            if (power.getLong("Until") <= player.server.overworld().getGameTime()) powers.remove(id);
            else if (reset) power.remove("Granted");
        }
        if (powers.isEmpty()) data.remove(KEY);
    }

    public static boolean active(ServerPlayer player, Item stone) {
        if (!player.getPersistentData().contains(KEY)) return false;
        String element = element(stone);
        CompoundTag powers = player.getPersistentData().getCompound(KEY);
        return powers.contains(element) && powers.getCompound(element).getLong("Until") > player.server.overworld().getGameTime()
                && MaterialItem.equipped(player).isEmpty();
    }
}
