package com.auranite.keepersofthestonesthree.dungeon.entity;

import com.auranite.abloom.init.AbloomModAttributes;
import com.auranite.keepersofthestonesthree.dungeon.DungeonEntities;
import com.auranite.keepersofthestonesthree.dungeon.entity.WatchMob.Pose;
import com.auranite.keepersofthestonesthree.materials.MaterialItem;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.PlayLevelSoundEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("kots")
@PrefixGameTestTemplate(false)
public class WatchGameTests {
    @GameTest(template = "empty", batch = "watch")
    public static void houndStepsAndChain(GameTestHelper helper) {
        var dog = helper.spawn(DungeonEntities.CURSED_HOUND.get(), 2, 1, 2);
        var ground = dog.blockPosition().below();
        var sounds = new ArrayList<SoundEvent>();
        Consumer<PlayLevelSoundEvent.AtPosition> listener = event -> {
            if (event.getPosition().equals(dog.position())) sounds.add(event.getSound().value());
        };
        NeoForge.EVENT_BUS.addListener(listener);
        try {
            dog.playStepSound(ground, Blocks.GRASS_BLOCK.defaultBlockState());
            dog.playStepSound(ground, Blocks.STONE.defaultBlockState());
            helper.assertValueEqual(sounds, List.of(SoundEvents.GRASS_STEP, SoundEvents.CHAIN_STEP, SoundEvents.STONE_STEP),
                    "Surface steps with one chain rattle per stride");
            sounds.clear();
            dog.start(Pose.CROUCH);
            dog.playStepSound(ground, Blocks.STONE.defaultBlockState());
            helper.assertTrue(sounds.isEmpty(), "Silent before pounce");
        } finally {
            NeoForge.EVENT_BUS.unregister(listener);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "watch")
    public static void bellWarnsHoundOnlyOnThirdSwing(GameTestHelper helper) {
        var bell = helper.spawn(DungeonEntities.WANDERING_BELL.get(), 2, 1, 2);
        var dog = helper.spawn(DungeonEntities.CURSED_HOUND.get(), 3, 1, 2);
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setPos(dog.position());
        player.setShiftKeyDown(true);
        bell.beat(player);
        helper.assertValueEqual(bell.action(), Pose.IDLE, "Sneaking past bell");
        player.setShiftKeyDown(false);
        bell.beat(player);
        for (int i = 0; i < 35; i++) bell.beat(player);
        dog.customServerAiStep();
        helper.assertValueEqual(bell.action(), Pose.SWING, "Still swinging");
        helper.assertValueEqual(dog.action(), Pose.IDLE, "No early trail");
        bell.beat(player);
        dog.customServerAiStep();
        helper.assertValueEqual(bell.action(), Pose.RING, "Third swing rings");
        helper.assertValueEqual(dog.action(), Pose.SNIFF, "Hound found the reported position");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "watch")
    public static void interruptBellAndBanner(GameTestHelper helper) {
        var bell = helper.spawn(DungeonEntities.WANDERING_BELL.get(), 1, 1, 1);
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        player.setPos(bell.position());
        bell.beat(player);
        helper.assertValueEqual(bell.action(), Pose.SWING, "Bell triggered");
        bell.hurt(bell.damageSources().generic(), 1);
        for (int i = 0; i < 40; i++) bell.beat(player);
        helper.assertValueEqual(bell.action(), Pose.IDLE, "Interrupted bell stays quiet");
        var bearer = helper.spawn(DungeonEntities.CURSED_STANDARD_BEARER.get(), 2, 1, 2);
        var guard = helper.spawn(DungeonEntities.CURSED_SQUIRE.get(), 3, 1, 2);
        var knight = helper.spawn(DungeonEntities.CURSED_KNIGHT.get(), 2, 1, 3);
        var resistance = guard.getAttribute(AbloomModAttributes.ALL_RESIST_MOD);
        var knightResistance = knight.getAttribute(AbloomModAttributes.ALL_RESIST_MOD);
        knightResistance.setBaseValue(0.15);
        bearer.start(Pose.RALLY);
        guard.customServerAiStep();
        knight.customServerAiStep();
        helper.assertValueEqual(resistance.getValue(), 0.20, "Squire gains all-element resistance");
        helper.assertValueEqual(guard.getAttributeValue(Attributes.KNOCKBACK_RESISTANCE), 0.5, "Squire knockback resistance");
        helper.assertValueEqual(knightResistance.getValue(), 0.35, "Rally adds to knight resistance");
        knight.setPos(bearer.position().add(9, 0, 0));
        knight.customServerAiStep();
        helper.assertValueEqual(knightResistance.getValue(), 0.15, "Leaving rally restores knight resistance");
        bearer.hurt(bearer.damageSources().generic(), 1);
        guard.customServerAiStep();
        helper.assertValueEqual(bearer.action(), Pose.FOLD, "Folding on damage");
        helper.assertValueEqual(resistance.getValue(), 0.0, "Protection ends");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "watch")
    public static void overlappingBannersProtectCursedMobsOnce(GameTestHelper helper) {
        var first = helper.spawn(DungeonEntities.CURSED_STANDARD_BEARER.get(), 2, 1, 2);
        var second = helper.spawn(DungeonEntities.CURSED_STANDARD_BEARER.get(), 3, 1, 2);
        var hound = helper.spawn(DungeonEntities.CURSED_HOUND.get(), 1, 1, 2);
        var guide = helper.spawn(DungeonEntities.CURSED_LAMPLIGHTER.get(), 2, 1, 3);
        var bell = helper.spawn(DungeonEntities.WANDERING_BELL.get(), 2, 2, 1);
        var keeper = helper.spawn(DungeonEntities.CURSED_KEEPER.get(), 3, 1, 3);
        var golem = helper.spawn(DungeonEntities.ENERGIUM_GOLEM.get(), 1, 1, 1);
        first.start(Pose.RALLY);
        second.start(Pose.RALLY);
        var resistance = AbloomModAttributes.ALL_RESIST_MOD;
        for (var mob : List.of(first, second, hound, guide, bell, keeper)) {
            StandardBearer.updateProtection(mob);
            helper.assertValueEqual(mob.getAttributeValue(resistance), 0.20, "Single bonus for " + mob.getType());
        }
        StandardBearer.updateProtection(golem);
        helper.assertValueEqual(golem.getAttributeValue(resistance), 0.0, "Temple golem excluded");
        first.start(Pose.FOLD);
        hound.customServerAiStep();
        helper.assertValueEqual(hound.getAttributeValue(resistance), 0.20, "Second banner still protects hound");
        second.discard();
        hound.customServerAiStep();
        helper.assertValueEqual(hound.getAttributeValue(resistance), 0.0, "Last banner gone");
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "watch")
    public static void flowerRequiresDestination(GameTestHelper helper) {
        var guide = helper.spawn(DungeonEntities.CURSED_LAMPLIGHTER.get(), 2, 1, 2);
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        var flowers = new ItemStack(MaterialItem.item("tears_flower"), 2);
        player.setItemInHand(InteractionHand.MAIN_HAND, flowers);
        guide.mobInteract(player, InteractionHand.MAIN_HAND);
        helper.assertValueEqual(guide.action(), Pose.REFUSE, "No nearby ruins");
        helper.assertValueEqual(flowers.getCount(), 2, "Flower retained");
        guide.guide(player, InteractionHand.MAIN_HAND, guide.blockPosition());
        helper.assertValueEqual(flowers.getCount(), 1, "One flower for a known arch");
        guide.mobInteract(player, InteractionHand.MAIN_HAND);
        helper.assertValueEqual(flowers.getCount(), 1, "No duplicate payment");
        helper.succeed();
    }
}
