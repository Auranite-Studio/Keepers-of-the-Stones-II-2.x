package com.auranite.keepersofthestonesthree.materials;

import com.auranite.keepersofthestonesthree.registry.Kots3Blocks;
import com.auranite.keepersofthestonesthree.registry.Kots3Items;
import com.auranite.keepersofthestonesthree.registry.Kots3Effects;
import com.auranite.keepersofthestonesthree.equipment.ElementalStoneCuriosHandler;
import com.auranite.keepersofthestonesthree.elements.fire.server.FireStoneAbilityHandler;
import com.auranite.abloom.util.ElementType;
import com.mojang.authlib.GameProfile;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotContext;
import top.theillusivec4.curios.api.type.capability.ICurioItem;
import java.util.List;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item;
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
    public static void rightClickEquipsStoneIntoEmptySlot(GameTestHelper helper) {
        var player = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "KotsRightClickStone"));
        var stacks = CuriosApi.getCuriosInventory(player).orElseThrow().getStacksHandler("stone").orElseThrow().getStacks();
        var equipment = new ElementalStoneCuriosHandler();

        for (Item stone : new Item[]{Kots3Items.FIRE_STONE.get(), item("lightning_stone")}) {
            player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new ItemStack(stone));
            var result = stone.use(helper.getLevel(), player, net.minecraft.world.InteractionHand.MAIN_HAND);
            helper.assertTrue(result.getResult().consumesAction(), "Right-click did not consume for " + stone);
            helper.assertTrue(stacks.getStackInSlot(0).is(stone), "Stone was not placed into empty slot: " + stone);
            helper.assertTrue(player.getMainHandItem().isEmpty(), "Stone remained in hand after equip: " + stone);
            equipment.onPlayerTick(new PlayerTickEvent.Post(player));
            stacks.setStackInSlot(0, ItemStack.EMPTY);
            equipment.onPlayerTick(new PlayerTickEvent.Post(player));
        }

        stacks.setStackInSlot(0, new ItemStack(Kots3Items.FIRE_STONE.get()));
        var held = new ItemStack(Kots3Items.WATER_STONE.get());
        player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, held);
        var occupied = Kots3Items.WATER_STONE.get().use(helper.getLevel(), player, net.minecraft.world.InteractionHand.MAIN_HAND);
        helper.assertFalse(occupied.getResult().consumesAction(), "Right-click consumed with occupied stone slot");
        helper.assertTrue(stacks.getStackInSlot(0).is(Kots3Items.FIRE_STONE.get()), "Occupied slot was replaced");
        helper.assertTrue(player.getMainHandItem().is(Kots3Items.WATER_STONE.get()), "Held stone was removed for occupied slot");
        player.discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void amplifierRingFitsTheRingSlot(GameTestHelper helper) {
        var player = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "KotsAmplifierRing"));
        var handler = CuriosApi.getCuriosInventory(player).orElseThrow();
        helper.assertTrue(handler.getStacksHandler("ring").isPresent(), "Missing standard ring slot");
        var context = new SlotContext("ring", player, 0, false, true);
        helper.assertTrue(CuriosApi.isStackValid(context, new ItemStack(item("amplifier_ring"))),
                "Ring rejected by the ring slot");
        helper.assertFalse(CuriosApi.isStackValid(context, new ItemStack(item("luck_coin"))),
                "Ring slot accepted a non-ring");
        helper.assertTrue(item("amplifier_ring") instanceof ICurioItem, "Ring must expose a curio capability");
        helper.assertTrue(((ICurioItem) item("amplifier_ring")).getAttributesTooltip(List.of(),
                        Item.TooltipContext.EMPTY, new ItemStack(item("amplifier_ring"))).isEmpty(),
                "Curios attribute list was not hidden");
        player.discard();
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void amplifierRingRollsFixedStatsOnEquip(GameTestHelper helper) {
        for (int i = 0; i < 200; i++) {
            List<AmplifierRingStats.Roll> sample = AmplifierRingStats.roll(helper.getLevel().random);
            helper.assertValueEqual(sample.stream().mapToInt(AmplifierRingStats.Roll::procs).sum(),
                    AmplifierRingStats.PROC_BUDGET, "Proc budget");
            for (var roll : sample) {
                helper.assertFalse(roll.stat().isElemental() == (roll.element() == null),
                        "Element mismatch for " + roll.stat());
                helper.assertFalse(roll.element() == ElementType.PRISMATIC, "Prismatic roll");
                helper.assertTrue(roll.procs() >= 0 && roll.procs() <= roll.stat().maxStep(),
                        "Proc count out of range for " + roll.stat());
                helper.assertValueEqual(roll.value(), roll.stat().valueAt(roll.procs()),
                        "Step value for " + roll.stat());
                if (roll.stat().isElemental()) {
                    helper.assertValueEqual(roll.describe().getStyle().getColor().getValue(),
                            AmplifierRingStats.elementColor(roll.element()),
                            "Element color for " + roll.element());
                }
            }
        }
        var player = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "KotsRingStats"));
        var ring = new ItemStack(item("amplifier_ring"));
        helper.assertTrue(AmplifierRingStats.read(ring).isEmpty(), "Ring started with fixed stats");
        var handler = CuriosApi.getCuriosInventory(player).orElseThrow();
        handler.getStacksHandler("ring").orElseThrow().getStacks().setStackInSlot(0, ring);
        tickCurios(player);
        var rolled = AmplifierRingStats.read(ring);
        helper.assertValueEqual(rolled.size(), AmplifierRingStats.STAT_COUNT, "Rolled stat count");
        helper.assertValueEqual(rolled.stream().map(AmplifierRingStats.Roll::stat).distinct().count(),
                (long) AmplifierRingStats.STAT_COUNT, "Duplicate stat types");
        for (var roll : rolled) {
            helper.assertTrue(roll.value() > 0, "Invalid value for " + roll.stat());
            helper.assertValueEqual(player.getAttributeValue(roll.attribute()), roll.amount(),
                    "Attribute for " + roll.stat());
        }
        helper.assertValueEqual(rolled.stream().mapToInt(AmplifierRingStats.Roll::procs).sum(),
                AmplifierRingStats.PROC_BUDGET, "Equipped proc budget");
        tickCurios(player);
        helper.assertValueEqual(AmplifierRingStats.read(ring), rolled, "Stats changed while worn");
        handler.getStacksHandler("ring").orElseThrow().getStacks().setStackInSlot(0, ItemStack.EMPTY);
        tickCurios(player);
        for (var roll : rolled) {
            helper.assertValueEqual(player.getAttributeValue(roll.attribute()), 0.0,
                    "Attribute stayed after unequip for " + roll.stat());
        }
        player.discard();
        helper.succeed();
    }

    private static void tickCurios(net.minecraft.server.level.ServerPlayer player) {
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(
                new net.neoforged.neoforge.event.tick.EntityTickEvent.Post(player));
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
