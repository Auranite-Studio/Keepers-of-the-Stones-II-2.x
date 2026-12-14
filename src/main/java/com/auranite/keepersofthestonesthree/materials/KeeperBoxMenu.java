package com.auranite.keepersofthestonesthree.materials;

import com.auranite.keepersofthestonesthree.dungeon.entity.DungeonRewards;
import com.auranite.keepersofthestonesthree.registry.Kots3Blocks;
import com.auranite.keepersofthestonesthree.registry.Kots3Items;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.SimpleContainerData;
import net.minecraft.world.item.ItemStack;

public final class KeeperBoxMenu extends AbstractContainerMenu {
    public static final int PAGES = 5;
    public static final int PAGE_SIZE = 12;
    private final SimpleContainerData masks = new SimpleContainerData(PAGES);
    private final DeviceEntity box;
    private final StoneClaims claims;

    public KeeperBoxMenu(int id, Inventory inventory) {
        this(id, null, null);
    }

    KeeperBoxMenu(int id, StoneClaims claims, DeviceEntity box) {
        super(Kots3Blocks.BOX_MENU.get(), id);
        this.box = box;
        this.claims = claims;
        addDataSlots(masks);
        refresh();
    }

    private void refresh() {
        if (claims == null) return;
        for (int page = 0; page < PAGES; page++) {
            int mask = 0;
            for (int slot = 0; slot < PAGE_SIZE; slot++) {
                int index = page * PAGE_SIZE + slot;
                if (index >= Kots3Items.ELEMENTS.size()) break;
                if (claims.taken(Kots3Items.ELEMENTS.get(index))) mask |= 1 << slot;
            }
            masks.set(page, mask);
        }
    }

    @Override
    public void broadcastChanges() {
        refresh();
        super.broadcastChanges();
    }

    public boolean taken(int index) {
        return (masks.get(index / PAGE_SIZE) & (1 << (index % PAGE_SIZE))) != 0;
    }

    @Override
    public boolean clickMenuButton(Player user, int index) {
        if (!(user instanceof ServerPlayer player) || box == null || !stillValid(player)
                || index < 0 || index >= PAGES * PAGE_SIZE || index >= Kots3Items.ELEMENTS.size()) return false;
        var data = player.getPersistentData().getCompound(Player.PERSISTED_NBT_TAG);
        if (!data.getBoolean(DungeonRewards.BOX_UNLOCKED) || data.getBoolean(StoneClaims.CHOSEN)) return false;
        String element = Kots3Items.ELEMENTS.get(index);
        ItemStack stone = new ItemStack(MaterialItem.item(element + "_stone"));
        if (stone.isEmpty()) return false;
        if (!claims.claim(player.getUUID(), element)) {
            player.displayClientMessage(Component.translatable("kots.box.taken"), true);
            broadcastChanges();
            return false;
        }
        data.remove(DungeonRewards.BOX_UNLOCKED);
        data.putBoolean(StoneClaims.CHOSEN, true);
        if (!player.addItem(stone)) player.drop(stone, false);
        player.closeContainer();
        return true;
    }

    @Override
    public boolean stillValid(Player player) {
        return box == null || (player.isAlive() && player.level() == box.getLevel()
                && Container.stillValidBlockEntity(box, player));
    }

    @Override
    public ItemStack quickMoveStack(Player player, int index) {
        return ItemStack.EMPTY;
    }
}
