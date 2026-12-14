package com.auranite.keepersofthestonesthree.materials;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class StoneClaims extends SavedData {
    static final String CHOSEN = "Kots3StoneChosen";

    public static boolean hasChosen(ServerPlayer player) {
        return player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG).getBoolean(CHOSEN)
                || get(player).hasChosen(player.getUUID());
    }
    private static final Factory<StoneClaims> FACTORY = new Factory<>(StoneClaims::new, StoneClaims::load);
    private final Map<String, UUID> owners = new HashMap<>();

    static StoneClaims get(ServerPlayer player) {
        return player.serverLevel().getServer().overworld().getDataStorage()
                .computeIfAbsent(FACTORY, "kots_stone_claims");
    }

    static StoneClaims load(CompoundTag tag, HolderLookup.Provider registries) {
        StoneClaims claims = new StoneClaims();
        CompoundTag entries = tag.getCompound("Owners");
        for (String element : entries.getAllKeys()) {
            if (entries.hasUUID(element)) claims.owners.put(element, entries.getUUID(element));
        }
        return claims;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        CompoundTag entries = new CompoundTag();
        owners.forEach(entries::putUUID);
        tag.put("Owners", entries);
        return tag;
    }

    boolean hasChosen(UUID player) {
        return owners.containsValue(player);
    }

    boolean taken(String element) {
        return owners.containsKey(element);
    }

    boolean claim(UUID player, String element) {
        if (hasChosen(player) || taken(element)) return false;
        owners.put(element, player);
        setDirty();
        return true;
    }
}
