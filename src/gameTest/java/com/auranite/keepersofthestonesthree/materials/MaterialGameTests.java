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
import net.minecraft.world.level.block.entity.vault.VaultBlockEntity;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.core.registries.Registries;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import static com.auranite.keepersofthestonesthree.materials.MaterialItem.item;

@GameTestHolder("kots")
@PrefixGameTestTemplate(false)
public class MaterialGameTests {
    @GameTest(template = "empty")
    public static void creativeTabs(GameTestHelper helper) {
        var level = helper.getLevel();
        var parameters = new net.minecraft.world.item.CreativeModeTab.ItemDisplayParameters(
                level.enabledFeatures(), false, level.registryAccess());
        var seen = new java.util.HashSet<net.minecraft.world.item.Item>();
        for (var entry : com.auranite.keepersofthestonesthree.registry.Kots3Tabs.REGISTRY.getEntries()) {
            var tab = entry.get();
            tab.buildContents(parameters);
            helper.assertTrue(tab.shouldDisplay(), "Empty tab " + entry.getId());
            helper.assertTrue(tab.getDisplayItems().stream().anyMatch(stack -> stack.is(tab.getIconItem().getItem())),
                    "Missing icon item in " + entry.getId());
            for (var stack : tab.getDisplayItems()) {
                helper.assertTrue(seen.add(stack.getItem()), "Duplicate tab item " + stack);
            }
        }
        for (var entry : Kots3Blocks.REGISTRY.getEntries()) {
            if (entry != Kots3Blocks.CURSED_PORTAL) {
                helper.assertTrue(seen.contains(entry.get().asItem()), "Missing block " + entry.getId());
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "portal")
    public static void portalLoadsTerrainBeforeChoosingExit(GameTestHelper helper) {
        var level = helper.getLevel();
        var portal = Kots3Blocks.CURSED_PORTAL.get();
        var origin = helper.absolutePos(BlockPos.ZERO);
        var anchor = new BlockPos((origin.getX() & ~15) + 1032, level.getMinBuildHeight() - 100, (origin.getZ() & ~15) + 8);
        helper.assertFalse(level.hasChunkAt(anchor), "Expected an unloaded destination");
        var exit = portal.arrival(level, anchor).orElseThrow();
        helper.assertTrue(exit.getY() > level.getMinBuildHeight(), "Exit at world floor");
        helper.assertTrue(level.getBlockState(exit.below()).is(net.minecraft.world.level.block.Blocks.OBSIDIAN), "No platform");
        helper.assertTrue(level.getBlockState(exit).is(portal) && level.getBlockState(exit.above()).is(portal), "Blocked exit");
        helper.assertValueEqual(portal.arrival(level, anchor).orElseThrow(), exit, "Reused portal");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void stoneEquipmentAndLock(GameTestHelper helper) {
        var player = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "KotsMaterials"));
        var tick = new PlayerTickEvent.Post(player);
        var equipment = new ElementalStoneCuriosHandler();
        player.getInventory().add(new ItemStack(Kots3Items.FIRE_SWORD.get()));
        player.getPersistentData().put("Kots3TemporaryPowers", new net.minecraft.nbt.CompoundTag());
        equipment.onPlayerLogin(new net.neoforged.neoforge.event.entity.player.PlayerEvent.PlayerLoggedInEvent(player));
        helper.assertFalse(player.getPersistentData().contains("Kots3TemporaryPowers"), "Stale powers on login");
        helper.assertValueEqual(player.getInventory().countItem(Kots3Items.FIRE_SWORD.get()), 0, "Leftover sword without stone");
        CuriosApi.getCuriosInventory(player).orElseThrow().getStacksHandler("stone").orElseThrow()
                .getStacks().setStackInSlot(0, new ItemStack(Kots3Items.FIRE_STONE.get()));
        equipment.onPlayerTick(tick);
        helper.assertTrue(player.getInventory().countItem(Kots3Items.FIRE_SWORD.get()) == 1, "Expected one sword from stone");
        helper.assertTrue(ElementalStoneCuriosHandler.hasFireSetGranted(player), "Stone did not equip armor");
        player.getInventory().add(new ItemStack(item("energium_ingot")));
        player.tickCount = 10;
        PowerLock.tick(tick);
        helper.assertTrue(player.hasEffect(Kots3Effects.LOCK), "Ingot did not lock abilities");
        helper.assertTrue(FireStoneAbilityHandler.tryUseFlameTongue(player), "Lock prevented ability use");
        helper.assertValueEqual(PowerLock.stoneDamage(player, 20), 5F, "Stone damage under lock");
        player.discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void keepersBoxPlacement(GameTestHelper helper) {
        var pos = new BlockPos(2, 2, 2);
        helper.setBlock(pos, Kots3Blocks.BOX.get());
        var box = helper.getBlockEntity(pos);
        helper.assertTrue(box instanceof DeviceEntity && box.getType().isValid(box.getBlockState()), "Invalid keepers box");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void vaultKeysPersist(GameTestHelper helper) {
        for (String material : new String[]{"energium", "cursed"}) {
            BlockPos pos = new BlockPos(2, 2, 2);
            helper.setBlock(pos, material.equals("energium") ? Kots3Blocks.ENERGIUM_VAULT.get() : Kots3Blocks.CURSED_VAULT.get());
            var vault = (VaultBlockEntity) helper.getBlockEntity(pos);
            var registry = helper.getLevel().registryAccess();
            vault.loadWithComponents(vault.saveWithoutMetadata(registry), registry);
            helper.assertTrue(vault.getConfig().keyItem().is(item(material + "_key")), material + " key");
            helper.assertValueEqual(vault.getConfig().lootTable().location(), ResourceLocation.parse("kots:vaults/" + material), "vault loot");
        }
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void isolatedToolsDoNotSuppressOtherSources(GameTestHelper helper) {
        var player = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "KotsIsolation"));
        var tool = new ItemStack(item("energium_pickaxe"));
        tool.enchant(player.registryAccess().holderOrThrow(ResourceKey.create(Registries.ENCHANTMENT, ResourceLocation.parse("kots:isolation"))), 1);
        player.getInventory().add(tool);
        player.getInventory().add(new ItemStack(item("energium_armor_helmet")));
        player.tickCount = 10;
        PowerLock.tick(new PlayerTickEvent.Post(player));
        helper.assertFalse(player.hasEffect(Kots3Effects.LOCK), "Isolated tool or unequipped helmet applied lock");
        player.getInventory().add(new ItemStack(item("energium_axe")));
        PowerLock.tick(new PlayerTickEvent.Post(player));
        helper.assertTrue(player.hasEffect(Kots3Effects.LOCK), "Unenchanted axe did not apply lock");
        player.discard();
        helper.succeed();
    }
}
