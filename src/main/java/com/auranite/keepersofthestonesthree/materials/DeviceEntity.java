package com.auranite.keepersofthestonesthree.materials;

import com.auranite.keepersofthestonesthree.dungeon.entity.DungeonRewards;
import com.auranite.keepersofthestonesthree.registry.Kots3Blocks;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

public final class DeviceEntity extends BlockEntity {
    public DeviceEntity(BlockPos pos, BlockState state) {
        super(Kots3Blocks.DEVICE.get(), pos, state);
    }

    void openBox(ServerPlayer player) {
        var data = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        if (StoneClaims.hasChosen(player)) {
            player.displayClientMessage(Component.translatable("kots.box.chosen"), true);
        } else if (!data.getBoolean(DungeonRewards.BOX_UNLOCKED)) {
            player.displayClientMessage(Component.translatable("kots.box.locked"), true);
        } else {
            player.openMenu(new SimpleMenuProvider((id, inv, owner) -> new KeeperBoxMenu(id, StoneClaims.get(player), this),
                    getBlockState().getBlock().getName()));
        }
    }
}
