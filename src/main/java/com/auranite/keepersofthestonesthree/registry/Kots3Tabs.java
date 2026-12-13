package com.auranite.keepersofthestonesthree.registry;

import com.auranite.keepersofthestonesthree.KeepersOfTheStonesIIIMod;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.DeferredHolder;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.network.chat.Component;
import net.minecraft.core.registries.Registries;

import java.util.Comparator;

public class Kots3Tabs {
    public static final DeferredRegister<CreativeModeTab> REGISTRY = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, KeepersOfTheStonesIIIMod.MODID);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> MATERIALS = REGISTRY.register("materials",
            () -> CreativeModeTab.builder().title(Component.translatable("item_group.kots.materials"))
                    .icon(() -> new ItemStack(Kots3Blocks.GENERATOR.get()))
                    .displayItems((parameters, output) -> Kots3Items.MATERIALS.stream()
                            .sorted(Comparator.comparing(item -> category(item.getId().getPath())))
                            .forEachOrdered(item -> output.accept(item.get())))
                    .build());

    private enum Category {
        ORES, RAW_BLOCKS, STORAGE_BLOCKS, RAW_MATERIALS, INGREDIENTS,
        BUILDING, DECORATION, DEVICES, PORTALS, VAULTS, ACCESSORIES,
        TOOLS, WEAPONS, ARMOR, PLANTS, FOOD, MUSIC_DISCS, OTHER
    }

    private static Category category(String id) {
        if (id.endsWith("_ore")) return Category.ORES;
        if (id.startsWith("raw_")) return id.endsWith("_block") ? Category.RAW_BLOCKS : Category.RAW_MATERIALS;
        if (id.startsWith("cursed_stone") || id.startsWith("polished_cursed_stone")) return Category.BUILDING;
        if (id.startsWith("energium_armor_")) return Category.ARMOR;
        if (id.startsWith("music_disc_")) return Category.MUSIC_DISCS;

        return switch (id) {
            case "depleted_energium_block", "energium_block", "amplifier_block", "copyrium_block" -> Category.STORAGE_BLOCKS;
            case "depleted_energium_ingot", "energium_ingot", "amplifier_drop", "copyrium_ingot",
                    "energium_core", "energium_dust", "energium_upgrade_smithing_template" -> Category.INGREDIENTS;
            case "chiseled_cursed_stone" -> Category.BUILDING;
            case "cursed_ladder", "cursed_lamp", "cursed_lantern" -> Category.DECORATION;
            case "elemental_power_generator", "energium_controller" -> Category.DEVICES;
            case "blue_portal", "orange_portal", "cursed_world" -> Category.PORTALS;
            case "energium_vault", "cursed_vault", "keepers_box", "energium_key", "cursed_key" -> Category.VAULTS;
            case "empty_characteristics_card", "characteristics_card", "amplifier_ring" -> Category.ACCESSORIES;
            case "energium_pickaxe", "energium_axe", "energium_hoe", "energium_shovel" -> Category.TOOLS;
            case "energium_sword", "energium_shield" -> Category.WEAPONS;
            case "tears_flower", "freaking_parsnip_block" -> Category.PLANTS;
            case "freaking_parsnip", "freaking_parsnip_soup" -> Category.FOOD;
            default -> Category.OTHER;
        };
    }

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> KOTS_TAB = REGISTRY.register("stones",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("item_group.kots.stones"))
                    .icon(() -> new ItemStack(Kots3Items.FIRE_STONE.get()))
                    .displayItems((parameters, tabData) -> {
                        tabData.accept(Kots3Items.FIRE_STONE.get());
                        tabData.accept(Kots3Items.AIR_STONE.get());
                        tabData.accept(Kots3Items.EARTH_STONE.get());
                        tabData.accept(Kots3Items.WATER_STONE.get());
                        tabData.accept(Kots3Items.ETHER_STONE.get());
                    })
                    .build());
}
