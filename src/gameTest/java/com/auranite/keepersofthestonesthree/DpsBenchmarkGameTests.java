package com.auranite.keepersofthestonesthree;

import com.auranite.abloom.handler.ElementDamageHandler;
import com.auranite.abloom.handler.ElementalCombatListener;
import com.auranite.abloom.init.AbloomModAttributes;
import com.auranite.abloom.util.ElementResistanceManager;
import com.auranite.abloom.util.ElementType;
import com.auranite.abloom.util.IElementalType;
import com.auranite.keepersofthestonesthree.elements.earth.server.EarthStoneAbilityHandler;
import com.auranite.keepersofthestonesthree.elements.ether.server.EtherStoneAbilityHandler;
import com.auranite.keepersofthestonesthree.elements.fire.server.FireStoneAbilityHandler;
import com.auranite.keepersofthestonesthree.elements.ice.server.IceStoneAbilityHandler;
import com.auranite.keepersofthestonesthree.elements.lightning.server.LightningStoneAbilityHandler;
import com.auranite.keepersofthestonesthree.elements.water.server.WaterStoneAbilityHandler;
import com.auranite.keepersofthestonesthree.elements.wind.server.WindStoneAbilityHandler;
import com.auranite.keepersofthestonesthree.registry.Kots3Items;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.animal.Cow;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.CampfireBlock;
import net.minecraft.world.level.block.SlabBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.storage.ServerLevelData;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Measures sustained single-target DPS for every registered stone.
 *
 * <p>The seven implemented stones fight a high-health training dummy in a neutral open-sky
 * overworld arena for 60 seconds. The dummy is a cow: it has no armor and is absent from every
 * elemental resistance/weakness tag, so its resistance to all damage elements is zero. Weapon attacks use the equipped weapon's real attack
 * damage and attack-speed cadence; damaging abilities are used whenever their own
 * resources/cooldowns allow it. Critical hits and resonance explosions use Abloom's normal
 * rules (weapon/stone crit stats and resonance frequency), with a fixed random seed per
 * stone so the report is reproducible. The arena also satisfies each stone's additional
 * passive environment condition for the duration of its measurement (a lit campfire for
 * fire, open sky for wind, a roof for earth, nearby water for water, and a frozen biome for
 * ice, rain for lightning), and restores the arena afterwards. Ether is measured separately in the Overworld,
 * Nether and End because its additional passive differs by dimension. The 43 placeholder
 * stones have no weapon or ability and are reported with zero damage.</p>
 */
@GameTestHolder("kots")
@PrefixGameTestTemplate(false)
public class DpsBenchmarkGameTests {
    private static final int DURATION_TICKS = 1200;
    private static final int DURATION_SECONDS = DURATION_TICKS / 20;
    /** Vanilla's generic.max_health ranged attribute is capped at 1024. */
    private static final float TARGET_HEALTH = 1024.0F;
    /** Fixed per-stone seed for Abloom's critical-hit rolls (level.random). */
    private static final long BENCHMARK_SEED = 0x4B4F5453445053L;

    private static final FireStoneAbilityHandler FIRE_HANDLER = new FireStoneAbilityHandler();
    private static final WindStoneAbilityHandler WIND_HANDLER = new WindStoneAbilityHandler();
    private static final EarthStoneAbilityHandler EARTH_HANDLER = new EarthStoneAbilityHandler();
    private static final WaterStoneAbilityHandler WATER_HANDLER = new WaterStoneAbilityHandler();
    private static final EtherStoneAbilityHandler ETHER_HANDLER = new EtherStoneAbilityHandler();
    private static final IceStoneAbilityHandler ICE_HANDLER = new IceStoneAbilityHandler();
    private static final LightningStoneAbilityHandler LIGHTNING_HANDLER = new LightningStoneAbilityHandler();

    private static final BenchmarkObserver OBSERVER = new BenchmarkObserver();
    private static volatile DamageTracker activeTracker;

    static {
        ElementDamageHandler.registerCombatListener(OBSERVER);
    }

    private record StoneProfile(Item stone, Item weapon) {}

    private record DpsResult(String element, String itemId, boolean implemented, int durationSeconds,
                             double totalDamage, double dps,
                             double weaponDamage, double abilityDamage, double otherDamage,
                             double normalWeaponDamage, double normalAbilityDamage,
                             double critDamage, double resonanceDamage,
                             int critHits, int doubleCritHits, double critTotalDamage,
                             int resonanceExplosions, int shatteredResonances,
                             int attacks, int abilityUses,
                             double abilityCritDamage, double abilityResonanceDamage) {
        double ordinaryAttackDamage() {
            return normalWeaponDamage + critDamage - abilityCritDamage;
        }

        double directAbilityDamage() {
            return normalAbilityDamage + abilityCritDamage;
        }
    }

    private static StoneProfile profile(String element) {
        return switch (element) {
            case "fire" -> new StoneProfile(Kots3Items.FIRE_STONE.get(), Kots3Items.FIRE_SWORD.get());
            case "air" -> new StoneProfile(Kots3Items.AIR_STONE.get(), Kots3Items.AIR_RAPIER.get());
            case "earth" -> new StoneProfile(Kots3Items.EARTH_STONE.get(), Kots3Items.EARTH_HAMMER.get());
            case "water" -> new StoneProfile(Kots3Items.WATER_STONE.get(), Kots3Items.WATER_KATANA.get());
            case "ether" -> new StoneProfile(Kots3Items.ETHER_STONE.get(), Kots3Items.ETHER_GLAIVE.get());
            case "ice" -> new StoneProfile(Kots3Items.ICE_STONE.get(), Kots3Items.ICE_SPEAR.get());
            case "lightning" -> new StoneProfile(Kots3Items.LIGHTNING_STONE.get(), Kots3Items.LIGHTNING_FALCHION.get());
            default -> new StoneProfile(BuiltInRegistries.ITEM.get(
                    ResourceLocation.fromNamespaceAndPath("kots", element + "_stone")), null);
        };
    }

    private static DpsResult emptyResult(String element, String itemId) {
        return new DpsResult(element, itemId, false, DURATION_SECONDS,
                0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0);
    }

    private record BenchmarkCase(String label, String element, ResourceKey<Level> dimension) {}

    private static List<BenchmarkCase> benchmarkCases() {
        List<BenchmarkCase> cases = new ArrayList<>();
        for (String element : Kots3Items.ELEMENTS) {
            if (element.equals("ether")) {
                cases.add(new BenchmarkCase("ether_overworld", element, Level.OVERWORLD));
                cases.add(new BenchmarkCase("ether_nether", element, Level.NETHER));
                cases.add(new BenchmarkCase("ether_end", element, Level.END));
            } else {
                cases.add(new BenchmarkCase(element, element, Level.OVERWORLD));
            }
        }
        return cases;
    }

    @GameTest(template = "empty", batch = "dps_benchmark", skyAccess = true, timeoutTicks = 100)
    public static void dpsBenchmarkForEveryStone(GameTestHelper helper) {
        List<BenchmarkCase> cases = benchmarkCases();
        List<DpsResult> results = new ArrayList<>();
        for (BenchmarkCase benchmarkCase : cases) {
            String element = benchmarkCase.element();
            StoneProfile profile = profile(element);
            helper.assertTrue(profile.stone() != Items.AIR, element + " stone item must be registered");
            if (profile.weapon() == null) {
                String id = BuiltInRegistries.ITEM.getKey(profile.stone()).toString();
                results.add(emptyResult(benchmarkCase.label(), id));
                continue;
            }
            results.add(measure(helper, benchmarkCase, profile));
        }

        helper.assertValueEqual(results.size(), cases.size(), "every registered stone must be benchmarked");
        for (DpsResult result : results) {
            if (result.implemented()) {
                helper.assertTrue(result.totalDamage() > 0, result.element() + " must deal positive DPS");
                helper.assertTrue(result.dps() > 0, result.element() + " DPS must be positive");
                helper.assertTrue(result.weaponDamage() > 0, result.element() + " must include weapon damage");
                helper.assertTrue(Math.abs(result.dps() - result.totalDamage() / DURATION_SECONDS) < 0.001,
                        result.element() + " DPS must equal damage divided by duration");
                helper.assertTrue(result.weaponDamage() + result.abilityDamage() + result.otherDamage()
                                <= result.totalDamage() + 0.05,
                        result.element() + " source breakdown must not exceed measured health loss");
                double chartPartition = result.normalWeaponDamage() + result.normalAbilityDamage()
                        + result.critDamage() + result.resonanceDamage() + result.otherDamage();
                helper.assertTrue(Math.abs(chartPartition - result.totalDamage()) < 0.05,
                        result.element() + " crit/resonance partition must equal measured health loss");
                helper.assertTrue(Math.abs(result.normalAbilityDamage() + result.abilityCritDamage()
                                + result.abilityResonanceDamage() - result.abilityDamage()) < 0.05,
                        result.element() + " ability partition must include critical and resonance ability hits");
                double ordinaryAttacks = result.ordinaryAttackDamage();
                double directAbilityDamage = result.directAbilityDamage();
                double sourceChartPartition = ordinaryAttacks + directAbilityDamage
                        + result.resonanceDamage() + result.otherDamage();
                helper.assertTrue(Math.abs(sourceChartPartition - result.totalDamage()) < 0.05,
                        result.element() + " source chart must not count ability damage twice");
                helper.assertTrue(Math.abs(directAbilityDamage - (result.abilityDamage() - result.abilityResonanceDamage())) < 0.05,
                        result.element() + " direct ability damage must exclude all resonance hits");
                helper.assertTrue(result.critHits() > 0 && result.critTotalDamage() > 0,
                        result.element() + " must include critical hits");
                helper.assertTrue(result.critTotalDamage() >= result.critDamage() - 0.05,
                        result.element() + " crit total must include non-resonance crit damage");
                helper.assertTrue(result.resonanceDamage() >= 0,
                        result.element() + " resonance damage must not be negative");
                String stone = result.element().startsWith("ether") ? "ether" : result.element();
                if (List.of("fire", "air", "earth", "ether", "ice", "lightning").contains(stone)) {
                    helper.assertTrue(result.abilityDamage() > 0,
                            result.element() + " must include damage from its ability");
                }
                if (stone.equals("ether")) {
                    helper.assertTrue(directAbilityDamage < 0.05, "ether's shattered resonance belongs only in resonance damage");
                } else if (stone.equals("lightning")) {
                    helper.assertTrue(directAbilityDamage > 0, "lightning's critical discharge belongs in ability damage");
                }
            } else {
                helper.assertTrue(result.totalDamage() == 0 && result.dps() == 0,
                        result.element() + " placeholder stone must report zero DPS");
            }
        }

        writeCsv(helper, results);
        helper.succeed();
    }

    private static DpsResult measure(GameTestHelper helper, BenchmarkCase benchmarkCase, StoneProfile profile) {
        String element = benchmarkCase.element();
        String label = benchmarkCase.label();
        ServerLevel overworld = helper.getLevel();
        ServerLevel level = benchmarkCase.dimension().equals(Level.OVERWORLD)
                ? overworld : overworld.getServer().getLevel(benchmarkCase.dimension());
        helper.assertTrue(level != null, "dimension must exist: " + benchmarkCase.dimension().location());
        boolean overworldArena = level == overworld;
        Vec3 playerPos = overworldArena ? helper.absoluteVec(new Vec3(1.5, 1.5, 1.5))
                : new Vec3(0.5, 200.0, 0.5);
        ServerPlayer player = FakePlayerFactory.get(level,
                new GameProfile(UUID.randomUUID(), "Kots-DPS-" + label));
        player.setPos(playerPos);
        player.setYRot(0);
        player.setXRot(0);
        player.setNoGravity(true);
        WindStoneGameTests.setStone(player, profile.stone());
        ItemStack weaponStack = new ItemStack(profile.weapon());
        player.setItemSlot(EquipmentSlot.MAINHAND, weaponStack);
        // FakePlayer is not ticked, so apply the equipment attribute modifiers explicitly.
        weaponStack.forEachModifier(EquipmentSlot.MAINHAND, (attribute, modifier) -> {
            var instance = player.getAttribute(attribute);
            if (instance != null) instance.addTransientModifier(modifier);
        });

        Vec3 targetPos = playerPos.add(0, 0, 3.0);
        Cow target;
        if (overworldArena) {
            target = helper.spawn(EntityType.COW, new BlockPos(1, 1, 5));
        } else {
            level.getChunkAt(BlockPos.containing(playerPos));
            target = new Cow(EntityType.COW, level);
            target.setPos(targetPos);
            helper.assertTrue(level.addFreshEntity(target), label + " training dummy must spawn");
        }
        target.setNoAi(true);
        target.setNoGravity(true);
        target.getAttribute(Attributes.MAX_HEALTH).setBaseValue(TARGET_HEALTH);
        target.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
        target.setHealth(TARGET_HEALTH);
        helper.assertTrue(target.getMaxHealth() >= TARGET_HEALTH, "training dummy must have the full benchmark health");
        helper.assertTrue(target.getArmorValue() == 0, "training dummy must have no armor");
        for (ElementType type : ElementType.values()) {
            helper.assertTrue(ElementResistanceManager.getResistance(target, type)
                            == ElementResistanceManager.Resistance.ZERO,
                    "training dummy must be neutral to " + type + " damage");
        }
        target.setPos(targetPos);
        target.setDeltaMovement(Vec3.ZERO);

        double attackDamage = player.getAttributeValue(Attributes.ATTACK_DAMAGE);
        double attackSpeed = player.getAttributeValue(Attributes.ATTACK_SPEED);
        int attackInterval = Math.max(1, (int) Math.ceil(20.0 / attackSpeed));
        ServerLevelData levelData = (ServerLevelData) level.getLevelData();
        long originalGameTime = level.getGameTime();
        DamageTracker tracker = new DamageTracker(element, player, target);
        ArenaEnvironment environment = new ArenaEnvironment(level);
        int attacks = 0;
        int abilityUses = 0;
        int nextGustTick = 0;
        double totalDamage;
        // Deterministic crit/resonance rolls per stone; level.random is what Abloom rolls on.
        level.random.setSeed(BENCHMARK_SEED ^ (long) element.hashCode());
        try {
            environment.activate(element, player);
            activeTracker = tracker;
            NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, (Consumer<LivingDamageEvent.Post>) tracker);
            for (int tick = 0; tick < DURATION_TICKS; tick++) {
                levelData.setGameTime(originalGameTime + tick);
                player.tickCount = tick;
                player.setPos(playerPos);
                player.setYRot(0);
                player.setXRot(0);

                // Keep the dummy alive for the whole window and tick it so invulnerability,
                // fire and timed effects behave as they do in play.
                target.setHealth(TARGET_HEALTH);
                target.tick();
                target.setPos(targetPos);
                target.setDeltaMovement(Vec3.ZERO);

                tickElement(element, player);

                switch (element) {
                    case "fire" -> {
                        if (FireStoneAbilityHandler.tryUseFlameTongue(player)) abilityUses++;
                    }
                    case "air" -> {
                        if (tick >= nextGustTick) {
                            if (WindStoneAbilityHandler.tryUseWindGust(player)) {
                                abilityUses++;
                                nextGustTick = tick + 140;
                            } else {
                                nextGustTick = tick + 1;
                            }
                        }
                    }
                    case "earth" -> {
                        CompoundTag state = player.getPersistentData().getCompound("Kots3EarthState");
                        if (state.getInt("CrushingStacks") > 0 && !state.getBoolean("EarthquakeArmed")
                                && EarthStoneAbilityHandler.tryToggleEarthquake(player)) {
                            abilityUses++;
                        }
                    }
                    case "ether" -> {
                        CompoundTag state = player.getPersistentData().getCompound("Kots3EtherState");
                        if (state.getInt("EtherEnergy") >= 100 && !state.getBoolean("StrikeArmed")
                                && EtherStoneAbilityHandler.tryToggleStrike(player)) {
                            abilityUses++;
                        }
                    }
                    case "ice" -> {
                        CompoundTag state = player.getPersistentData().getCompound("Kots3IceState");
                        if (state.getInt("FreezePoints") >= 3 && IceStoneAbilityHandler.tryUseFrostBeam(player)) {
                            abilityUses++;
                        }
                    }
                    case "lightning" -> {
                        if (LightningStoneAbilityHandler.tryUseDischarge(player, target)) abilityUses++;
                    }
                    default -> {
                        // Water's ability is healing and deals no damage.
                    }
                }

                if (tick % attackInterval == 0) {
                    if (target.hurt(player.damageSources().playerAttack(player), (float) attackDamage)) {
                        attacks++;
                    }
                }
                tracker.dropUnmatchedPending();
            }
            totalDamage = tracker.totalDamage;
        } finally {
            activeTracker = null;
            NeoForge.EVENT_BUS.unregister(tracker);
            environment.restore();
            levelData.setGameTime(originalGameTime);
            player.stopUsingItem();
            logoutElement(element, player);
            target.discard();
            player.discard();
        }

        double dps = totalDamage / DURATION_SECONDS;
        String itemId = BuiltInRegistries.ITEM.getKey(profile.stone()).toString();
        return new DpsResult(label, itemId, true, DURATION_SECONDS, totalDamage, dps,
                tracker.weaponDamage, tracker.abilityDamage, tracker.otherDamage,
                tracker.normalWeaponDamage, tracker.normalAbilityDamage,
                tracker.critDamage, tracker.resonanceDamage,
                tracker.critHits, tracker.doubleCritHits, tracker.critTotalDamage,
                tracker.resonanceExplosions, tracker.shatteredResonances,
                attacks, abilityUses, tracker.abilityCritDamage, tracker.abilityResonanceDamage);
    }

    /**
     * Enables the environmental condition for a stone's additional passive during its
     * measurement and restores the arena afterwards. Wind already has open sky in the
     * GameTest arena; ether is measured directly in each dimension.
     */
    private static final class ArenaEnvironment {
        private final ServerLevel level;
        private BlockPos modifiedPos;
        private BlockState originalState;
        private LevelChunk biomeChunk;
        private Holder<Biome> originalBiome;
        private Float originalRainLevel;

        ArenaEnvironment(ServerLevel level) {
            this.level = level;
        }

        void activate(String element, ServerPlayer player) {
            switch (element) {
                case "fire" -> replaceBlock(BlockPos.containing(player.position().add(-3, 0, 0)),
                        Blocks.CAMPFIRE.defaultBlockState().setValue(CampfireBlock.LIT, true));
                case "earth" -> replaceBlock(
                        BlockPos.containing(player.getX(), player.getEyeY() + 1.0, player.getZ()),
                        Blocks.STONE.defaultBlockState());
                case "water" -> replaceBlock(BlockPos.containing(player.position().add(-3, 0, 0)),
                        Blocks.OAK_SLAB.defaultBlockState().setValue(SlabBlock.WATERLOGGED, true));
                case "ice" -> {
                    biomeChunk = level.getChunkAt(player.blockPosition());
                    originalBiome = level.getBiome(player.blockPosition());
                    var sampler = level.getChunkSource().randomState().sampler();
                    var frozen = level.holderOrThrow(Biomes.FROZEN_OCEAN);
                    biomeChunk.fillBiomesFromNoise((x, y, z, climate) -> frozen, sampler);
                }
                case "lightning" -> {
                    originalRainLevel = level.getRainLevel(1.0F);
                    level.setRainLevel(1.0F);
                }
                default -> {
                    // Wind's open-sky and ether's per-dimension conditions are handled separately.
                }
            }
        }

        private void replaceBlock(BlockPos pos, BlockState state) {
            modifiedPos = pos;
            originalState = level.getBlockState(pos);
            level.setBlockAndUpdate(pos, state);
        }

        void restore() {
            if (originalRainLevel != null) level.setRainLevel(originalRainLevel);
            if (modifiedPos != null) {
                level.setBlockAndUpdate(modifiedPos, originalState);
                modifiedPos = null;
                originalState = null;
            }
            if (biomeChunk != null) {
                Holder<Biome> original = originalBiome;
                var sampler = level.getChunkSource().randomState().sampler();
                biomeChunk.fillBiomesFromNoise((x, y, z, climate) -> original, sampler);
                biomeChunk = null;
                originalBiome = null;
            }
        }
    }

    private static void tickElement(String element, ServerPlayer player) {
        PlayerTickEvent.Post event = new PlayerTickEvent.Post(player);
        switch (element) {
            case "fire" -> FIRE_HANDLER.onPlayerTick(event);
            case "air" -> WIND_HANDLER.onPlayerTick(event);
            case "earth" -> EARTH_HANDLER.onPlayerTick(event);
            case "water" -> WATER_HANDLER.onPlayerTick(event);
            case "ether" -> ETHER_HANDLER.onPlayerTick(event);
            case "ice" -> ICE_HANDLER.onPlayerTick(event);
            case "lightning" -> LIGHTNING_HANDLER.onPlayerTick(event);
            default -> { }
        }
    }

    private static void logoutElement(String element, ServerPlayer player) {
        PlayerEvent.PlayerLoggedOutEvent event = new PlayerEvent.PlayerLoggedOutEvent(player);
        switch (element) {
            case "fire" -> FIRE_HANDLER.onPlayerLogout(event);
            case "air" -> WIND_HANDLER.onPlayerLogout(event);
            case "earth" -> EARTH_HANDLER.onPlayerLogout(event);
            case "water" -> WATER_HANDLER.onPlayerLogout(event);
            case "ether" -> ETHER_HANDLER.onPlayerLogout(event);
            case "ice" -> ICE_HANDLER.onPlayerLogout(event);
            case "lightning" -> LIGHTNING_HANDLER.onPlayerLogout(event);
            default -> { }
        }
    }

    private enum DamageCategory { WEAPON, ABILITY, OTHER }

    private static final class HitInfo {
        final ElementalCombatListener.Hit hit;
        boolean critical;
        boolean doubleCritical;
        boolean resonance;
        boolean shattered;
        boolean finished;
        boolean hasPost;
        float damage;
        DamageCategory category = DamageCategory.OTHER;

        HitInfo(ElementalCombatListener.Hit hit) {
            this.hit = hit;
        }
    }

    /**
     * Observes Abloom's per-hit callbacks so the benchmark can separate critical hits and
     * resonance-multiplied hits from ordinary weapon/ability damage without changing combat.
     */
    private static final class BenchmarkObserver implements ElementalCombatListener {
        @Override
        public float aroundHit(Hit hit, float amount, Supplier<Float> next) {
            DamageTracker tracker = activeTracker;
            if (tracker == null || !tracker.matches(hit)) return next.get();
            return tracker.track(hit, next);
        }

        @Override
        public void onCriticalRoll(Hit hit, boolean critical, boolean doubleCritical) {
            DamageTracker tracker = activeTracker;
            if (tracker != null) tracker.recordCritical(hit, critical, doubleCritical);
        }

        @Override
        public void onResonance(LivingEntity target, LivingEntity attacker, IElementalType type,
                                boolean shattered, boolean effectApplied) {
            DamageTracker tracker = activeTracker;
            if (tracker != null) tracker.recordResonance(target, attacker, shattered);
        }
    }

    private static final class DamageTracker implements Consumer<LivingDamageEvent.Post> {
        final String element;
        final ServerPlayer player;
        final Cow target;
        final Deque<HitInfo> activeHits = new ArrayDeque<>();
        final Deque<HitInfo> pendingHits = new ArrayDeque<>();
        double totalDamage;
        double weaponDamage;
        double abilityDamage;
        double otherDamage;
        double normalWeaponDamage;
        double normalAbilityDamage;
        double critDamage;
        double resonanceDamage;
        double abilityCritDamage;
        double abilityResonanceDamage;
        int critHits;
        int doubleCritHits;
        double critTotalDamage;
        int resonanceExplosions;
        int shatteredResonances;

        DamageTracker(String element, ServerPlayer player, Cow target) {
            this.element = element;
            this.player = player;
            this.target = target;
        }

        boolean matches(ElementalCombatListener.Hit hit) {
            return hit.target() == target && hit.attacker() == player;
        }

        float track(ElementalCombatListener.Hit hit, Supplier<Float> next) {
            HitInfo info = new HitInfo(hit);
            activeHits.addLast(info);
            boolean completed = false;
            try {
                float result = next.get();
                completed = true;
                return result;
            } finally {
                if (activeHits.peekLast() == info) activeHits.removeLast();
                else activeHits.remove(info);
                if (completed) {
                    info.category = classify(info);
                    info.finished = true;
                    if (hit.direct()) {
                        if (info.hasPost) account(info);
                    } else {
                        pendingHits.addLast(info);
                    }
                }
            }
        }

        private DamageCategory classify(HitInfo info) {
            LivingEntity attacker = info.hit.attacker();
            if (attacker != player) return DamageCategory.OTHER;
            boolean ability = switch (element) {
                case "fire" -> FireStoneAbilityHandler.isApplyingFlameTongue(target, attacker);
                case "air" -> WindStoneAbilityHandler.isApplyingWindGust(target, attacker);
                case "earth" -> EarthStoneAbilityHandler.isApplyingEarthquake(target, attacker);
                case "ether" -> EtherStoneAbilityHandler.isApplyingEtherStrike(target, attacker);
                case "ice" -> IceStoneAbilityHandler.isApplyingFrostBeam(target, attacker);
                case "lightning" -> LightningStoneAbilityHandler.isApplyingDischarge(target, attacker);
                default -> false;
            };
            return ability ? DamageCategory.ABILITY : DamageCategory.WEAPON;
        }

        void recordCritical(ElementalCombatListener.Hit hit, boolean critical, boolean doubleCritical) {
            if (!critical) return;
            HitInfo info = findActive(hit);
            if (info != null) {
                info.critical = true;
                info.doubleCritical |= doubleCritical;
            }
        }

        void recordResonance(LivingEntity resonanceTarget, LivingEntity attacker, boolean shattered) {
            if (resonanceTarget != target || attacker != player) return;
            HitInfo info = activeHits.peekLast();
            if (info != null && info.hit.target() == target && info.hit.attacker() == player) {
                info.resonance = true;
                info.shattered = shattered;
            }
        }

        private HitInfo findActive(ElementalCombatListener.Hit hit) {
            Iterator<HitInfo> descending = activeHits.descendingIterator();
            while (descending.hasNext()) {
                HitInfo info = descending.next();
                if (info.hit.target() == hit.target() && info.hit.source() == hit.source()
                        && info.hit.attacker() == hit.attacker()) {
                    return info;
                }
            }
            return null;
        }

        @Override
        public void accept(LivingDamageEvent.Post event) {
            if (event.getEntity() != target) return;
            float damage = event.getNewDamage();
            if (!(damage > 0) || !Float.isFinite(damage)) return;
            HitInfo info = findActive(event.getSource());
            if (info != null) {
                info.damage += damage;
                info.hasPost = true;
                if (info.finished) account(info);
                return;
            }
            info = pollPending(event.getSource());
            if (info != null) {
                info.damage += damage;
                info.hasPost = true;
                if (info.finished) account(info);
                else pendingHits.addFirst(info);
                return;
            }
            totalDamage += damage;
            otherDamage += damage;
        }

        private HitInfo findActive(DamageSource source) {
            Iterator<HitInfo> descending = activeHits.descendingIterator();
            while (descending.hasNext()) {
                HitInfo info = descending.next();
                if (!info.hasPost && info.hit.target() == target && info.hit.source() == source) {
                    return info;
                }
            }
            return null;
        }

        private HitInfo pollPending(DamageSource source) {
            Iterator<HitInfo> iterator = pendingHits.iterator();
            while (iterator.hasNext()) {
                HitInfo info = iterator.next();
                if (info.hit.target() == target && info.hit.source() == source) {
                    iterator.remove();
                    return info;
                }
            }
            return null;
        }

        void dropUnmatchedPending() {
            pendingHits.clear();
        }

        private void account(HitInfo info) {
            double damage = info.damage;
            if (!(damage > 0) || !Double.isFinite(damage)) return;
            totalDamage += damage;
            switch (info.category) {
                case WEAPON -> weaponDamage += damage;
                case ABILITY -> abilityDamage += damage;
                case OTHER -> otherDamage += damage;
            }
            if (info.critical) {
                critHits++;
                if (info.doubleCritical) doubleCritHits++;
                critTotalDamage += damage;
            }
            if (info.resonance) {
                if (info.shattered) shatteredResonances++;
                else resonanceExplosions++;
            }
            if (info.category == DamageCategory.OTHER) {
                // Already counted as otherDamage above; resonance/crit stats still overlap it.
            } else if (info.resonance) {
                resonanceDamage += damage;
                if (info.category == DamageCategory.ABILITY) abilityResonanceDamage += damage;
            } else if (info.critical) {
                critDamage += damage;
                if (info.category == DamageCategory.ABILITY) abilityCritDamage += damage;
            } else if (info.category == DamageCategory.WEAPON) {
                normalWeaponDamage += damage;
            } else {
                normalAbilityDamage += damage;
            }
        }
    }

    private static void writeCsv(GameTestHelper helper, List<DpsResult> results) {
        StringBuilder csv = new StringBuilder();
        csv.append("element,item_id,implemented,duration_seconds,total_damage,dps,")
                .append("weapon_damage,ability_damage,other_damage,")
                .append("normal_weapon_damage,normal_ability_damage,crit_damage,resonance_damage,")
                .append("crit_hits,double_crit_hits,crit_total_damage,")
                .append("resonance_explosions,shattered_resonances,attacks,ability_uses,")
                .append("ability_crit_damage,ability_resonance_damage,ordinary_attack_damage,direct_ability_damage\n");
        for (DpsResult result : results) {
            csv.append(result.element()).append(',')
                    .append(result.itemId()).append(',')
                    .append(result.implemented()).append(',')
                    .append(result.durationSeconds()).append(',')
                    .append(format(result.totalDamage())).append(',')
                    .append(format(result.dps())).append(',')
                    .append(format(result.weaponDamage())).append(',')
                    .append(format(result.abilityDamage())).append(',')
                    .append(format(result.otherDamage())).append(',')
                    .append(format(result.normalWeaponDamage())).append(',')
                    .append(format(result.normalAbilityDamage())).append(',')
                    .append(format(result.critDamage())).append(',')
                    .append(format(result.resonanceDamage())).append(',')
                    .append(result.critHits()).append(',')
                    .append(result.doubleCritHits()).append(',')
                    .append(format(result.critTotalDamage())).append(',')
                    .append(result.resonanceExplosions()).append(',')
                    .append(result.shatteredResonances()).append(',')
                    .append(result.attacks()).append(',')
                    .append(result.abilityUses()).append(',')
                    .append(format(result.abilityCritDamage())).append(',')
                    .append(format(result.abilityResonanceDamage())).append(',')
                    .append(format(result.ordinaryAttackDamage())).append(',')
                    .append(format(result.directAbilityDamage())).append('\n');
            System.out.println("KOTS_DPS|" + result.element() + "|dps=" + format(result.dps())
                    + "|total=" + format(result.totalDamage())
                    + "|ordinaryAttacks=" + format(result.ordinaryAttackDamage())
                    + "|ability=" + format(result.directAbilityDamage())
                    + "|other=" + format(result.otherDamage())
                    + "|normalWeapon=" + format(result.normalWeaponDamage())
                    + "|normalAbility=" + format(result.normalAbilityDamage())
                    + "|crit=" + format(result.critDamage())
                    + "|resonance=" + format(result.resonanceDamage())
                    + "|critHits=" + result.critHits()
                    + "|critTotal=" + format(result.critTotalDamage())
                    + "|resonanceExplosions=" + result.resonanceExplosions()
                    + "|shatteredResonances=" + result.shatteredResonances()
                    + "|attacks=" + result.attacks()
                    + "|abilityUses=" + result.abilityUses());
        }
        Path path = helper.getLevel().getServer().getServerDirectory().resolve("kots-dps-results.csv").toAbsolutePath();
        try {
            Files.writeString(path, csv.toString(), StandardCharsets.UTF_8);
            System.out.println("KOTS_DPS_CSV|" + path);
        } catch (IOException failure) {
            throw new AssertionError("Could not write DPS results to " + path, failure);
        }
    }

    private static String format(double value) {
        return String.format(java.util.Locale.ROOT, "%.4f", value);
    }
}
