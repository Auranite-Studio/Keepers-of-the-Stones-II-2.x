package com.auranite.keepersofthestonesthree.materials;

import com.auranite.keepersofthestonesthree.equipment.ElementalStoneCuriosHandler;
import com.auranite.keepersofthestonesthree.registry.Kots3Effects;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.Potions;
import net.neoforged.neoforge.event.brewing.RegisterBrewingRecipesEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

public final class PowerLock {
    private static final TagKey<Item> MATERIALS = TagKey.create(Registries.ITEM, ResourceLocation.parse("kots:power_lock_items_not_tools"));
    private static final TagKey<Item> TOOLS = TagKey.create(Registries.ITEM, ResourceLocation.parse("kots:energium_tools"));
    private static final TagKey<Item> ARMOR = TagKey.create(Registries.ITEM, ResourceLocation.parse("kots:energium_armor"));

    public static float weaponDamage(DamageSource source, float damage) {
        if (source.is(DamageTypes.PLAYER_ATTACK) && source.getEntity() instanceof ServerPlayer player
                && source.getDirectEntity() == player
                && ElementalStoneCuriosHandler.isBoundWeapon(player.getMainHandItem())) {
            return stoneDamage(player, damage);
        }
        return damage;
    }

    public static float stoneDamage(LivingEntity attacker, float damage) {
        return attacker.hasEffect(Kots3Effects.LOCK) ? damage * 0.25F : damage;
    }

    public static void brew(RegisterBrewingRecipesEvent event) {
        event.getBuilder().addMix(Potions.AWKWARD, MaterialItem.item("energium_dust"), Kots3Effects.LOCK_POTION);
    }

    public static void apply(LivingEntity entity, int ticks) {
        if (!entity.level().isClientSide && !entity.hasEffect(Kots3Effects.LOCK)) {
            entity.addEffect(new MobEffectInstance(Kots3Effects.LOCK, ticks));
        }
    }

    private static boolean locks(ItemStack stack) {
        return stack.is(MATERIALS) || stack.is(TOOLS);
    }

    public static void tick(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.tickCount % 10 != 0 || !player.isAlive()) return;
        int pieces = 0;
        for (var stack : player.getArmorSlots()) if (stack.is(ARMOR)) pieces++;
        if (pieces == 4) {
            for (var other : player.level().getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(2))) {
                if (other != player) apply(other, 100);
            }
        } else if (player.level().dimension() == PortalPoint.CURSED && !player.isCreative() && !player.isSpectator()
                && MaterialItem.equipped(player).isEmpty() && !player.hasEffect(Kots3Effects.CURSE)) {
            player.addEffect(new MobEffectInstance(Kots3Effects.CURSE, 200));
        }
        if (player.hasEffect(Kots3Effects.ISOLATION) || player.hasEffect(Kots3Effects.LOCK)) return;
        if (pieces > 0 || locks(player.getOffhandItem()) || player.getInventory().items.stream().anyMatch(PowerLock::locks)) {
            apply(player, 200);
        }
    }
}
