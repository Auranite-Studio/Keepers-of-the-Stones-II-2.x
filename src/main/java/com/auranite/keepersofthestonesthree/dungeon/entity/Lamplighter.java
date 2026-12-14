package com.auranite.keepersofthestonesthree.dungeon.entity;

import com.auranite.keepersofthestonesthree.dungeon.WatchSites;
import com.auranite.keepersofthestonesthree.materials.MaterialItem;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.Path;

public final class Lamplighter extends WatchMob {
    private UUID guest;
    private boolean paid;
    private BlockPos portal;
    private int flowerDelay;

    public Lamplighter(EntityType<? extends Lamplighter> type, Level level) {
        super(type, level);
        targetSelector.addGoal(1, new HurtByTargetGoal(this));
        goalSelector.addGoal(1, new FloatGoal(this));
        goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.8) {
            @Override public boolean canUse() {
                return action() == Pose.IDLE && guest == null && getTarget() == null && super.canUse();
            }
        });
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        var stack = player.getItemInHand(hand);
        if (!stack.is(MaterialItem.item("tears_flower"))) return super.mobInteract(player, hand);
        if (level().isClientSide) return InteractionResult.SUCCESS;
        if (guest != null || getTarget() != null || action() == Pose.DUCK) return InteractionResult.CONSUME;
        return guide(player, hand, WatchSites.nearestPortal((ServerLevel) level(), blockPosition()));
    }

    InteractionResult guide(Player player, InteractionHand hand, BlockPos destination) {
        if (destination != null) getNavigation().stop();
        Path path = destination == null ? null : getNavigation().createPath(destination, 8, 72);
        if (destination == null || !destination.closerToCenterThan(position(), 10) && (path == null || !path.canReach())) {
            start(Pose.REFUSE);
        } else {
            start(Pose.IDLE);
            portal = destination;
            guest = player.getUUID();
            paid = !player.hasInfiniteMaterials();
            player.getItemInHand(hand).consume(1, player);
            if (path != null) getNavigation().moveTo(path, 1);
        }
        return InteractionResult.CONSUME;
    }

    @Override
    protected void customServerAiStep() {
        super.customServerAiStep();
        elapsed++;
        if (flowerDelay > 0) flowerDelay--;
        if (action() != Pose.IDLE) {
            if (action() == Pose.STRIKE && elapsed == 8 && getTarget() != null && isWithinMeleeAttackRange(getTarget())
                    && hasLineOfSight(getTarget())) doHurtTarget(getTarget());
            int duration = switch (action()) {
                case INSPECT -> 40;
                case DUCK -> 80;
                default -> 20;
            };
            if (elapsed >= duration) start(Pose.IDLE);
            return;
        }
        if (getTarget() != null) {
            if (isWithinMeleeAttackRange(getTarget())) start(Pose.STRIKE);
            else approach(getTarget().position(), 1.1);
        } else if (guest != null) {
            Player player = level().getPlayerByUUID(guest);
            if (player == null || !player.isAlive() || distanceToSqr(player) > 1024 || !level().hasChunkAt(portal)) {
                guest = null;
                getNavigation().stop();
            } else if (distanceToSqr(player) > 36) {
                getNavigation().stop();
                getLookControl().setLookAt(player);
            } else if (portal.closerToCenterThan(position(), 10)) {
                start(Pose.DUCK);
                guest = null;
            } else if (getNavigation().isDone() && elapsed % 20 == 0) {
                var path = getNavigation().createPath(portal, 8, 72);
                if (path == null || !path.canReach()) {
                    if (paid) spawnAtLocation(MaterialItem.item("tears_flower"));
                    guest = null;
                    start(Pose.REFUSE);
                } else getNavigation().moveTo(path, 1);
            }
        } else if (flowerDelay == 0 && tickCount % 20 == 0) {
            var flower = MaterialItem.item("tears_flower");
            for (var pos : BlockPos.withinManhattan(blockPosition(), 2, 1, 2)) {
                if (level().hasChunkAt(pos) && level().getBlockState(pos).getBlock().asItem() == flower) {
                    getLookControl().setLookAt(pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5);
                    start(Pose.INSPECT);
                    flowerDelay = 240;
                    break;
                }
            }
        }
    }

    @Override
    public void addAdditionalSaveData(CompoundTag tag) {
        super.addAdditionalSaveData(tag);
        if (guest != null) {
            tag.putUUID("Guest", guest);
            tag.putBoolean("Paid", paid);
            tag.putLong("Ruins", portal.asLong());
        }
    }

    @Override
    public void readAdditionalSaveData(CompoundTag tag) {
        super.readAdditionalSaveData(tag);
        if (tag.hasUUID("Guest") && tag.contains("Ruins")) {
            guest = tag.getUUID("Guest");
            paid = tag.getBoolean("Paid");
            portal = BlockPos.of(tag.getLong("Ruins"));
        }
    }
}
