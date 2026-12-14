package com.auranite.keepersofthestonesthree.materials;

import com.auranite.keepersofthestonesthree.equipment.ElementalStoneCuriosHandler;
import com.auranite.keepersofthestonesthree.registry.Kots3Effects;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

@EventBusSubscriber(modid = "kots")
public final class CursedWorldExposure {
    @SubscribeEvent
    static void tick(PlayerTickEvent.Post event) {
        if (event.getEntity() instanceof ServerPlayer player && player.level().dimension() == PortalPoint.CURSED) {
            refresh(player);
        }
    }

    static void refresh(ServerPlayer player) {
        if (!player.isAlive() || player.isCreative() || player.isSpectator()) return;
        if (player.getItemBySlot(EquipmentSlot.HEAD).is(MaterialItem.item("energium_armor_helmet"))
                && player.getItemBySlot(EquipmentSlot.CHEST).is(MaterialItem.item("energium_armor_chestplate"))
                && player.getItemBySlot(EquipmentSlot.LEGS).is(MaterialItem.item("energium_armor_leggings"))
                && player.getItemBySlot(EquipmentSlot.FEET).is(MaterialItem.item("energium_armor_boots"))) return;
        if (ElementalStoneCuriosHandler.hasAnyActiveStone(player)) return;
        var effect = player.getEffect(Kots3Effects.CURSE);
        if (effect == null || (!effect.isInfiniteDuration() && effect.getDuration() < 200)) {
            player.addEffect(new MobEffectInstance(Kots3Effects.CURSE, 200));
        }
    }
}
