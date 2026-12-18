package com.auranite.keepersofthestonesthree;

import com.auranite.abloom.handler.ElementDamageHandler;
import com.auranite.abloom.init.AbloomModAttributes;
import com.auranite.abloom.registries.ElementalWeaponRegistry;
import com.auranite.abloom.util.ElementType;
import com.auranite.keepersofthestonesthree.elements.lightning.server.LightningStoneAbilityHandler;
import com.auranite.keepersofthestonesthree.equipment.ElementalStoneCuriosHandler;
import com.auranite.keepersofthestonesthree.registry.Kots3Effects;
import com.auranite.keepersofthestonesthree.registry.Kots3Items;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;

@GameTestHolder("kots")
@PrefixGameTestTemplate(false)
public class LightningStoneGameTests {
    private static final LightningStoneAbilityHandler HANDLER = new LightningStoneAbilityHandler();

    private static ServerPlayer createPlayer(GameTestHelper helper) {
        ServerPlayer player = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "Kots-Lightning"));
        player.setPos(helper.absoluteVec(new Vec3(1.5, 1.0, 1.5)));
        player.setYRot(0);
        player.setXRot(0);
        WindStoneGameTests.setStone(player, Kots3Items.LIGHTNING_STONE.get());
        player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Kots3Items.LIGHTNING_FALCHION.get()));
        HANDLER.onPlayerTick(new PlayerTickEvent.Post(player));
        return player;
    }

    private static Villager target(GameTestHelper helper) {
        Villager target = helper.spawn(EntityType.VILLAGER, new BlockPos(1, 1, 4));
        target.setNoAi(true);
        target.setNoGravity(true);
        target.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
        target.setHealth(1000);
        return target;
    }

    private static void close(ServerPlayer player) {
        HANDLER.onPlayerLogout(new PlayerEvent.PlayerLoggedOutEvent(player));
        player.discard();
    }

    private static int charge(ServerPlayer player) {
        return player.getPersistentData().getCompound("Kots3LightningState").getInt("Charge");
    }

    private static void assertClose(GameTestHelper helper, double actual, double expected, String message) {
        helper.assertTrue(Math.abs(actual - expected) < 0.001, message + ": expected " + expected + ", was " + actual);
    }

    @GameTest(template = "empty", batch = "lightning_stone")
    public static void stagesAndDoubleCriticalRewards(GameTestHelper helper) {
        var stages = ElementalWeaponRegistry.getStages(ResourceLocation.parse("kots:lightning_falchion"));
        helper.assertValueEqual(stages.stream().map(stage -> stage.element()).toList(),
                List.of(ElementType.PHYSICAL, ElementType.PHYSICAL, ElementType.ELECTRIC, ElementType.ELECTRIC, ElementType.ELECTRIC), "elements");
        helper.assertValueEqual(stages.stream().map(stage -> stage.accumulation()).toList(), List.of(2F, 5F, 3F, 7F, 10F), "RP");
        helper.assertValueEqual(stages.stream().map(stage -> stage.damageMultiplier()).toList(), List.of(0.2F, 0.4F, 0.6F, 0.8F, 1F), "multipliers");
        ServerPlayer player = createPlayer(helper);
        try {
            assertClose(helper, player.getAttributeValue(AbloomModAttributes.CRIT_CHANCE), 0.72, "critical bonus");
            player.getAttribute(AbloomModAttributes.CRIT_CHANCE).setBaseValue(2);
            Villager target = target(helper);
            target.hurt(player.damageSources().playerAttack(player), 10);
            assertClose(helper, 1000 - target.getHealth(), 8, "double critical first stage");
            helper.assertValueEqual(charge(player), 5, "double critical reward");
            target.invulnerableTime = 0;
            ElementDamageHandler.dealElementDamage(target, ElementType.ELECTRIC, 1, 100, player, false);
            helper.assertValueEqual(charge(player), 40, "electric resonance reward");
            ElementDamageHandler.triggerShatteredResonanceExplosion(target, ElementType.ELECTRIC, 1, 0, player);
            helper.assertValueEqual(charge(player), 75, "shattered resonance reward");
            helper.succeed();
        } finally { close(player); }
    }

    @GameTest(template = "empty", batch = "lightning_stone")
    public static void dischargeDamageEffectAndPowerLock(GameTestHelper helper) {
        ServerPlayer player = createPlayer(helper);
        try {
            Villager target = target(helper);
            player.getAttribute(AbloomModAttributes.CRIT_CHANCE).setBaseValue(-2);
            helper.assertFalse(LightningStoneAbilityHandler.tryUseDischarge(player, target), "empty charge");
            for (int i = 0; i < 3; i++) LightningStoneAbilityHandler.onElectricResonance(player, target);
            double weather = player.getAttributeValue(AbloomModAttributes.ELECTRIC_DMG_BONUS);
            helper.assertTrue(LightningStoneAbilityHandler.tryUseDischarge(player, target), "full charge");
            assertClose(helper, 1000 - target.getHealth(), 12 * (1 + weather), "discharge damage");
            helper.assertValueEqual(charge(player), 0, "spent charge");
            helper.assertValueEqual(target.getEffect(Kots3Effects.CURRENT_CONDUCTOR).getDuration(), 140, "effect duration");
            assertClose(helper, target.getAttributeValue(AbloomModAttributes.ELECTRIC_RESIST_MOD), -0.08, "resistance reduction");
            target.removeEffect(Kots3Effects.CURRENT_CONDUCTOR);
            assertClose(helper, target.getAttributeValue(AbloomModAttributes.ELECTRIC_RESIST_MOD), 0, "resistance restored");
            for (int i = 0; i < 3; i++) LightningStoneAbilityHandler.onElectricResonance(player, target);
            player.addEffect(new net.minecraft.world.effect.MobEffectInstance(Kots3Effects.LOCK, 100));
            float health = target.getHealth();
            helper.assertTrue(LightningStoneAbilityHandler.tryUseDischarge(player, target), "locked discharge");
            assertClose(helper, health - target.getHealth(), 3 * (1 + weather), "locked damage");
            helper.assertTrue(ElementalStoneCuriosHandler.isBoundWeapon(player.getMainHandItem()), "bound weapon");
            helper.succeed();
        } finally { close(player); }
    }

    @GameTest(template = "empty", batch = "lightning_stone")
    public static void weatherAndDeactivation(GameTestHelper helper) {
        ServerPlayer player = createPlayer(helper);
        var level = helper.getLevel();
        float rain = level.getRainLevel(1), thunder = level.getThunderLevel(1);
        try {
            level.setRainLevel(0);
            level.setThunderLevel(0);
            HANDLER.onPlayerTick(new PlayerTickEvent.Post(player));
            assertClose(helper, player.getAttributeValue(AbloomModAttributes.ELECTRIC_DMG_BONUS), 0, "clear weather");
            level.setRainLevel(1);
            HANDLER.onPlayerTick(new PlayerTickEvent.Post(player));
            assertClose(helper, player.getAttributeValue(AbloomModAttributes.ELECTRIC_DMG_BONUS), 0.07, "rain");
            level.setThunderLevel(1);
            HANDLER.onPlayerTick(new PlayerTickEvent.Post(player));
            assertClose(helper, player.getAttributeValue(AbloomModAttributes.ELECTRIC_DMG_BONUS), 0.07, "thunder does not stack");
            LightningStoneAbilityHandler.onElectricResonance(player, target(helper));
            WindStoneGameTests.setStone(player, Items.AIR);
            HANDLER.onPlayerTick(new PlayerTickEvent.Post(player));
            assertClose(helper, player.getAttributeValue(AbloomModAttributes.CRIT_CHANCE), 0, "crit removed");
            assertClose(helper, player.getAttributeValue(AbloomModAttributes.ELECTRIC_DMG_BONUS), 0, "weather bonus removed");
            helper.assertValueEqual(charge(player), 0, "charge removed");
            helper.succeed();
        } finally {
            level.setRainLevel(rain);
            level.setThunderLevel(thunder);
            close(player);
        }
    }

    @GameTest(template = "empty", batch = "lightning_stone")
    public static void doubleCriticalWithoutHealthDamageDoesNotAwardCharge(GameTestHelper helper) {
        ServerPlayer player = createPlayer(helper);
        Villager target = target(helper);
        Consumer<LivingDamageEvent.Pre> noDamage = event -> {
            if (event.getEntity() == target) event.setNewDamage(0);
        };
        try {
            player.getAttribute(AbloomModAttributes.CRIT_CHANCE).setBaseValue(2);
            NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, noDamage);
            target.hurt(player.damageSources().playerAttack(player), 10);
            helper.assertValueEqual(charge(player), 0, "unconfirmed double critical");
            helper.succeed();
        } finally {
            NeoForge.EVENT_BUS.unregister(noDamage);
            close(player);
        }
    }
}
