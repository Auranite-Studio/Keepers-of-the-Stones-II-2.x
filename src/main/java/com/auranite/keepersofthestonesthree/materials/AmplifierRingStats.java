package com.auranite.keepersofthestonesthree.materials;

import com.auranite.abloom.init.AbloomModAttributes;
import com.auranite.abloom.util.ElementType;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/** Fixed random characteristics that the amplifier ring rolls once on its first equip. */
public final class AmplifierRingStats {
    public static final int STAT_COUNT = 3;
    /** Upgrades shared by the three rolled stats; every proc moves one stat one step up. */
    public static final int PROC_BUDGET = 5;
    private static final ElementType[] ELEMENTS = Arrays.stream(ElementType.values())
            .filter(element -> element != ElementType.PRISMATIC)
            .toArray(ElementType[]::new);
    /** Icon style mirrored from Abloom's ElementalTooltipHandler: white glyph from the abloom:elements font. */
    private static final Style ICON_STYLE = Style.EMPTY
            .withFont(ResourceLocation.fromNamespaceAndPath("abloom", "elements"))
            .withColor(0xFFFFFF);
    private static final String KEY = "AmplifierRingStats";
    private static final String TYPE = "Type";
    private static final String ELEMENT = "Element";
    private static final String PROCS = "Procs";
    private static final String VALUE = "Value";

    private AmplifierRingStats() {}

    public enum Stat {
        CRIT_CHANCE("crit_chance", new int[]{4, 7, 9, 14, 19, 24}, false),
        DAMAGE_BONUS("damage_bonus", new int[]{3, 5, 10, 15, 20, 30}, true),
        CRIT_DAMAGE("crit_damage", new int[]{9, 14, 19, 28, 36, 48}, false),
        DAMAGE_RESISTANCE("damage_resistance", new int[]{3, 5, 7, 10, 12, 15}, true),
        RESONANCE_FREQUENCY("resonance_frequency", new int[]{9, 18, 27, 36, 45, 54}, false),
        ACCUMULATION_BUILDUP("accumulation_buildup", new int[]{5, 10, 15, 20, 25, 30}, false);

        private final String id;
        private final int[] values;
        private final boolean elemental;

        Stat(String id, int[] values, boolean elemental) {
            this.id = id;
            this.values = values;
            this.elemental = elemental;
        }

        public boolean isElemental() {
            return elemental;
        }

        public int maxStep() {
            return values.length - 1;
        }

        /** Base value at step 0; each proc raises the step by one. */
        public int valueAt(int step) {
            return values[Math.max(0, Math.min(step, maxStep()))];
        }

        private int stepOf(int value) {
            for (int step = 0; step < values.length; step++) {
                if (values[step] == value) return step;
            }
            return 0;
        }

        private static Stat byId(String id) {
            for (Stat stat : values()) if (stat.id.equals(id)) return stat;
            return null;
        }
    }

    public record Roll(Stat stat, ElementType element, int procs) {
        public int value() {
            return stat.valueAt(procs);
        }

        public Holder<Attribute> attribute() {
            return switch (stat) {
                case CRIT_CHANCE -> AbloomModAttributes.CRIT_CHANCE;
                case CRIT_DAMAGE -> AbloomModAttributes.CRIT_DMG;
                case RESONANCE_FREQUENCY -> AbloomModAttributes.RESONANCE_FREQUENCY_BONUS;
                case ACCUMULATION_BUILDUP -> AbloomModAttributes.RESONANCE_ACCUMULATION_BUILDUP;
                case DAMAGE_BONUS -> damageBonus(element);
                case DAMAGE_RESISTANCE -> resistance(element);
            };
        }

        public double amount() {
            return stat == Stat.RESONANCE_FREQUENCY ? value() : value() / 100.0;
        }

        public ResourceLocation modifierId() {
            String path = "amplifier_ring_" + stat.id;
            if (element != null) path += "_" + element.name().toLowerCase(Locale.ROOT);
            return ResourceLocation.fromNamespaceAndPath("kots", path);
        }

        public MutableComponent describe() {
            return switch (stat) {
                case CRIT_CHANCE -> plain("tooltip.kots.amplifier_ring.crit_chance");
                case CRIT_DAMAGE -> plain("tooltip.kots.amplifier_ring.crit_damage");
                case RESONANCE_FREQUENCY -> plain("tooltip.kots.amplifier_ring.resonance_frequency");
                case ACCUMULATION_BUILDUP -> plain("tooltip.kots.amplifier_ring.accumulation_buildup");
                case DAMAGE_BONUS -> elementLine("tooltip.kots.amplifier_ring.damage_bonus", true);
                case DAMAGE_RESISTANCE -> elementLine("tooltip.kots.amplifier_ring.damage_resistance", false);
            };
        }

        private MutableComponent plain(String key) {
            return Component.translatable(key, styledValue()).append(procSuffix()).withStyle(ChatFormatting.GRAY);
        }

        /** Element icon plus the declined element name, painted in Abloom's element color. */
        private MutableComponent elementLine(String key, boolean genitive) {
            MutableComponent elementName = Component.translatable(
                    "tooltip.kots.amplifier_ring.element." + element.name().toLowerCase(Locale.ROOT)
                            + (genitive ? ".genitive" : ".dative"));
            return Component.empty()
                    .append(Component.literal(elementGlyph(element)).setStyle(ICON_STYLE))
                    .append(" ")
                    .append(Component.translatable(key, elementName, styledValue()))
                    .append(procSuffix())
                    .withStyle(Style.EMPTY.withColor(elementColor(element)));
        }

        /** The rolled amount with its plus sign, highlighted in white. */
        private MutableComponent styledValue() {
            String text = stat == Stat.RESONANCE_FREQUENCY
                    ? "+" + value() : "+" + value() + "%";
            return Component.literal(text).withStyle(ChatFormatting.WHITE);
        }

        private MutableComponent procSuffix() {
            return Component.literal(" (+" + procs + ")").withStyle(ChatFormatting.DARK_GRAY);
        }

        private static Holder<Attribute> damageBonus(ElementType element) {
            return switch (element) {
                case FIRE -> AbloomModAttributes.FIRE_DMG_BONUS;
                case PHYSICAL -> AbloomModAttributes.PHYSICAL_DMG_BONUS;
                case WIND -> AbloomModAttributes.WIND_DMG_BONUS;
                case EARTH -> AbloomModAttributes.EARTH_DMG_BONUS;
                case WATER -> AbloomModAttributes.WATER_DMG_BONUS;
                case ICE -> AbloomModAttributes.ICE_DMG_BONUS;
                case ELECTRIC -> AbloomModAttributes.ELECTRIC_DMG_BONUS;
                case ENERGY -> AbloomModAttributes.ENERGY_DMG_BONUS;
                case NATURAL -> AbloomModAttributes.NATURAL_DMG_BONUS;
                case QUANTUM -> AbloomModAttributes.QUANTUM_DMG_BONUS;
                case ETHER -> AbloomModAttributes.ETHER_DMG_BONUS;
                case LIGHT -> AbloomModAttributes.LIGHT_DMG_BONUS;
                case SHADOW -> AbloomModAttributes.SHADOW_DMG_BONUS;
                default -> throw new IllegalArgumentException("Unsupported amplifier ring damage element: " + element);
            };
        }

        private static Holder<Attribute> resistance(ElementType element) {
            return switch (element) {
                case FIRE -> AbloomModAttributes.FIRE_RESIST_MOD;
                case PHYSICAL -> AbloomModAttributes.PHYSICAL_RESIST_MOD;
                case WIND -> AbloomModAttributes.WIND_RESIST_MOD;
                case EARTH -> AbloomModAttributes.EARTH_RESIST_MOD;
                case WATER -> AbloomModAttributes.WATER_RESIST_MOD;
                case ICE -> AbloomModAttributes.ICE_RESIST_MOD;
                case ELECTRIC -> AbloomModAttributes.ELECTRIC_RESIST_MOD;
                case ENERGY -> AbloomModAttributes.ENERGY_RESIST_MOD;
                case NATURAL -> AbloomModAttributes.NATURAL_RESIST_MOD;
                case QUANTUM -> AbloomModAttributes.QUANTUM_RESIST_MOD;
                case ETHER -> AbloomModAttributes.ETHER_RESIST_MOD;
                case LIGHT -> AbloomModAttributes.LIGHT_RESIST_MOD;
                case SHADOW -> AbloomModAttributes.SHADOW_RESIST_MOD;
                default -> throw new IllegalArgumentException("Unsupported amplifier ring resistance element: " + element);
            };
        }

        public AttributeModifier modifier() {
            return new AttributeModifier(modifierId(), amount(), AttributeModifier.Operation.ADD_VALUE);
        }
    }

    /** Colors mirrored from Abloom's ElementalTooltipHandler.BUILTIN_ELEMENT_COLORS. */
    public static int elementColor(ElementType element) {
        return switch (element) {
            case FIRE -> 0xFF5500;
            case PHYSICAL -> 0xC0C0C0;
            case WIND -> 0x00FFFF;
            case WATER -> 0x0080FF;
            case EARTH -> 0x8B4513;
            case ICE -> 0x00BFFF;
            case ELECTRIC -> 0xFF19FF;
            case ENERGY -> 0xFFFF00;
            case NATURAL -> 0x32CD32;
            case QUANTUM -> 0x9400D3;
            case ETHER -> 0x24B3A7;
            case LIGHT -> 0xFFF1A5;
            case SHADOW -> 0x4B0082;
            default -> 0xFFFFFF;
        };
    }

    /** Glyphs of the abloom:elements font, matching Abloom's tooltip icons. */
    private static String elementGlyph(ElementType element) {
        return switch (element) {
            case FIRE -> "\uE000";
            case PHYSICAL -> "\uE001";
            case WIND -> "\uE002";
            case EARTH -> "\uE003";
            case WATER -> "\uE004";
            case ICE -> "\uE005";
            case ELECTRIC -> "\uE006";
            case ENERGY -> "\uE007";
            case NATURAL -> "\uE008";
            case QUANTUM -> "\uE009";
            case ETHER -> "\uE00A";
            case LIGHT -> "\uE00B";
            case SHADOW -> "\uE00C";
            default -> "\uE00D";
        };
    }

    public static List<Roll> read(ItemStack stack) {
        CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        if (!tag.contains(KEY, Tag.TAG_LIST)) return List.of();
        ListTag list = tag.getList(KEY, Tag.TAG_COMPOUND);
        List<Roll> rolls = new ArrayList<>(STAT_COUNT);
        for (int i = 0; i < list.size() && rolls.size() < STAT_COUNT; i++) {
            CompoundTag entry = list.getCompound(i);
            Stat stat = Stat.byId(entry.getString(TYPE));
            if (stat == null) continue;
            ElementType element = null;
            if (stat.isElemental()) {
                try {
                    element = ElementType.valueOf(entry.getString(ELEMENT));
                } catch (IllegalArgumentException ignored) {
                    continue;
                }
                if (!isRollable(element)) continue;
            }
            int procs = entry.contains(PROCS, Tag.TAG_INT)
                    ? entry.getInt(PROCS) : stat.stepOf(entry.getInt(VALUE));
            rolls.add(new Roll(stat, element, Math.max(0, Math.min(procs, stat.maxStep()))));
        }
        return List.copyOf(rolls);
    }

    private static boolean isRollable(ElementType element) {
        for (ElementType candidate : ELEMENTS) {
            if (candidate == element) return true;
        }
        return false;
    }

    /** Rolls the three distinct characteristics once and returns true when the item changed. */
    public static boolean rollIfMissing(ItemStack stack, RandomSource random) {
        if (!read(stack).isEmpty()) return false;
        write(stack, roll(random));
        return true;
    }

    public static List<Roll> roll(RandomSource random) {
        List<Stat> pool = new ArrayList<>(List.of(Stat.values()));
        Stat[] stats = new Stat[STAT_COUNT];
        int[] procs = new int[STAT_COUNT];
        for (int i = 0; i < STAT_COUNT; i++) {
            stats[i] = pool.remove(random.nextInt(pool.size()));
        }
        for (int i = 0; i < PROC_BUDGET; i++) {
            procs[random.nextInt(STAT_COUNT)]++;
        }
        List<Roll> rolls = new ArrayList<>(STAT_COUNT);
        for (int i = 0; i < STAT_COUNT; i++) {
            Stat stat = stats[i];
            ElementType element = stat.isElemental()
                    ? ELEMENTS[random.nextInt(ELEMENTS.length)] : null;
            rolls.add(new Roll(stat, element, procs[i]));
        }
        return List.copyOf(rolls);
    }

    public static void write(ItemStack stack, List<Roll> rolls) {
        CompoundTag tag = stack.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag();
        ListTag list = new ListTag();
        for (Roll roll : rolls) {
            CompoundTag entry = new CompoundTag();
            entry.putString(TYPE, roll.stat().id);
            if (roll.element() != null) entry.putString(ELEMENT, roll.element().name());
            entry.putInt(PROCS, roll.procs());
            entry.putInt(VALUE, roll.value());
            list.add(entry);
        }
        tag.put(KEY, list);
        stack.set(DataComponents.CUSTOM_DATA, CustomData.of(tag));
    }
}
