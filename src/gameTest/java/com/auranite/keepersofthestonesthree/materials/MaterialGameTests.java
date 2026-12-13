package com.auranite.keepersofthestonesthree.materials;

import com.auranite.keepersofthestonesthree.registry.Kots3Blocks;
import com.auranite.keepersofthestonesthree.registry.Kots3Items;
import com.auranite.keepersofthestonesthree.registry.Kots3Effects;
import com.auranite.keepersofthestonesthree.equipment.ElementalStoneCuriosHandler;
import com.auranite.keepersofthestonesthree.elements.fire.server.FireStoneAbilityHandler;
import com.mojang.authlib.GameProfile;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import top.theillusivec4.curios.api.CuriosApi;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import static com.auranite.keepersofthestonesthree.materials.MaterialItem.item;

@GameTestHolder("kots")
@PrefixGameTestTemplate(false)
public class MaterialGameTests {
    @GameTest(template = "empty")
    public static void temporaryPowerAndLock(GameTestHelper helper) {
        var player = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "KotsMaterials"));
        var tick = new PlayerTickEvent.Post(player);
        var equipment = new ElementalStoneCuriosHandler();
        TemporaryPowers.grant(player, "fire");
        equipment.onPlayerTick(tick);
        equipment.onPlayerTick(tick);
        helper.assertTrue(player.getInventory().countItem(Kots3Items.FIRE_SWORD.get()) == 1, "Expected a single temporary sword");
        helper.assertTrue(!ElementalStoneCuriosHandler.hasFireSetGranted(player), "Temporary power replaced armor");
        CuriosApi.getCuriosInventory(player).orElseThrow().getStacksHandler("stone").orElseThrow()
                .getStacks().setStackInSlot(0, new ItemStack(Kots3Items.FIRE_STONE.get()));
        equipment.onPlayerTick(tick);
        helper.assertTrue(player.getInventory().countItem(Kots3Items.FIRE_SWORD.get()) == 1, "Duplicate sword on transition");
        helper.assertTrue(ElementalStoneCuriosHandler.hasFireSetGranted(player), "Stone did not equip armor");
        player.getInventory().add(new ItemStack(item("energium_ingot")));
        player.tickCount = 10;
        PowerLock.tick(tick);
        helper.assertTrue(player.hasEffect(Kots3Effects.LOCK), "Ingot did not lock abilities");
        helper.assertTrue(!FireStoneAbilityHandler.tryUseFlameTongue(player), "Locked ability activated");
        player.discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void chargerResetsAndPersists(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 2, 2);
        helper.setBlock(pos, Kots3Blocks.CHARGER.get());
        DeviceEntity device = (DeviceEntity) helper.getBlockEntity(pos);
        device.inventory.setItem(0, new ItemStack(item("empty_battery"), 2));
        device.inventory.setItem(1, new ItemStack(Kots3Items.FIRE_STONE.get()));
        for (int i = 0; i < 450; i++) device.tick();
        device.inventory.setItem(1, new ItemStack(Kots3Items.ETHER_STONE.get()));
        for (int i = 0; i < 300; i++) device.tick();
        var registry = helper.getLevel().registryAccess();
        var saved = device.saveWithoutMetadata(registry);
        device.inventory.clearContent();
        device.loadWithComponents(saved, registry);
        for (int i = 0; i < 299; i++) device.tick();
        helper.assertTrue(device.inventory.getItem(2).isEmpty(), "Battery completed too soon");
        device.tick();
        for (int i = 0; i < 600; i++) device.tick();
        helper.assertTrue(device.inventory.getItem(2).is(item("ether_battery")), "Wrong battery");
        helper.assertTrue(device.inventory.getItem(0).getCount() == 1, "Occupied output consumed a battery");
        helper.assertTrue(device.inventory.getItem(1).is(Kots3Items.ETHER_STONE.get()), "Stone consumed");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void runePairs(GameTestHelper helper) {
        BlockPos pos = new BlockPos(2, 2, 2);
        helper.setBlock(pos, Kots3Blocks.CUTTER.get());
        DeviceEntity device = (DeviceEntity) helper.getBlockEntity(pos);
        var player = helper.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        var menu = new DeviceMenu(1, player.getInventory(), device.inventory, net.minecraft.world.inventory.DataSlot.standalone(), false);
        for (String series : Kots3Items.RUNES) {
            for (int tier = 1; tier < 3; tier++) {
                var input = new ItemStack(item(series + tier));
                device.inventory.setItem(0, input.copy());
                device.inventory.setItem(1, new ItemStack(item(series + (tier + 1))));
                device.tick();
                helper.assertTrue(device.inventory.getItem(2).isEmpty(), "Mixed tiers accepted");
                device.inventory.setItem(1, input);
                device.tick();
                helper.assertTrue(!device.inventory.getItem(0).isEmpty(), "Preview consumed a rune");
                helper.assertTrue(menu.quickMoveStack(player, 2).is(item(series + (tier + 1))), "Wrong rune tier");
                helper.assertTrue(device.inventory.isEmpty(), "Ingredients not consumed");
            }
        }
        helper.assertTrue(!device.inventory.canPlaceItem(0, new ItemStack(Items.DIRT)), "Non-rune accepted");
        helper.succeed();
    }
}
