package com.auranite.keepersofthestonesthree.materials;

import com.auranite.keepersofthestonesthree.dungeon.entity.DungeonRewards;
import com.auranite.keepersofthestonesthree.registry.Kots3Blocks;
import com.auranite.keepersofthestonesthree.registry.Kots3Items;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

@GameTestHolder("kots")
@PrefixGameTestTemplate(false)
public class KeeperBoxGameTests {
    @GameTest(template = "empty", batch = "dungeons")
    public static void uniqueChoices(GameTestHelper helper) {
        var elements = Kots3Items.ELEMENTS;
        helper.assertTrue(elements.size() == 50 && elements.stream().distinct().count() == 50
                && elements.stream().noneMatch(id -> MaterialItem.item(id + "_stone") == Items.AIR), "Missing stone");
        var claims = new StoneClaims();
        var first = player(helper, "First");
        var second = player(helper, "Second");
        var firstMenu = menu(helper, claims, 1);
        var secondMenu = menu(helper, claims, 2);
        helper.assertTrue(!firstMenu.clickMenuButton(first, 50) && firstMenu.clickMenuButton(first, 49), "Last page");
        helper.assertTrue(first.getInventory().countItem(MaterialItem.item("destruction_stone")) == 1, "Missing reward");
        helper.assertTrue(!secondMenu.clickMenuButton(second, 49) && secondMenu.taken(49), "Duplicate choice");
        helper.assertTrue(secondMenu.clickMenuButton(second, 0), "Conflict consumed permission");
        var registry = helper.getLevel().registryAccess();
        var restored = StoneClaims.load(claims.save(new CompoundTag(), registry), registry);
        helper.assertTrue(!restored.claim(first.getUUID(), "air") && !restored.claim(UUID.randomUUID(), "fire"), "Lost claims");
        helper.succeed();
    }

    private static KeeperBoxMenu menu(GameTestHelper helper, StoneClaims claims, int x) {
        BlockPos pos = new BlockPos(x, 1, 1);
        helper.setBlock(pos, Kots3Blocks.BOX.get());
        return new KeeperBoxMenu(x, claims, (DeviceEntity) helper.getLevel().getBlockEntity(helper.absolutePos(pos)));
    }

    private static ServerPlayer player(GameTestHelper helper, String name) {
        var player = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), name));
        player.moveTo(helper.absolutePos(new BlockPos(1, 1, 2)), 0, 0);
        var data = new CompoundTag();
        data.putBoolean(DungeonRewards.BOX_UNLOCKED, true);
        player.getPersistentData().put(Player.PERSISTED_NBT_TAG, data);
        return player;
    }
}
