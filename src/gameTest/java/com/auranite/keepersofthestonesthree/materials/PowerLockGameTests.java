package com.auranite.keepersofthestonesthree.materials;

import com.auranite.abloom.init.AbloomModAttributes;
import com.auranite.keepersofthestonesthree.equipment.ElementalStoneCuriosHandler;
import com.auranite.keepersofthestonesthree.registry.Kots3Items;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.UUID;

@GameTestHolder("kots")
@PrefixGameTestTemplate(false)
public class PowerLockGameTests {
    @GameTest(template = "empty")
    public static void powerLockOnlyReducesStoneWeaponHits(GameTestHelper helper) {
        var weapons = helper.getLevel().registryAccess().registryOrThrow(Registries.ITEM)
                .getTagOrEmpty(ElementalStoneCuriosHandler.BOUND_WEAPONS);
        helper.assertTrue(weapons.iterator().hasNext(), "bound weapons tag must not be empty");
        for (var weapon : weapons) {
            compareDamage(helper, weapon.value(), false, 0.25F);
        }
        compareDamage(helper, Items.DIAMOND_SWORD, false, 1);
        compareDamage(helper, Items.AIR, false, 1);
        compareDamage(helper, Kots3Items.FIRE_SWORD.get(), true, 1);
        helper.succeed();
    }

    private static void compareDamage(GameTestHelper helper, Item weapon, boolean magic, float multiplier) {
        float normal = hit(helper, weapon, magic, false);
        float locked = hit(helper, weapon, magic, true);
        helper.assertTrue(normal > 0 && Math.abs(locked - normal * multiplier) < 0.001F,
                weapon + " magic=" + magic + " normal=" + normal + " locked=" + locked);
    }

    private static float hit(GameTestHelper helper, Item weapon, boolean magic, boolean locked) {
        var player = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "Kots-Lock"));
        var target = helper.spawn(EntityType.VILLAGER, new BlockPos(2, 1, 2));
        try {
            player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(weapon));
            player.getAttribute(AbloomModAttributes.CRIT_CHANCE).setBaseValue(-1);
            target.getAttribute(Attributes.MAX_HEALTH).setBaseValue(100);
            target.setHealth(100);
            if (locked) PowerLock.apply(player, 200);
            var sources = player.damageSources();
            target.hurt(magic ? sources.indirectMagic(player, player) : sources.playerAttack(player), 12);
            return 100 - target.getHealth();
        } finally {
            target.discard();
            player.discard();
        }
    }
}
