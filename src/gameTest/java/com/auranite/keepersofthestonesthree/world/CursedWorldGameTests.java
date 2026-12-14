package com.auranite.keepersofthestonesthree.world;

import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import net.minecraft.world.level.dimension.LevelStem;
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
        for (String name : new String[]{"cursed_forest", "cursed_plains"}) {
            boolean forest = name.equals("cursed_forest");
            var biome = world.registryAccess().holderOrThrow(ResourceKey.create(Registries.BIOME, ResourceLocation.fromNamespaceAndPath("kots", name)));
            helper.assertTrue(source.possibleBiomes().contains(biome), name + " missing from dimension");
            helper.assertFalse(biome.value().hasPrecipitation(), "Unexpected precipitation in " + name);
            var spawns = biome.value().getMobSettings().getMobs(MobCategory.AMBIENT).unwrap();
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
}
