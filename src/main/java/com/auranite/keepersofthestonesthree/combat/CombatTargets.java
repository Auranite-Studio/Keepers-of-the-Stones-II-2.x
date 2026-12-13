package com.auranite.keepersofthestonesthree.combat;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.TamableAnimal;

/** Shared eligibility rules for offensive abilities and combat rewards. Healing has separate rules. */
public final class CombatTargets {
    private CombatTargets() {}

    public static boolean canHit(ServerPlayer player, LivingEntity target) {
        return target != player && !target.isSpectator()
                && !player.isAlliedTo(target) && !target.isAlliedTo(player)
                && !player.isPassengerOfSameVehicle(target)
                && (!(target instanceof ServerPlayer other) || player.canHarmPlayer(other))
                && (!(target instanceof TamableAnimal pet) || !player.getUUID().equals(pet.getOwnerUUID()));
    }
}
