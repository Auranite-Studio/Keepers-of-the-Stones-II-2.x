package com.auranite.keepersofthestonesthree.materials;

import com.auranite.keepersofthestonesthree.registry.Kots3Effects;
import com.auranite.keepersofthestonesthree.registry.Kots3Items;
import com.mojang.authlib.GameProfile;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.level.GameType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import top.theillusivec4.curios.api.CuriosApi;

import java.util.UUID;

@GameTestHolder("kots")
@PrefixGameTestTemplate(false)
public class CurseGameTests {
    @GameTest(template = "empty", batch = "curse")
    public static void cursePulseAndPause(GameTestHelper helper) {
        var player = helper.makeMockPlayer(GameType.SURVIVAL);
        double damage = player.getAttributeValue(Attributes.ATTACK_DAMAGE);
        double speed = player.getAttributeValue(Attributes.ATTACK_SPEED);
        float health = player.getHealth();
        player.addEffect(new MobEffectInstance(Kots3Effects.CURSE, 200));
        helper.assertValueEqual(player.getAttributeValue(Attributes.ATTACK_DAMAGE), damage - 0.25, "Damage penalty");
        helper.assertValueEqual(player.getAttributeValue(Attributes.ATTACK_SPEED), speed - 0.25, "Speed penalty");
        var curse = Kots3Effects.CURSE.get();
        for (int i = 0; i < 600; i++) curse.applyEffectTick(player, 0);
        player.removeEffect(Kots3Effects.CURSE);
        helper.assertValueEqual(player.getAttributeValue(Attributes.ATTACK_DAMAGE), damage, "Penalty removed");
        player.addEffect(new MobEffectInstance(Kots3Effects.CURSE, 200));
        for (int i = 0; i < 600; i++) curse.applyEffectTick(player, 0);
        helper.assertValueEqual(player.getHealth(), health, "No early pulse");
        curse.applyEffectTick(player, 0);
        helper.assertValueEqual(player.getHealth(), health - 6, "Pulse after resuming");
        player.invulnerableTime = 0;
        for (int i = 0; i < 960; i++) curse.applyEffectTick(player, 1);
        helper.assertValueEqual(player.getHealth(), health - 6, "Level II did not reset");
        curse.applyEffectTick(player, 1);
        helper.assertValueEqual(player.getHealth(), health - 12, "Level II pulse");
        player.discard();
        helper.succeed();
    }

    @GameTest(template = "empty", batch = "curse")
    public static void curseProtection(GameTestHelper helper) {
        var player = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "CurseProtection"));
        var stones = CuriosApi.getCuriosInventory(player).orElseThrow().getStacksHandler("stone").orElseThrow().getStacks();
        stones.setStackInSlot(0, new ItemStack(Kots3Items.FIRE_STONE.get()));
        CursedWorldExposure.refresh(player);
        helper.assertFalse(player.hasEffect(Kots3Effects.CURSE), "Equipped stone");
        stones.setStackInSlot(0, ItemStack.EMPTY);
        player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(MaterialItem.item("energium_armor_helmet")));
        player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(MaterialItem.item("energium_armor_chestplate")));
        player.setItemSlot(EquipmentSlot.LEGS, new ItemStack(MaterialItem.item("energium_armor_leggings")));
        player.setItemSlot(EquipmentSlot.FEET, new ItemStack(MaterialItem.item("energium_armor_boots")));
        CursedWorldExposure.refresh(player);
        helper.assertFalse(player.hasEffect(Kots3Effects.CURSE), "Full energium armor");
        player.setItemSlot(EquipmentSlot.HEAD, ItemStack.EMPTY);
        CursedWorldExposure.refresh(player);
        helper.assertValueEqual(player.getEffect(Kots3Effects.CURSE).getDuration(), 200, "Incomplete armor");
        player.removeEffect(Kots3Effects.CURSE);
        player.addEffect(new MobEffectInstance(Kots3Effects.CURSE, 37));
        TemporaryPowers.grant(player, "water");
        CursedWorldExposure.refresh(player);
        helper.assertValueEqual(player.getEffect(Kots3Effects.CURSE).getDuration(), 37, "Existing curse keeps its timer");
        player.removeEffect(Kots3Effects.CURSE);
        CursedWorldExposure.refresh(player);
        helper.assertFalse(player.hasEffect(Kots3Effects.CURSE), "Generator protection");
        player.getPersistentData().getCompound("Kots3TemporaryPowers").getCompound("water")
                .putLong("Until", player.server.overworld().getGameTime());
        CursedWorldExposure.refresh(player);
        helper.assertTrue(player.hasEffect(Kots3Effects.CURSE), "Exposure resumes after expiry");
        player.discard();
        helper.succeed();
    }
}
