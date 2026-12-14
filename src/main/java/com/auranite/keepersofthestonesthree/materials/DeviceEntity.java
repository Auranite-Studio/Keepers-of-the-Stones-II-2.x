package com.auranite.keepersofthestonesthree.materials;

import com.auranite.keepersofthestonesthree.dungeon.entity.DungeonRewards;

import com.auranite.keepersofthestonesthree.registry.Kots3Blocks;
import com.auranite.keepersofthestonesthree.registry.Kots3Items;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.HopperMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

import static com.auranite.keepersofthestonesthree.materials.MaterialItem.item;

public final class DeviceEntity extends BlockEntity {
    public DeviceEntity(BlockPos pos, BlockState state) {
        super(Kots3Blocks.DEVICE.get(), pos, state);
    }

    void openBox(ServerPlayer player) {
        CompoundTag data = player.getPersistentData();
        if (!data.contains(Player.PERSISTED_NBT_TAG)) data.put(Player.PERSISTED_NBT_TAG, new CompoundTag());
        CompoundTag persistent = data.getCompound(Player.PERSISTED_NBT_TAG);
        if (!persistent.getBoolean(DungeonRewards.BOX_UNLOCKED)) return;
        if (level.getGameRules().getBoolean(Kots3Blocks.ONE_PLAYER_LIMIT_STONES) && persistent.getBoolean("Kots3StoneChosen")) return;
        SimpleContainer choices = new SimpleContainer(5);
        for (int i = 0; i < 5; i++) choices.setItem(i, new ItemStack(item(Kots3Items.ELEMENTS.get(i) + "_stone")));
        player.openMenu(new SimpleMenuProvider((id, inv, owner) -> new HopperMenu(id, inv, choices) {
            private boolean selected;

            @Override
            public void clicked(int slot, int button, net.minecraft.world.inventory.ClickType type, Player user) {
                if (selected || slot < 0 || slot >= 5 || !Container.stillValidBlockEntity(DeviceEntity.this, user)) return;
                selected = true;
                persistent.remove(DungeonRewards.BOX_UNLOCKED);
                persistent.putBoolean("Kots3StoneChosen", true);
                ItemStack stone = choices.getItem(slot).copy();
                if (!user.addItem(stone)) user.drop(stone, false);
                user.closeContainer();
            }
        }, getBlockState().getBlock().getName()));
    }
}
