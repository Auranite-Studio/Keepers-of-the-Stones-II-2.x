package com.auranite.keepersofthestonesthree.world;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.levelgen.RandomState;
import java.io.IOException;
import java.io.UncheckedIOException;
import com.auranite.keepersofthestonesthree.dungeon.DungeonEntities;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.EntityType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("kots")
@PrefixGameTestTemplate(false)
public class CursedWorldGameTests {
    @GameTest(template = "empty", batch = "cursed_world")
    public static void biomeGenerationAndSpawns(GameTestHelper helper) {
        var id = ResourceLocation.parse("kots:cursed_world");
        var world = helper.getLevel();
        // GameTest's flat preset does not start custom dimensions. Decode the actual datapack with server registries.
        LevelStem stem;
        try (var reader = world.getServer().getResourceManager().openAsReader(id.withPrefix("dimension/").withSuffix(".json"))) {
            stem = LevelStem.CODEC.parse(world.registryAccess().createSerializationContext(JsonOps.INSTANCE),
                    JsonParser.parseReader(reader)).getOrThrow();
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
        helper.assertValueEqual(stem.type().value().effectsLocation(), id, "Fog settings");
        helper.assertTrue(stem.type().value().hasFixedTime(), "Expected permanent night");
        var source = stem.generator().getBiomeSource();
        helper.assertValueEqual(source.possibleBiomes().size(), 2, "Cursed biome count");
        checkTerrain(helper, (NoiseBasedChunkGenerator) stem.generator());
        for (String name : new String[]{"cursed_forest", "cursed_plains"}) {
            boolean forest = name.equals("cursed_forest");
            var biome = world.registryAccess().holderOrThrow(ResourceKey.create(Registries.BIOME, ResourceLocation.fromNamespaceAndPath("kots", name)));
            helper.assertTrue(source.possibleBiomes().contains(biome), name + " missing from dimension");
            helper.assertFalse(biome.value().hasPrecipitation(), "Unexpected precipitation in " + name);
            var spawns = biome.value().getMobSettings().getMobs(MobCategory.AMBIENT).unwrap();
            helper.assertTrue(biome.value().getMobSettings().getMobs(MobCategory.MONSTER).unwrap().stream()
                    .anyMatch(entry -> entry.type == DungeonEntities.CURSED_HOUND.get()), name + " hounds");
            helper.assertValueEqual(biome.value().getMobSettings().getMobs(MobCategory.CREATURE).unwrap().stream()
                    .anyMatch(entry -> entry.type == DungeonEntities.CURSED_LAMPLIGHTER.get()), !forest, name + " lamplighters");
            for (var guard : java.util.List.<EntityType<?>>of(DungeonEntities.CURSED_KNIGHT.get(), DungeonEntities.CURSED_SQUIRE.get())) {
                helper.assertValueEqual(spawns.stream().anyMatch(entry -> entry.type == guard), forest, name + " guard spawns");
            }
            for (String feature : new String[]{"basic_cursed_trees", "big_cursed_trees", "freaking_parsnip_block", "tears_flower"}) {
                var key = ResourceKey.create(Registries.PLACED_FEATURE, ResourceLocation.fromNamespaceAndPath("kots", feature));
                boolean present = biome.value().getGenerationSettings().features().stream()
                        .flatMap(features -> features.stream()).anyMatch(holder -> holder.is(key));
                helper.assertValueEqual(present, forest || feature.equals("tears_flower"), name + " " + feature);
            }
        }
        helper.succeed();
    }

    private static void checkTerrain(GameTestHelper helper, NoiseBasedChunkGenerator generator) {
        var world = helper.getLevel();
        var noises = world.registryAccess().lookupOrThrow(Registries.NOISE);
        var forest = ResourceLocation.parse("kots:cursed_forest");
        var source = generator.getBiomeSource();
        int samples = 0;
        int forests = 0;
        int steep = 0;
        int land = 0;
        for (long seed : new long[]{0, 42, 123456789}) {
            var random = RandomState.create(generator.generatorSettings().value(), noises, seed);
            for (int x = -7680; x <= 7680; x += 1024) {
                for (int z = -7680; z <= 7680; z += 1024) {
                    samples++;
                    if (source.getNoiseBiome(x / 4, 16, z / 4, random.sampler()).is(forest)) {
                        forests++;
                    }
                    int a = generator.getBaseHeight(x, z, Heightmap.Types.WORLD_SURFACE_WG, world, random);
                    int b = generator.getBaseHeight(x + 32, z, Heightmap.Types.WORLD_SURFACE_WG, world, random);
                    if (Math.abs(a - b) >= 8) {
                        steep++;
                    }
                    if (a > generator.getSeaLevel()) {
                        land++;
                    }
                }
            }
        }
        com.mojang.logging.LogUtils.getLogger().info("Cursed terrain samples={}, forest={}, steep={}, land={}", samples, forests, steep, land);
        helper.assertTrue(forests >= samples * 0.4 && forests <= samples * 0.6, "Forest samples: " + forests);
        helper.assertTrue(land > samples / 2, "Land samples: " + land);
        helper.assertTrue(steep < samples * 0.1, "Height changes of 8+ blocks over 32 blocks: " + steep);
    }
}
