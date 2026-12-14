package com.auranite.keepersofthestonesthree.registry;

import com.auranite.keepersofthestonesthree.KeepersOfTheStonesIIIMod;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class Kots3Tabs {
    private static final String MODID = KeepersOfTheStonesIIIMod.MODID;
    public static final DeferredRegister<CreativeModeTab> REGISTRY = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, MODID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> STONES = REGISTRY.register("stones",
            () -> tab("stones", "fire_stone").displayItems((parameters, output) ->
                    Kots3Items.ELEMENTS.forEach(element -> output.accept(item(element + "_stone")))).build());

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> ITEMS = REGISTRY.register("items",
            () -> tab("items", "amplifier_ring").withTabsBefore(STONES.getId()).displayItems((parameters, output) -> {
                add(output, "luck_coin", "amplifier_ore", "deepslate_amplifier_ore", "raw_amplifier_block",
                        "amplifier_block", "raw_amplifier", "amplifier_drop", "amplifier_ring", "keepers_box");
                add(output, "depleted_energium_ore", "deepslate_depleted_energium_ore", "energium_ore",
                        "deepslate_energium_ore", "raw_depleted_energium_block", "raw_energium_block",
                        "depleted_energium_block", "energium_block", "energium_controller", "raw_energium",
                        "raw_depleted_energium", "depleted_energium_ingot", "energium_ingot", "energium_dust",
                        "energium_upgrade_smithing_template", "energium_pickaxe", "energium_axe", "energium_sword",
                        "energium_shovel", "energium_hoe", "energium_armor_helmet", "energium_armor_chestplate",
                        "energium_armor_leggings", "energium_armor_boots", "energium_shield", "energium_core",
                        "energium_vault", "energium_key", "music_disc_call_of_the_past");
                add(output, "copyrium_ore", "deepslate_copyrium_ore", "raw_copyrium_block", "copyrium_block",
                        "raw_copyrium", "copyrium_ingot", "music_disc_hope", "empty_characteristics_card", "characteristics_card");
                add(output, "cursed_world", "cursed_stone", "cursed_stone_bricks", "cursed_stone_cracked_bricks",
                        "polished_cursed_stone", "chiseled_cursed_stone", "cursed_stone_pillar");
                for (String suffix : new String[]{"_stairs", "_slab", "_wall"}) {
                    add(output, "cursed_stone" + suffix, "cursed_stone_bricks" + suffix,
                            "cursed_stone_cracked_bricks" + suffix, "polished_cursed_stone" + suffix);
                }
                add(output, "cursed_ladder", "cursed_lamp", "cursed_lantern", "cursed_vault", "cursed_key",
                        "music_disc_ancient_mood", "tears_flower", "freaking_parsnip_block", "freaking_parsnip", "freaking_parsnip_soup");
            }).build());

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MOBS = REGISTRY.register("mobs",
            () -> tab("mobs", "energium_golem_spawn_egg").withTabsBefore(ITEMS.getId()).displayItems((parameters, output) ->
                    add(output, "energium_golem_spawn_egg", "cursed_knight_spawn_egg", "cursed_squire_spawn_egg",
                            "cursed_keeper_spawn_egg", "cursed_hound_spawn_egg", "cursed_standard_bearer_spawn_egg",
                            "wandering_bell_spawn_egg", "cursed_lamplighter_spawn_egg")).build());

    private static CreativeModeTab.Builder tab(String name, String icon) {
        return CreativeModeTab.builder().title(Component.translatable("item_group." + MODID + "." + name))
                .icon(() -> item(icon).getDefaultInstance());
    }

    private static void add(CreativeModeTab.Output output, String... ids) {
        for (String id : ids) output.accept(item(id));
    }

    private static Item item(String id) {
        return BuiltInRegistries.ITEM.getOptional(ResourceLocation.fromNamespaceAndPath(MODID, id))
                .orElseThrow(() -> new IllegalStateException("Missing creative tab item: " + id));
    }
}
