package com.auranite.keepersofthestonesthree.dungeon;

import com.auranite.keepersofthestonesthree.materials.PortalPoint;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.BuiltinStructures;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

@EventBusSubscriber(modid = "kots")
public final class WatchSites extends SavedData {
    private static final ResourceLocation CASTLE = ResourceLocation.parse("kots:cursed_castle");
    private static final Factory<WatchSites> FACTORY = new Factory<>(WatchSites::new, WatchSites::load);
    private final Set<Long> populated = new HashSet<>();

    private static WatchSites load(CompoundTag tag, HolderLookup.Provider registries) {
        var sites = new WatchSites();
        for (long key : tag.getLongArray("Sites")) sites.populated.add(key);
        return sites;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        tag.putLongArray("Sites", populated.stream().mapToLong(Long::longValue).toArray());
        return tag;
    }

    // Only inspect starts in already loaded chunks. Old worlds receive the same one-time encounters.
    @SubscribeEvent
    static void visit(PlayerTickEvent.Post event) {
        if (!(event.getEntity() instanceof ServerPlayer player) || player.level().dimension() != PortalPoint.CURSED
                || player.tickCount % 40 != 1 || player.isSpectator()) return;
        ServerLevel level = player.serverLevel();
        var sites = level.getDataStorage().computeIfAbsent(FACTORY, "kots_last_watch");
        var registry = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        ChunkPos center = player.chunkPosition();
        for (int x = center.x - 4; x <= center.x + 4; x++) {
            for (int z = center.z - 4; z <= center.z + 4; z++) {
                var chunk = level.getChunkSource().getChunkNow(x, z);
                if (chunk == null) continue;
                chunk.getAllStarts().forEach((structure, start) -> {
                    if (!start.isValid()) return;
                    var id = registry.getKey(structure);
                    boolean castle = CASTLE.equals(id);
                    if (!castle && !BuiltinStructures.RUINED_PORTAL_STANDARD.location().equals(id)) return;
                    var box = start.getBoundingBox();
                    long key = box.getCenter().asLong();
                    if (sites.populated.contains(key) || !level.hasChunksAt(box.minX() - 5, box.minZ() - 5, box.maxX() + 5, box.maxZ() + 5)) return;
                    if (castle ? patrol(level, box) : bell(level, box)) {
                        sites.populated.add(key);
                        sites.setDirty();
                    }
                });
            }
        }
    }

    private static boolean bell(ServerLevel level, BoundingBox box) {
        var center = box.getCenter();
        for (var pos : BlockPos.withinManhattan(center, box.getXSpan() / 2, box.getYSpan() / 2, box.getZSpan() / 2)) {
            var block = level.getBlockState(pos);
            if (!block.is(Blocks.OBSIDIAN) && !block.is(Blocks.CRYING_OBSIDIAN)) continue;
            for (var candidate : BlockPos.withinManhattan(pos.below(2), 2, 2, 2)) {
                if (spawn(level, DungeonEntities.WANDERING_BELL.get(), candidate)) return true;
            }
        }
        return false;
    }

    private static boolean patrol(ServerLevel level, BoundingBox box) {
        BlockPos edge = new BlockPos(box.getCenter().getX(), 0, box.minZ() - 3);
        for (int offset = -4; offset <= 4; offset++) {
            var pos = surface(level, edge.offset(offset, 0, 0));
            if (!spawn(level, DungeonEntities.CURSED_STANDARD_BEARER.get(), pos)) continue;
            spawn(level, DungeonEntities.CURSED_KNIGHT.get(), surface(level, pos.east(2)));
            spawn(level, DungeonEntities.CURSED_SQUIRE.get(), surface(level, pos.west(2)));
            spawn(level, DungeonEntities.CURSED_SQUIRE.get(), surface(level, pos.south(2)));
            return true;
        }
        return false;
    }

    private static BlockPos surface(ServerLevel level, BlockPos pos) {
        return level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, pos);
    }

    private static boolean spawn(ServerLevel level, EntityType<? extends Mob> type, BlockPos pos) {
        Mob mob = type.create(level);
        if (mob == null || !level.getFluidState(pos).isEmpty()) return false;
        mob.moveTo(pos, level.random.nextFloat() * 360, 0);
        if (!level.noCollision(mob)) return false;
        mob.setPersistenceRequired();
        return level.addFreshEntity(mob);
    }

    public static BlockPos nearestPortal(ServerLevel level, BlockPos origin) {
        if (level.dimension() != PortalPoint.CURSED) return null;
        var structure = level.registryAccess().registryOrThrow(Registries.STRUCTURE).getOrThrow(BuiltinStructures.RUINED_PORTAL_STANDARD);
        ChunkPos center = new ChunkPos(origin);
        BlockPos nearest = null;
        double best = 64 * 64;
        for (int x = center.x - 5; x <= center.x + 5; x++) {
            for (int z = center.z - 5; z <= center.z + 5; z++) {
                var chunk = level.getChunkSource().getChunkNow(x, z);
                if (chunk == null) continue;
                var start = chunk.getStartForStructure(structure);
                if (start == null || !start.isValid()) continue;
                var point = start.getBoundingBox().getCenter();
                if (origin.distSqr(point) <= best && level.hasChunkAt(point)) {
                    nearest = point;
                    best = origin.distSqr(point);
                }
            }
        }
        return nearest;
    }
}
