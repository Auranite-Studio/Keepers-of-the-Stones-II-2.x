package com.auranite.keepersofthestonesthree.dungeon.entity;

import com.auranite.abloom.util.ElementResistanceManager;
import com.auranite.abloom.util.ElementResistanceManager.Resistance;
import com.auranite.abloom.util.ElementType;
import com.auranite.keepersofthestonesthree.dungeon.DungeonEntities;
import com.auranite.keepersofthestonesthree.registry.Kots3Blocks;
import com.auranite.keepersofthestonesthree.registry.Kots3Effects;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("kots")
@PrefixGameTestTemplate(false)
public class DungeonGameTests {
    @GameTest(template = "empty", batch = "dungeons")
    public static void keeperWaterHealing(GameTestHelper helper) {
        var keeper = helper.spawn(DungeonEntities.CURSED_KEEPER.get(), 1, 1, 1);
        var state = new CompoundTag();
        keeper.addAdditionalSaveData(state);
        state.putBoolean("Grounded", true);
        state.putString("Spell", "WATER");
        state.putInt("AttackTick", 69);
        keeper.readAdditionalSaveData(state);
        keeper.setHealth(400);
        keeper.customServerAiStep();
        keeper.setNoAi(true);
        helper.runAfterDelay(55, () -> {
            helper.assertValueEqual(keeper.getHealth(), 450F, "Healing from one water spell");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", batch = "dungeons")
    public static void dungeonResistanceTagsLoadInAbloom(GameTestHelper helper) {
        var golem = DungeonEntities.ENERGIUM_GOLEM.get();
        for (EntityType<?> mob : java.util.List.of(DungeonEntities.CURSED_KEEPER.get(),
                DungeonEntities.CURSED_KNIGHT.get(), DungeonEntities.CURSED_SQUIRE.get(),
                DungeonEntities.CURSED_HOUND.get(), DungeonEntities.CURSED_STANDARD_BEARER.get(),
                DungeonEntities.WANDERING_BELL.get(), DungeonEntities.CURSED_LAMPLIGHTER.get(), golem)) {
            for (ElementType element : ElementType.values()) {
                Resistance expected = switch (element) {
                    case PHYSICAL -> Resistance.WEAKNESS;
                    case ENERGY -> mob == golem ? Resistance.ZERO : Resistance.WEAKNESS;
                    case WIND, WATER, FIRE -> mob == golem ? Resistance.HALF_RESIST : Resistance.ZERO;
                    default -> Resistance.ZERO;
                };
                helper.assertValueEqual(ElementResistanceManager.getResistance(mob, element), expected,
                        mob.getDescriptionId() + " / " + element);
            }
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "dungeons")
    public static void squireBitesOnceAtCloseRange(GameTestHelper helper) {
        var guard = helper.spawn(DungeonEntities.CURSED_SQUIRE.get(), 2, 1, 2);
        var victim = helper.spawn(EntityType.COW, 3, 1, 2);
        var behind = helper.spawn(EntityType.COW, 1, 1, 2);
        guard.setTarget(victim);
        for (int i = 0; i < 36; i++) guard.customServerAiStep();
        helper.assertValueEqual(guard.attackTick, 6, "Close target starts bite");
        helper.assertValueEqual(victim.getHealth(), victim.getMaxHealth(), "Windup");
        guard.customServerAiStep();
        float health = victim.getHealth();
        helper.assertTrue(health < victim.getMaxHealth() && victim.getLastHurtByMob() == guard, "Bite attributed to squire");
        victim.invulnerableTime = 0;
        guard.customServerAiStep();
        helper.assertValueEqual(victim.getHealth(), health, "One hit per bite");
        helper.assertValueEqual(behind.getHealth(), behind.getMaxHealth(), "Rear target");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "dungeons")
    public static void breathCoversBothSidesAndStopsAtWall(GameTestHelper helper) {
        var keeper = helper.spawn(DungeonEntities.CURSED_KEEPER.get(), 3, 1, 1);
        keeper.setYRot(0);
        keeper.setXRot(0);
        var left = helper.spawn(EntityType.COW, 1, 1, 4);
        var right = helper.spawn(EntityType.COW, 5, 1, 4);
        var hidden = helper.spawn(EntityType.COW, 3, 1, 5);
        var side = helper.spawn(EntityType.COW, 5, 1, 2);
        helper.setBlock(3, 2, 3, Blocks.STONE);
        var hits = new java.util.ArrayList<net.minecraft.world.entity.Entity>();
        keeper.breathe(ParticleTypes.FLAME, 1, 5, hits::add);
        helper.assertTrue(hits.contains(left) && hits.contains(right), "Both sides of cone");
        helper.assertFalse(hits.contains(hidden) || hits.contains(side), "Wall and outside cone");
        helper.assertValueEqual(hits.size(), 2, "One hit per target per tick");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "dungeons")
    public static void shieldBlocksOnlyFromFront(GameTestHelper helper) {
        var knight = helper.spawn(DungeonEntities.CURSED_KNIGHT.get(), 2, 1, 2);
        var player = helper.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        player.setPos(knight.position().add(1, 0, 0));
        player.setItemInHand(InteractionHand.OFF_HAND, new ItemStack(Items.SHIELD));
        player.startUsingItem(InteractionHand.OFF_HAND);
        var source = knight.damage("cursed_knight_ds");
        player.setYHeadRot(90);
        helper.assertFalse(DungeonMob.blocked(player, source, 5), "Shield still rising");
        for (int i = 0; i < 5; i++) player.tick();
        player.setYHeadRot(90);
        for (int i = 0; i < 4; i++) helper.assertTrue(DungeonMob.blocked(player, source, 5), "Front attack blocked");
        helper.assertValueEqual(player.getOffhandItem().getDamageValue(), 0, "Early shield wear");
        helper.assertTrue(DungeonMob.blocked(player, knight.damage("elemental_powers"), 10), "Fire blocked separately");
        player.setYHeadRot(-90);
        helper.assertFalse(DungeonMob.blocked(player, source, 5), "Rear attack bypasses shield");
        helper.assertValueEqual(player.getOffhandItem().getDamageValue(), 0, "Rear hit counted");
        player.setYHeadRot(90);
        helper.assertTrue(DungeonMob.blocked(player, source, 5), "Fifth block");
        helper.assertValueEqual(player.getOffhandItem().getDamageValue(), 1, "Knight shield wear");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "dungeons")
    public static void coreBlockedOncePerShot(GameTestHelper helper) {
        var golem = helper.spawn(DungeonEntities.ENERGIUM_GOLEM.get(), 1, 1, 1);
        var player = helper.makeMockPlayer(net.minecraft.world.level.GameType.SURVIVAL);
        player.setPos(golem.position().add(4, 0, 0));
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.SHIELD));
        player.startUsingItem(InteractionHand.MAIN_HAND);
        for (int i = 0; i < 5; i++) player.tick();
        player.setYHeadRot(90);
        var source = golem.damage("energium_golem_ds");
        float health = player.getHealth();
        golem.hitCore(player, source);
        int wear = player.getMainHandItem().getDamageValue();
        helper.assertTrue(wear > 0, "Core should damage shield");
        for (int i = 1; i < 12; i++) golem.hitCore(player, source);
        helper.assertValueEqual(player.getMainHandItem().getDamageValue(), wear, "One shield hit per shot");
        helper.assertValueEqual(player.getHealth(), health, "Core blocked");
        helper.assertFalse(player.hasEffect(Kots3Effects.LOCK), "Blocked core locked powers");
        golem.finishAttack();
        player.setYHeadRot(-90);
        player.getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.MAX_HEALTH).setBaseValue(60);
        player.setHealth(60);
        player.invulnerableTime = 0;
        golem.hitCore(player, source);
        helper.assertTrue(player.getHealth() < 60 && player.hasEffect(Kots3Effects.LOCK), "Rear core hit");
        helper.succeed();
    }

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
        float standingHeight = keeper.getBbHeight();
        keeper.attackTick = 81;
        keeper.customServerAiStep();
        helper.assertTrue(keeper.getEyeHeight() > standingHeight && keeper.getBbHeight() > keeper.getEyeHeight(), "Hovering head");
        keeper.attackTick = 138;
        keeper.customServerAiStep();
        helper.assertTrue(keeper.getEyeHeight() > standingHeight, "Summoning while hovering");
        keeper.attackTick = 176;
        var state = new CompoundTag();
        keeper.addAdditionalSaveData(state);
        keeper.attackTick = 0;
        keeper.readAdditionalSaveData(state);
        helper.assertTrue(keeper.getEyeHeight() > standingHeight, "Hover restored");
        keeper.customServerAiStep();
        helper.assertValueEqual(helper.getLevel().getEntities(DungeonEntities.CURSED_KNIGHT.get(),
                keeper.getBoundingBox().inflate(2), e -> true).size(), 1, "knight after reload");
        keeper.attackTick = 2195;
        keeper.customServerAiStep();
        helper.assertTrue(keeper.hurt(hit, 10), "vulnerable on landing");
        helper.assertValueEqual(keeper.getBbHeight(), standingHeight, "Standing hitbox restored");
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
