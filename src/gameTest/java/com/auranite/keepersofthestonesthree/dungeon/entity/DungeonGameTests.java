package com.auranite.keepersofthestonesthree.dungeon.entity;

import com.auranite.keepersofthestonesthree.dungeon.DungeonEntities;
import com.auranite.keepersofthestonesthree.registry.Kots3Blocks;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("kots")
@PrefixGameTestTemplate(false)
public class DungeonGameTests {
    @GameTest(template = "empty", batch = "dungeons")
    public static void dungeonTemplates(GameTestHelper helper) {
        for (String id : new String[]{"cursed_castle", "energium_temple"}) {
            boolean castle = id.equals("cursed_castle");
            var template = helper.getLevel().getStructureManager().get(ResourceLocation.fromNamespaceAndPath("kots", id)).orElseThrow();
            var vault = castle ? Kots3Blocks.CURSED_VAULT.get() : Kots3Blocks.ENERGIUM_VAULT.get();
            var vaults = template.filterBlocks(BlockPos.ZERO, new StructurePlaceSettings(), vault);
            helper.assertValueEqual(vaults.size(), castle ? 8 : 11, id + " vaults");
            var entities = template.save(new CompoundTag()).getList("entities", 10);
            String boss = castle ? "kots:cursed_keeper" : "kots:energium_golem";
            long count = entities.stream().map(CompoundTag.class::cast).filter(e -> boss.equals(e.getCompound("nbt").getString("id"))).count();
            helper.assertValueEqual(count, 1L, id + " boss");
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "dungeons")
    public static void keeperResumesWaveAndLands(GameTestHelper helper) {
        var keeper = helper.spawn(DungeonEntities.CURSED_KEEPER.get(), 1, 1, 1);
        var player = helper.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        var hit = keeper.damageSources().playerAttack(player);
        helper.assertFalse(keeper.hurt(hit, 10), "immune before landing");
        keeper.attackTick = 176;
        var state = new CompoundTag();
        keeper.addAdditionalSaveData(state);
        keeper.attackTick = 0;
        keeper.readAdditionalSaveData(state);
        keeper.customServerAiStep();
        helper.assertValueEqual(helper.getLevel().getEntities(DungeonEntities.CURSED_KNIGHT.get(),
                keeper.getBoundingBox().inflate(2), e -> true).size(), 1, "knight after reload");
        keeper.attackTick = 2195;
        keeper.customServerAiStep();
        helper.assertTrue(keeper.hurt(hit, 10), "vulnerable on landing");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "dungeons")
    public static void golemAttackWindows(GameTestHelper helper) {
        var golem = helper.spawn(DungeonEntities.ENERGIUM_GOLEM.get(), 1, 1, 1);
        golem.startAttack(5.5);
        helper.assertValueEqual(golem.motion(), DungeonMob.Motion.SLAM, "near target");
        golem.attackTick = 26;
        golem.customServerAiStep();
        helper.assertValueEqual(golem.attackTick, 0, "slam completed");
        golem.startAttack(8);
        helper.assertValueEqual(golem.motion(), DungeonMob.Motion.CORE, "far target");
        golem.attackTick = 41;
        golem.customServerAiStep();
        helper.assertValueEqual(golem.attackTick, 0, "core completed");
        helper.succeed();
    }
}
