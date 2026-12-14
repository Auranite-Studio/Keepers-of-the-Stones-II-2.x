package com.auranite.keepersofthestonesthree.dungeon.entity;

import com.auranite.keepersofthestonesthree.materials.MaterialItem;
import com.auranite.keepersofthestonesthree.materials.StoneClaims;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.items.ItemHandlerHelper;

public final class DungeonRewards {
    public static final String BOX_UNLOCKED = "Kots3KeepersBoxUnlocked";

    static void grant(Mob boss) {
        if (!(boss.level() instanceof ServerLevel level)) return;
        boolean castle = boss instanceof CursedKeeperEntity;
        var advancement = level.getServer().getAdvancements().get(ResourceLocation.fromNamespaceAndPath("kots",
                castle ? "the_great_win" : "the_end_of_tyranny"));
        var key = MaterialItem.item(castle ? "cursed_key" : "energium_key");
        for (ServerPlayer player : level.getEntitiesOfClass(ServerPlayer.class, AABB.ofSize(boss.position(), 64, 64, 64))) {
            ItemHandlerHelper.giveItemToPlayer(player, new ItemStack(key, castle ? 8 : 11));
            if (advancement != null) {
                for (String criterion : advancement.value().criteria().keySet()) player.getAdvancements().award(advancement, criterion);
            }
            if (castle && !StoneClaims.hasChosen(player)) {
                var data = player.getPersistentData();
                if (!data.contains(Player.PERSISTED_NBT_TAG)) data.put(Player.PERSISTED_NBT_TAG, new CompoundTag());
                data.getCompound(Player.PERSISTED_NBT_TAG).putBoolean(BOX_UNLOCKED, true);
            }
        }
    }
}
