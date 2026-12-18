
package com.auranite.keepersofthestonesthree.registry;

import com.auranite.keepersofthestonesthree.equipment.item.ElementalStoneItem;
import com.auranite.keepersofthestonesthree.elements.fire.item.FireSwordItem;
import com.auranite.keepersofthestonesthree.elements.fire.item.FireArmorItem;
import com.auranite.keepersofthestonesthree.elements.wind.item.AirRapierItem;
import com.auranite.keepersofthestonesthree.elements.wind.item.AirArmorItem;
import com.auranite.keepersofthestonesthree.elements.earth.item.EarthHammerItem;
import com.auranite.keepersofthestonesthree.elements.earth.item.EarthArmorItem;
import com.auranite.keepersofthestonesthree.elements.water.item.WaterKatanaItem;
import com.auranite.keepersofthestonesthree.elements.water.item.WaterArmorItem;
import com.auranite.keepersofthestonesthree.elements.ether.item.EtherGlaiveItem;
import com.auranite.keepersofthestonesthree.elements.ether.item.EtherArmorItem;
import com.auranite.keepersofthestonesthree.elements.ice.item.IceSpearItem;
import com.auranite.keepersofthestonesthree.elements.ice.item.IceArmorItem;
import com.auranite.keepersofthestonesthree.elements.lightning.item.LightningFalchionItem;
import com.auranite.keepersofthestonesthree.elements.lightning.item.LightningArmorItem;

import com.auranite.keepersofthestonesthree.KeepersOfTheStonesIIIMod;
import com.auranite.keepersofthestonesthree.materials.AmplifierRingItem;
import com.auranite.keepersofthestonesthree.materials.MaterialItem;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import com.auranite.keepersofthestonesthree.dungeon.DungeonEntities;
import net.neoforged.neoforge.common.DeferredSpawnEggItem;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.crafting.Ingredient;
import java.util.List;
import java.util.Map;
import java.util.function.Supplier;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

public class Kots3Items {
    public static final DeferredRegister.Items REGISTRY = DeferredRegister.createItems(KeepersOfTheStonesIIIMod.MODID);

    public static final DeferredItem<Item> FIRE_STONE;
    public static final DeferredItem<Item> FIRE_SWORD;
    public static final DeferredItem<Item> FIRE_ARMOR_HELMET;
    public static final DeferredItem<Item> FIRE_ARMOR_CHESTPLATE;
    public static final DeferredItem<Item> FIRE_ARMOR_LEGGINGS;
    public static final DeferredItem<Item> FIRE_ARMOR_BOOTS;
    public static final DeferredItem<Item> AIR_STONE;
    public static final DeferredItem<Item> AIR_RAPIER;
    public static final DeferredItem<Item> AIR_ARMOR_HELMET;
    public static final DeferredItem<Item> AIR_ARMOR_CHESTPLATE;
    public static final DeferredItem<Item> AIR_ARMOR_LEGGINGS;
    public static final DeferredItem<Item> AIR_ARMOR_BOOTS;
    public static final DeferredItem<Item> EARTH_STONE;
    public static final DeferredItem<Item> EARTH_HAMMER;
    public static final DeferredItem<Item> EARTH_ARMOR_HELMET;
    public static final DeferredItem<Item> EARTH_ARMOR_CHESTPLATE;
    public static final DeferredItem<Item> EARTH_ARMOR_LEGGINGS;
    public static final DeferredItem<Item> EARTH_ARMOR_BOOTS;
    public static final DeferredItem<Item> WATER_STONE;
    public static final DeferredItem<Item> WATER_KATANA;
    public static final DeferredItem<Item> WATER_ARMOR_HELMET;
    public static final DeferredItem<Item> WATER_ARMOR_CHESTPLATE;
    public static final DeferredItem<Item> WATER_ARMOR_LEGGINGS;
    public static final DeferredItem<Item> WATER_ARMOR_BOOTS;
    public static final DeferredItem<Item> ETHER_STONE;
    public static final DeferredItem<Item> ETHER_GLAIVE;
    public static final DeferredItem<Item> ETHER_ARMOR_HELMET;
    public static final DeferredItem<Item> ETHER_ARMOR_CHESTPLATE;
    public static final DeferredItem<Item> ETHER_ARMOR_LEGGINGS;
    public static final DeferredItem<Item> ETHER_ARMOR_BOOTS;
    public static final DeferredItem<Item> ICE_STONE;
    public static final DeferredItem<Item> ICE_SPEAR;
    public static final DeferredItem<Item> ICE_ARMOR_HELMET;
    public static final DeferredItem<Item> ICE_ARMOR_CHESTPLATE;
    public static final DeferredItem<Item> ICE_ARMOR_LEGGINGS;
    public static final DeferredItem<Item> ICE_ARMOR_BOOTS;
    public static final DeferredItem<Item> LIGHTNING_STONE;
    public static final DeferredItem<Item> LIGHTNING_FALCHION;
    public static final DeferredItem<Item> LIGHTNING_ARMOR_HELMET;
    public static final DeferredItem<Item> LIGHTNING_ARMOR_CHESTPLATE;
    public static final DeferredItem<Item> LIGHTNING_ARMOR_LEGGINGS;
    public static final DeferredItem<Item> LIGHTNING_ARMOR_BOOTS;

    private static final Item.Properties STONE_PROPS = new Item.Properties()
            .stacksTo(1)
            .rarity(Rarity.RARE);

    static {
        FIRE_STONE     = REGISTRY.register("fire_stone", () -> new ElementalStoneItem(STONE_PROPS, "fire", "flame_tongue"));
        FIRE_SWORD = REGISTRY.register("fire_sword", FireSwordItem::new);
        FIRE_ARMOR_HELMET = REGISTRY.register("fire_armor_helmet", FireArmorItem.Helmet::new);
        FIRE_ARMOR_CHESTPLATE = REGISTRY.register("fire_armor_chestplate", FireArmorItem.Chestplate::new);
        FIRE_ARMOR_LEGGINGS = REGISTRY.register("fire_armor_leggings", FireArmorItem.Leggings::new);
        FIRE_ARMOR_BOOTS = REGISTRY.register("fire_armor_boots", FireArmorItem.Boots::new);
        AIR_STONE = REGISTRY.register("air_stone", () -> new ElementalStoneItem(
                new Item.Properties().stacksTo(1).rarity(Rarity.RARE), "wind", "wind_gust"));
        AIR_RAPIER = REGISTRY.register("air_rapier", AirRapierItem::new);
        AIR_ARMOR_HELMET = REGISTRY.register("air_armor_helmet", AirArmorItem.Helmet::new);
        AIR_ARMOR_CHESTPLATE = REGISTRY.register("air_armor_chestplate", AirArmorItem.Chestplate::new);
        AIR_ARMOR_LEGGINGS = REGISTRY.register("air_armor_leggings", AirArmorItem.Leggings::new);
        AIR_ARMOR_BOOTS = REGISTRY.register("air_armor_boots", AirArmorItem.Boots::new);
        EARTH_STONE = REGISTRY.register("earth_stone", () -> new ElementalStoneItem(
                new Item.Properties().stacksTo(1).rarity(Rarity.RARE), "earth", "earthquake"));
        EARTH_HAMMER = REGISTRY.register("earth_hammer", EarthHammerItem::new);
        EARTH_ARMOR_HELMET = REGISTRY.register("earth_armor_helmet", EarthArmorItem.Helmet::new);
        EARTH_ARMOR_CHESTPLATE = REGISTRY.register("earth_armor_chestplate", EarthArmorItem.Chestplate::new);
        EARTH_ARMOR_LEGGINGS = REGISTRY.register("earth_armor_leggings", EarthArmorItem.Leggings::new);
        EARTH_ARMOR_BOOTS = REGISTRY.register("earth_armor_boots", EarthArmorItem.Boots::new);
        WATER_STONE = REGISTRY.register("water_stone", () -> new ElementalStoneItem(
                new Item.Properties().stacksTo(1).rarity(Rarity.RARE), "water", "healing"));
        WATER_KATANA = REGISTRY.register("water_katana", WaterKatanaItem::new);
        WATER_ARMOR_HELMET = REGISTRY.register("water_armor_helmet", WaterArmorItem.Helmet::new);
        WATER_ARMOR_CHESTPLATE = REGISTRY.register("water_armor_chestplate", WaterArmorItem.Chestplate::new);
        WATER_ARMOR_LEGGINGS = REGISTRY.register("water_armor_leggings", WaterArmorItem.Leggings::new);
        WATER_ARMOR_BOOTS = REGISTRY.register("water_armor_boots", WaterArmorItem.Boots::new);
        ETHER_STONE = REGISTRY.register("ether_stone", () -> new ElementalStoneItem(
                new Item.Properties().stacksTo(1).rarity(Rarity.RARE), "ether", "ether_strike"));
        ETHER_GLAIVE = REGISTRY.register("ether_glaive", EtherGlaiveItem::new);
        ETHER_ARMOR_HELMET = REGISTRY.register("ether_armor_helmet", EtherArmorItem.Helmet::new);
        ETHER_ARMOR_CHESTPLATE = REGISTRY.register("ether_armor_chestplate", EtherArmorItem.Chestplate::new);
        ETHER_ARMOR_LEGGINGS = REGISTRY.register("ether_armor_leggings", EtherArmorItem.Leggings::new);
        ETHER_ARMOR_BOOTS = REGISTRY.register("ether_armor_boots", EtherArmorItem.Boots::new);
        ICE_STONE = REGISTRY.register("ice_stone", () -> new ElementalStoneItem(
                new Item.Properties().stacksTo(1).rarity(Rarity.RARE), "ice", "frost_beam"));
        ICE_SPEAR = REGISTRY.register("ice_spear", IceSpearItem::new);
        ICE_ARMOR_HELMET = REGISTRY.register("ice_armor_helmet", IceArmorItem.Helmet::new);
        ICE_ARMOR_CHESTPLATE = REGISTRY.register("ice_armor_chestplate", IceArmorItem.Chestplate::new);
        ICE_ARMOR_LEGGINGS = REGISTRY.register("ice_armor_leggings", IceArmorItem.Leggings::new);
        ICE_ARMOR_BOOTS = REGISTRY.register("ice_armor_boots", IceArmorItem.Boots::new);
        LIGHTNING_STONE = REGISTRY.register("lightning_stone", () -> new ElementalStoneItem(
                new Item.Properties().stacksTo(1).rarity(Rarity.RARE), "lightning", "discharge"));
        LIGHTNING_FALCHION = REGISTRY.register("lightning_falchion", LightningFalchionItem::new);
        LIGHTNING_ARMOR_HELMET = REGISTRY.register("lightning_armor_helmet", LightningArmorItem.Helmet::new);
        LIGHTNING_ARMOR_CHESTPLATE = REGISTRY.register("lightning_armor_chestplate", LightningArmorItem.Chestplate::new);
        LIGHTNING_ARMOR_LEGGINGS = REGISTRY.register("lightning_armor_leggings", LightningArmorItem.Leggings::new);
        LIGHTNING_ARMOR_BOOTS = REGISTRY.register("lightning_armor_boots", LightningArmorItem.Boots::new);
    }

    public static final DeferredRegister<ArmorMaterial> ARMOR = DeferredRegister.create(Registries.ARMOR_MATERIAL, "kots");
    public static final List<String> ELEMENTS = List.of(
            "fire", "air", "earth", "water", "ether", "ice", "lightning", "energy", "light", "darkness",
            "plants", "animals", "mushrooms", "poison", "plague", "blood", "spirit", "mind", "shadow", "form",
            "sand", "metal", "magnet", "mercury", "crystal", "amber", "golden_dust", "lava", "heat", "blue_flame",
            "ocean", "rain", "mist", "smoke", "tornado", "vacuum", "sound", "music", "colors", "shockwave",
            "sun", "moon", "gravity", "space", "time", "teleportation", "speed", "technology", "creation", "destruction");

    static {
        for (String element : ELEMENTS.subList(5, ELEMENTS.size())) {
            if (element.equals("ice") || element.equals("lightning")) continue;
            REGISTRY.register(element + "_stone", () -> new Item(new Item.Properties().stacksTo(1).rarity(Rarity.RARE)) {
                @Override
                public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
                    return com.auranite.keepersofthestonesthree.equipment.ElementalStoneCuriosHandler
                            .useHeldStone(level, player, hand);
                }

                @Override
                public void appendHoverText(ItemStack stack, TooltipContext context, List<net.minecraft.network.chat.Component> lines,
                                            net.minecraft.world.item.TooltipFlag flag) {
                    lines.add(net.minecraft.network.chat.Component.translatable("kots.box.placeholder")
                            .withStyle(net.minecraft.ChatFormatting.GRAY));
                }
            });
        }
        material("luck_coin", () -> new Item(new Item.Properties().stacksTo(1).rarity(Rarity.EPIC)) {
            @Override
            public void inventoryTick(ItemStack stack, net.minecraft.world.level.Level level,
                                      net.minecraft.world.entity.Entity owner, int slot, boolean selected) {
                if (!level.isClientSide && owner instanceof net.minecraft.world.entity.LivingEntity living) {
                    living.addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.LUCK, 3, 4));
                }
            }
        });
        material("cursed_keeper_spawn_egg", () -> new DeferredSpawnEggItem(DungeonEntities.CURSED_KEEPER, -9216650, -7256744, new Item.Properties()));
        material("cursed_knight_spawn_egg", () -> new DeferredSpawnEggItem(DungeonEntities.CURSED_KNIGHT, -11447452, -9817013, new Item.Properties()));
        material("cursed_squire_spawn_egg", () -> new DeferredSpawnEggItem(DungeonEntities.CURSED_SQUIRE, -11447452, -9817013, new Item.Properties()));
        material("cursed_hound_spawn_egg", () -> new DeferredSpawnEggItem(DungeonEntities.CURSED_HOUND, 0x252434, 0x8588A2, new Item.Properties()));
        material("cursed_standard_bearer_spawn_egg", () -> new DeferredSpawnEggItem(DungeonEntities.CURSED_STANDARD_BEARER, 0x56566B, 0x902F49, new Item.Properties()));
        material("wandering_bell_spawn_egg", () -> new DeferredSpawnEggItem(DungeonEntities.WANDERING_BELL, 0x414052, 0xFFAECB, new Item.Properties()));
        material("cursed_lamplighter_spawn_egg", () -> new DeferredSpawnEggItem(DungeonEntities.CURSED_LAMPLIGHTER, 0x902F49, 0xFFD4E5, new Item.Properties()));
        material("energium_golem_spawn_egg", () -> new DeferredSpawnEggItem(DungeonEntities.ENERGIUM_GOLEM, -2242726, -8337805, new Item.Properties()));
        for (var block : Kots3Blocks.REGISTRY.getEntries()) {
            if (block != Kots3Blocks.CURSED_PORTAL) {
                material(block.getId().getPath(), () -> new BlockItem(block.get(), new Item.Properties()));
            }
        }
        for (String id : List.of("raw_depleted_energium", "depleted_energium_ingot", "raw_energium", "energium_ingot",
                "raw_amplifier", "amplifier_drop", "raw_copyrium", "copyrium_ingot", "energium_core", "energium_dust",
                "energium_upgrade_smithing_template", "energium_key", "cursed_key")) {
            material(id, () -> new Item(new Item.Properties()));
        }
        for (String song : Kots3Sounds.SONGS) {
            var songKey = ResourceKey.create(Registries.JUKEBOX_SONG,
                    ResourceLocation.fromNamespaceAndPath(KeepersOfTheStonesIIIMod.MODID, song));
            material("music_disc_" + song, () -> new Item(new Item.Properties()
                    .stacksTo(1).rarity(Rarity.RARE).jukeboxPlayable(songKey)));
        }
        material("empty_characteristics_card", () -> new MaterialItem(new Item.Properties()));
        material("characteristics_card", () -> new MaterialItem(new Item.Properties().stacksTo(1)));
        material("amplifier_ring", () -> new AmplifierRingItem(new Item.Properties().durability(3)));
        material("cursed_world", () -> new MaterialItem(new Item.Properties().durability(64)));
        material("freaking_parsnip", () -> new Item(new Item.Properties().food(new FoodProperties.Builder().nutrition(3).saturationModifier(0.6F).build())));
        material("freaking_parsnip_soup", () -> new Item(new Item.Properties().stacksTo(1).food(new FoodProperties.Builder()
                .nutrition(10).saturationModifier(0.6F).usingConvertsTo(Items.BOWL).build())));
        var armor = ARMOR.register("energium", () -> new ArmorMaterial(Map.of(ArmorItem.Type.HELMET, 3,
                ArmorItem.Type.CHESTPLATE, 8, ArmorItem.Type.LEGGINGS, 6, ArmorItem.Type.BOOTS, 3, ArmorItem.Type.BODY, 8),
                10, SoundEvents.ARMOR_EQUIP_DIAMOND, () -> Ingredient.of(MaterialItem.item("energium_ingot")),
                List.of(new ArmorMaterial.Layer(ResourceLocation.parse("kots:energium"))), 2, 0));
        for (var type : List.of(ArmorItem.Type.HELMET, ArmorItem.Type.CHESTPLATE, ArmorItem.Type.LEGGINGS, ArmorItem.Type.BOOTS)) {
            material("energium_armor_" + type.getName(), () -> new ArmorItem(armor, type, new Item.Properties().durability(type.getDurability(33))));
        }
        var tier = Tiers.DIAMOND;
        material("energium_pickaxe", () -> new PickaxeItem(tier, new Item.Properties().attributes(PickaxeItem.createAttributes(tier, 1, -2.8F))));
        material("energium_axe", () -> new AxeItem(tier, new Item.Properties().attributes(AxeItem.createAttributes(tier, 5, -3))));
        material("energium_hoe", () -> new HoeItem(tier, new Item.Properties().attributes(HoeItem.createAttributes(tier, -3, 0))));
        material("energium_shovel", () -> new ShovelItem(tier, new Item.Properties().attributes(ShovelItem.createAttributes(tier, 1.5F, -3))));
        material("energium_sword", () -> new SwordItem(tier, new Item.Properties().attributes(SwordItem.createAttributes(tier, 3, -2.4F))));
        material("energium_shield", () -> new ShieldItem(new Item.Properties().durability(672)));
    }

    private static void material(String id, Supplier<Item> factory) {
        REGISTRY.register(id, factory);
    }
}
