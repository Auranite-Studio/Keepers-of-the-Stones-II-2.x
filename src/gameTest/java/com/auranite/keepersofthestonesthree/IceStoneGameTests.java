package com.auranite.keepersofthestonesthree;

import com.auranite.abloom.handler.ElementDamageHandler;
import com.auranite.abloom.init.AbloomModAttributes;
import com.auranite.abloom.init.AbloomModEffects;
import com.auranite.abloom.registries.ElementalWeaponRegistry;
import com.auranite.abloom.util.ElementType;
import com.auranite.keepersofthestonesthree.elements.ice.network.SyncIceStatePayload;
import com.auranite.keepersofthestonesthree.elements.ice.server.IceStoneAbilityHandler;
import com.auranite.keepersofthestonesthree.equipment.ElementalStoneCuriosHandler;
import com.auranite.keepersofthestonesthree.materials.PowerLock;
import com.auranite.keepersofthestonesthree.registry.Kots3Effects;
import com.auranite.keepersofthestonesthree.registry.Kots3Items;
import com.mojang.authlib.GameProfile;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.PacketSendListener;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.server.network.CommonListenerCookie;
import net.minecraft.server.network.ServerGamePacketListenerImpl;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biomes;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayerFactory;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.item.ItemTossEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.minecraft.core.Direction;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.lang.reflect.Proxy;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

@GameTestHolder("kots")
@PrefixGameTestTemplate(false)
public class IceStoneGameTests {
    private static final IceStoneAbilityHandler HANDLER = new IceStoneAbilityHandler();
    private static final ElementalStoneCuriosHandler EQUIPMENT = new ElementalStoneCuriosHandler();

    private static final class IceSyncObserver extends ServerGamePacketListenerImpl implements AutoCloseable {
        private final ServerGamePacketListenerImpl previous;
        final List<SyncIceStatePayload> payloads = new ArrayList<>();

        IceSyncObserver(ServerPlayer player) {
            super(player.server, player.connection.getConnection(), player,
                    CommonListenerCookie.createInitial(player.getGameProfile(), false));
            previous = player.connection;
            player.connection = this;
        }

        @Override
        public void send(Packet<?> packet) {
            if (!(packet instanceof ClientboundCustomPayloadPacket custom)
                    || !(custom.payload() instanceof SyncIceStatePayload payload)) return;
            FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
            try {
                SyncIceStatePayload.STREAM_CODEC.encode(buffer, payload);
                SyncIceStatePayload decoded = SyncIceStatePayload.STREAM_CODEC.decode(buffer);
                payloads.add(decoded);
                IPayloadContext context = (IPayloadContext) Proxy.newProxyInstance(IPayloadContext.class.getClassLoader(),
                        new Class<?>[]{IPayloadContext.class}, (proxy, method, arguments) -> switch (method.getName()) {
                            case "player" -> player;
                            case "enqueueWork" -> {
                                ((Runnable) arguments[0]).run();
                                yield CompletableFuture.completedFuture(null);
                            }
                            default -> throw new UnsupportedOperationException(method.getName());
                        });
                decoded.handle(context);
            } finally { buffer.release(); }
        }

        @Override
        public void send(Packet<?> packet, PacketSendListener listener) { send(packet); }

        @Override
        public void close() { player.connection = previous; }
    }

    private static ServerPlayer createPlayer(GameTestHelper helper) {
        ServerPlayer player = FakePlayerFactory.get(helper.getLevel(), new GameProfile(UUID.randomUUID(), "Kots-Ice-Test"));
        player.setPos(helper.absoluteVec(new Vec3(1.5, 1.5, 1.5)));
        player.setYRot(0);
        player.setXRot(0);
        player.setNoGravity(true);
        WindStoneGameTests.setStone(player, Kots3Items.ICE_STONE.get());
        player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Kots3Items.ICE_SPEAR.get()));
        player.getAttribute(AbloomModAttributes.CRIT_CHANCE).setBaseValue(-1);
        player.getAttribute(AbloomModAttributes.RESONANCE_CRIT_CHANCE).setBaseValue(0);
        HANDLER.onPlayerTick(new PlayerTickEvent.Post(player));
        return player;
    }

    private static Villager createTarget(GameTestHelper helper) {
        Villager target = helper.spawn(EntityType.VILLAGER, new BlockPos(1, 1, 5));
        target.setNoAi(true);
        target.setNoGravity(true);
        target.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
        target.setHealth(1000);
        return target;
    }

    private static void removePlayer(ServerPlayer player) {
        HANDLER.onPlayerLogout(new PlayerEvent.PlayerLoggedOutEvent(player));
        player.discard();
    }

    private static int points(ServerPlayer player) {
        return player.getPersistentData().getCompound("Kots3IceState").getInt("FreezePoints");
    }

    private static void charge(ServerPlayer player, Villager target) {
        for (int i = 0; i < 3; i++) IceStoneAbilityHandler.onIceResonance(player, target);
    }

    private static void tickBeam(ServerPlayer player, Villager target, int ticks) {
        for (int tick = 0; tick < ticks; tick++) {
            target.invulnerableTime = 0;
            HANDLER.onPlayerTick(new PlayerTickEvent.Post(player));
        }
    }

    private static void assertClose(GameTestHelper helper, double actual, double expected, String message) {
        helper.assertTrue(Math.abs(actual - expected) < 0.001, message + ": expected " + expected + ", was " + actual);
    }

    @GameTest(template = "empty", batch = "ice_stone")
    public static void spearStagesAndActualRpMatchTheSpecification(GameTestHelper helper) {
        var stages = ElementalWeaponRegistry.getStages(ResourceLocation.parse("kots:ice_spear"));
        helper.assertValueEqual(stages.stream().map(stage -> stage.element()).toList(),
                List.of(ElementType.PHYSICAL, ElementType.PHYSICAL, ElementType.ICE), "stage elements");
        helper.assertValueEqual(stages.stream().map(stage -> stage.accumulation()).toList(), List.of(4F, 6F, 12F), "RP");
        helper.assertValueEqual(stages.stream().map(stage -> stage.damageMultiplier()).toList(), List.of(0.6F, 0.8F, 1F), "stage multipliers");
        ServerPlayer player = createPlayer(helper);
        try {
            Villager target = createTarget(helper);
            for (int stage = 0; stage < 3; stage++) {
                target.invulnerableTime = 0;
                target.hurt(player.damageSources().playerAttack(player), 10);
            }
            assertClose(helper, 1000 - target.getHealth(), 6 + 8 + 10 * 1.075, "stage damage and ice shred");
            helper.assertValueEqual(ElementDamageHandler.getElementPoints(target, ElementType.PHYSICAL), 10, "physical RP");
            helper.assertValueEqual(ElementDamageHandler.getElementPoints(target, ElementType.ICE), 13,
                    "12 base ice RP increased by 7.5% resistance shred and rounded by Abloom");
            helper.assertValueEqual(points(player), 0, "ordinary hits grant no points");
            helper.succeed();
        } finally { removePlayer(player); }
    }

    @GameTest(template = "empty", batch = "ice_stone")
    public static void bothRealResonancePathsAwardTwoPointsAndCapAtThree(GameTestHelper helper) {
        ServerPlayer player = createPlayer(helper);
        try {
            Villager target = createTarget(helper);
            ElementDamageHandler.dealElementDamage(target, ElementType.ICE, 1, 100F, player, false);
            helper.assertValueEqual(points(player), 2, "threshold resonance");
            removePlayer(player);
            player = createPlayer(helper);
            ElementDamageHandler.triggerShatteredResonanceExplosion(target, ElementType.ICE, 1, 0, player);
            helper.assertValueEqual(points(player), 2, "shattered resonance");
            ElementDamageHandler.triggerShatteredResonanceExplosion(target, ElementType.FIRE, 1, 0, player);
            helper.assertValueEqual(points(player), 2, "other element");
            for (int i = 0; i < 4; i++) ElementDamageHandler.triggerShatteredResonanceExplosion(target, ElementType.ICE, 1, 0, player);
            helper.assertValueEqual(points(player), 3, "maximum");
            helper.succeed();
        } finally { removePlayer(player); }
    }

    @GameTest(template = "empty", batch = "ice_stone")
    public static void frozenHitsUseActualElementAndRequireExistingFreeze(GameTestHelper helper) {
        ServerPlayer player = createPlayer(helper);
        try {
            Villager target = createTarget(helper);
            target.addEffect(new MobEffectInstance(Kots3Effects.DEEP_FREEZE, 100));
            ElementDamageHandler.dealElementDamage(target, ElementType.ICE, 1, 0, player, false);
            helper.assertValueEqual(points(player), 0, "deep freeze alone is not Freeze");
            target.addEffect(new MobEffectInstance(AbloomModEffects.FREEZE, 100));
            target.invulnerableTime = 0;
            ElementDamageHandler.dealElementDamage(target, ElementType.PHYSICAL, 1, 0, player, false);
            helper.assertValueEqual(points(player), 0, "physical direct damage");
            target.invulnerableTime = 0;
            ElementDamageHandler.dealElementDamage(target, ElementType.ICE, 1, 0, player, false);
            helper.assertValueEqual(points(player), 1, "direct ice hit on frozen target");
            for (int stage = 0; stage < 2; stage++) {
                target.invulnerableTime = 0;
                target.hurt(player.damageSources().playerAttack(player), 1);
            }
            helper.assertValueEqual(points(player), 1, "physical spear stages");
            target.invulnerableTime = 0;
            target.hurt(player.damageSources().playerAttack(player), 1);
            helper.assertValueEqual(points(player), 2, "ice spear stage");
            target.invulnerableTime = 0;
            ElementDamageHandler.dealElementDamage(target, ElementType.ICE, 1, 100, player, false);
            helper.assertValueEqual(points(player), 3, "hit and resonance cap together");
            helper.succeed();
        } finally { removePlayer(player); }
    }

    @GameTest(template = "empty", batch = "ice_stone")
    public static void frozenTargetFeedsBeamButCancelledAndAbsorbedHitsDoNot(GameTestHelper helper) {
        ServerPlayer player = createPlayer(helper);
        Villager target = createTarget(helper);
        Consumer<LivingIncomingDamageEvent> cancel = event -> {
            if (event.getEntity() == target) event.setCanceled(true);
        };
        try {
            charge(player, target);
            target.addEffect(new MobEffectInstance(AbloomModEffects.FREEZE, 200));
            helper.assertTrue(IceStoneAbilityHandler.tryUseFrostBeam(player), "start beam");
            NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, cancel);
            try { tickBeam(player, target, 20); }
            finally { NeoForge.EVENT_BUS.unregister(cancel); }
            helper.assertValueEqual(points(player), 0, "cancelled frozen hit");
            target.getAttribute(Attributes.MAX_ABSORPTION).setBaseValue(100);
            target.setAbsorptionAmount(100);
            tickBeam(player, target, 20);
            helper.assertValueEqual(points(player), 0, "fully absorbed frozen hit");
            target.setAbsorptionAmount(0);
            tickBeam(player, target, 20);
            helper.assertValueEqual(points(player), 1, "beam hit on previously frozen target");
            WindStoneGameTests.setStone(player, Items.AIR);
            HANDLER.onPlayerTick(new PlayerTickEvent.Post(player));
            target.invulnerableTime = 0;
            ElementDamageHandler.dealElementDamage(target, ElementType.ICE, 1, 0, player, false);
            helper.assertValueEqual(points(player), 0, "stone removal resets and disables reward");
            helper.succeed();
        } finally { removePlayer(player); }
    }

    @GameTest(template = "empty", batch = "ice_stone")
    public static void beamDealsThreePulsesAppliesFreezeAndAddsNoRp(GameTestHelper helper) {
        ServerPlayer player = createPlayer(helper);
        try {
            Villager target = createTarget(helper);
            target.getAttribute(AbloomModAttributes.ICE_RESIST_MOD).setBaseValue(0.275);
            charge(player, target);
            helper.assertTrue(IceStoneAbilityHandler.tryUseFrostBeam(player), "full reserve starts beam");
            helper.assertValueEqual(points(player), 0, "paid immediately");
            tickBeam(player, target, 19);
            assertClose(helper, target.getHealth(), 1000, "first pulse is delayed");
            tickBeam(player, target, 41);
            assertClose(helper, 1000 - target.getHealth(), 39.6 * 0.8, "three resisted pulses");
            helper.assertLivingEntityHasMobEffect(target, Kots3Effects.DEEP_FREEZE, 0);
            helper.assertValueEqual(target.getEffect(Kots3Effects.DEEP_FREEZE).getDuration(), 100, "freeze duration");
            helper.assertValueEqual(ElementDamageHandler.getElementPoints(target, ElementType.ICE), 0, "no beam RP");
            helper.assertValueEqual(points(player), 0, "no self funding");
            tickBeam(player, target, 20);
            assertClose(helper, 1000 - target.getHealth(), 39.6 * 0.8, "no fourth pulse");
            helper.succeed();
        } finally { removePlayer(player); }
    }

    @GameTest(template = "empty", batch = "ice_stone")
    public static void deepFreezeReducesSpeedAndAllOutgoingDamageAndExpires(GameTestHelper helper) {
        ServerPlayer player = createPlayer(helper);
        try {
            Villager target = createTarget(helper);
            double speed = player.getAttributeValue(Attributes.MOVEMENT_SPEED);
            player.addEffect(new MobEffectInstance(Kots3Effects.DEEP_FREEZE, 100));
            assertClose(helper, player.getAttributeValue(Attributes.MOVEMENT_SPEED), speed * 0.25, "speed reduction");
            ElementDamageHandler.dealElementDamage(target, ElementType.FIRE, 10, 0, player, false);
            assertClose(helper, 1000 - target.getHealth(), 9, "outgoing elemental damage");
            player.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            target.invulnerableTime = 0;
            target.hurt(player.damageSources().playerAttack(player), 10);
            assertClose(helper, 1000 - target.getHealth(), 18, "outgoing ordinary damage");
            player.removeEffect(Kots3Effects.DEEP_FREEZE);
            assertClose(helper, player.getAttributeValue(Attributes.MOVEMENT_SPEED), speed, "speed restored");
            target.invulnerableTime = 0;
            ElementDamageHandler.dealElementDamage(target, ElementType.FIRE, 10, 0, player, false);
            assertClose(helper, 1000 - target.getHealth(), 28, "damage restored");
            helper.succeed();
        } finally { removePlayer(player); }
    }

    @GameTest(template = "empty", batch = "ice_stone")
    public static void wallsAndRangeExcludeTargets(GameTestHelper helper) {
        ServerPlayer player = createPlayer(helper);
        try {
            Villager target = createTarget(helper);
            helper.setBlock(new BlockPos(1, 2, 3), Blocks.STONE);
            helper.setBlock(new BlockPos(1, 3, 3), Blocks.STONE);
            charge(player, target);
            IceStoneAbilityHandler.tryUseFrostBeam(player);
            tickBeam(player, target, 60);
            assertClose(helper, target.getHealth(), 1000, "wall stops beam");
            helper.assertTrue(!target.hasEffect(Kots3Effects.DEEP_FREEZE), "blocked target is not frozen");
            helper.setBlock(new BlockPos(1, 2, 3), Blocks.AIR);
            helper.setBlock(new BlockPos(1, 3, 3), Blocks.AIR);
            target.setPos(helper.absoluteVec(new Vec3(1.5, 1, 11)));
            charge(player, target);
            IceStoneAbilityHandler.tryUseFrostBeam(player);
            tickBeam(player, target, 60);
            assertClose(helper, target.getHealth(), 1000, "out of range");
            helper.succeed();
        } finally { removePlayer(player); }
    }

    @GameTest(template = "empty", batch = "ice_stone")
    public static void powerLockAppliesExactlyOnceToBeamAndWeapon(GameTestHelper helper) {
        ServerPlayer player = createPlayer(helper);
        try {
            Villager target = createTarget(helper);
            PowerLock.apply(player, 200);
            charge(player, target);
            IceStoneAbilityHandler.tryUseFrostBeam(player);
            tickBeam(player, target, 60);
            assertClose(helper, 1000 - target.getHealth(), 39.6 * 1.075 * 0.25, "suppressed beam");
            target.invulnerableTime = 0;
            target.hurt(player.damageSources().playerAttack(player), 10);
            assertClose(helper, 1000 - target.getHealth(), 39.6 * 1.075 * 0.25 + 6 * 0.25, "suppressed physical spear stage");
            helper.succeed();
        } finally { removePlayer(player); }
    }

    @GameTest(template = "empty", batch = "ice_stone")
    public static void frozenBiomeModifiersCoexistWithOtherSourcesAndAreRemoved(GameTestHelper helper) {
        ServerPlayer player = createPlayer(helper);
        var chunk = helper.getLevel().getChunkAt(player.blockPosition());
        var original = helper.getLevel().getBiome(player.blockPosition());
        var sampler = helper.getLevel().getChunkSource().randomState().sampler();
        try {
            player.getAttribute(AbloomModAttributes.ICE_RES_SHRED).setBaseValue(0.1);
            player.getAttribute(AbloomModAttributes.RESONANCE_ACCUMULATION_BUILDUP).setBaseValue(0.3);
            player.getAttribute(AbloomModAttributes.RESONANCE_FREQUENCY_BONUS).setBaseValue(20);
            var frozen = helper.getLevel().holderOrThrow(Biomes.FROZEN_OCEAN);
            chunk.fillBiomesFromNoise((x, y, z, climate) -> frozen, sampler);
            for (int i = 0; i < 5; i++) HANDLER.onPlayerTick(new PlayerTickEvent.Post(player));
            assertClose(helper, player.getAttributeValue(AbloomModAttributes.ICE_RES_SHRED), 0.175, "additive shred");
            assertClose(helper, player.getAttributeValue(AbloomModAttributes.RESONANCE_ACCUMULATION_BUILDUP), 0.5, "frozen buildup");
            assertClose(helper, player.getAttributeValue(AbloomModAttributes.RESONANCE_FREQUENCY_BONUS), 120, "frozen frequency");
            var warm = helper.getLevel().holderOrThrow(Biomes.PLAINS);
            chunk.fillBiomesFromNoise((x, y, z, climate) -> warm, sampler);
            HANDLER.onPlayerTick(new PlayerTickEvent.Post(player));
            assertClose(helper, player.getAttributeValue(AbloomModAttributes.RESONANCE_ACCUMULATION_BUILDUP), 0.3, "warm buildup");
            WindStoneGameTests.setStone(player, Items.AIR);
            HANDLER.onPlayerTick(new PlayerTickEvent.Post(player));
            assertClose(helper, player.getAttributeValue(AbloomModAttributes.ICE_RES_SHRED), 0.1, "other shred remains");
            assertClose(helper, player.getAttributeValue(AbloomModAttributes.RESONANCE_FREQUENCY_BONUS), 20, "other frequency remains");
            helper.succeed();
        } finally {
            chunk.fillBiomesFromNoise((x, y, z, climate) -> original, sampler);
            removePlayer(player);
        }
    }

    @GameTest(template = "empty", batch = "ice_stone")
    public static void heldUseDoesNotRepeatEvenAfterAnInitialFailure(GameTestHelper helper) {
        ServerPlayer player = createPlayer(helper);
        try {
            Villager target = createTarget(helper);
            ItemStack spear = player.getMainHandItem();
            spear.use(player.level(), player, InteractionHand.MAIN_HAND);
            charge(player, target);
            for (int i = 0; i < 5; i++) spear.use(player.level(), player, InteractionHand.MAIN_HAND);
            helper.assertValueEqual(points(player), 3, "held failed press does not retry");
            player.stopUsingItem();
            spear.use(player.level(), player, InteractionHand.MAIN_HAND);
            helper.assertValueEqual(points(player), 0, "new press starts cast");
            charge(player, target);
            tickBeam(player, target, 60);
            spear.use(player.level(), player, InteractionHand.MAIN_HAND);
            helper.assertValueEqual(points(player), 3, "held successful press does not restart");
            helper.succeed();
        } finally { removePlayer(player); }
    }

    @GameTest(template = "empty", batch = "ice_stone")
    public static void reserveSurvivesRelogButCastStopsOnWeaponAndDimensionChanges(GameTestHelper helper) {
        ServerPlayer player = createPlayer(helper);
        try {
            Villager target = createTarget(helper);
            charge(player, target);
            HANDLER.onPlayerLogout(new PlayerEvent.PlayerLoggedOutEvent(player));
            HANDLER.onPlayerLogin(new PlayerEvent.PlayerLoggedInEvent(player));
            helper.assertValueEqual(points(player), 3, "reserve survives relog");
            IceStoneAbilityHandler.tryUseFrostBeam(player);
            player.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            tickBeam(player, target, 60);
            assertClose(helper, target.getHealth(), 1000, "weapon change cancels");
            player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Kots3Items.ICE_SPEAR.get()));
            charge(player, target);
            IceStoneAbilityHandler.tryUseFrostBeam(player);
            HANDLER.onDimensionChange(new PlayerEvent.PlayerChangedDimensionEvent(player, Level.NETHER, player.level().dimension()));
            tickBeam(player, target, 60);
            assertClose(helper, target.getHealth(), 1000, "dimension change cancels");
            helper.assertValueEqual(points(player), 0, "cancellation does not refund");
            charge(player, target);
            HANDLER.onPlayerDeath(new LivingDeathEvent(player, player.damageSources().generic()));
            helper.assertValueEqual(points(player), 0, "death resets reserve");
            helper.succeed();
        } finally { removePlayer(player); }
    }

    @GameTest(template = "empty", batch = "ice_stone")
    public static void equipmentRestoresOriginalArmorAndSpearCannotEnterContainers(GameTestHelper helper) {
        ServerPlayer player = createPlayer(helper);
        try {
            player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.DIAMOND_HELMET));
            EQUIPMENT.onPlayerTick(new PlayerTickEvent.Post(player));
            helper.assertTrue(player.getItemBySlot(EquipmentSlot.HEAD).is(Kots3Items.ICE_ARMOR_HELMET.get()), "ice armor granted");
            helper.assertTrue(ElementalStoneCuriosHandler.hasAnyActiveStone(player), "ice protects against curse");
            helper.assertTrue(!new Slot(new SimpleContainer(1), 0, 0, 0).mayPlace(player.getMainHandItem()), "bound spear");
            WindStoneGameTests.setStone(player, Kots3Items.EARTH_STONE.get());
            EQUIPMENT.onPlayerTick(new PlayerTickEvent.Post(player));
            WindStoneGameTests.setStone(player, Items.AIR);
            EQUIPMENT.onPlayerTick(new PlayerTickEvent.Post(player));
            helper.assertTrue(player.getItemBySlot(EquipmentSlot.HEAD).is(Items.DIAMOND_HELMET), "original armor restored across switch");
            helper.assertTrue(!player.getInventory().contains(new ItemStack(Kots3Items.ICE_SPEAR.get())), "all spears removed");
            helper.succeed();
        } finally { removePlayer(player); }
    }

    @GameTest(template = "empty", batch = "ice_stone")
    public static void statePayloadRoundTripsActivityAndPoints(GameTestHelper helper) {
        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
        try {
            for (SyncIceStatePayload payload : List.of(new SyncIceStatePayload(true, 3), new SyncIceStatePayload(false, 0))) {
                buffer.clear();
                SyncIceStatePayload.STREAM_CODEC.encode(buffer, payload);
                helper.assertValueEqual(SyncIceStatePayload.STREAM_CODEC.decode(buffer), payload, "payload round trip");
                helper.assertValueEqual(buffer.readableBytes(), 0, "all bytes consumed");
            }
            helper.succeed();
        } finally { buffer.release(); }
    }

    @GameTest(template = "empty", batch = "ice_stone")
    public static void syncSendsOnlyChangesAndClearsClientDataOnDeactivation(GameTestHelper helper) {
        ServerPlayer player = createPlayer(helper);
        try (var observer = new IceSyncObserver(player)) {
            HANDLER.onPlayerLogin(new PlayerEvent.PlayerLoggedInEvent(player));
            helper.assertValueEqual(observer.payloads, List.of(new SyncIceStatePayload(true, 0)), "initial sync");
            for (int i = 0; i < 10; i++) HANDLER.onPlayerTick(new PlayerTickEvent.Post(player));
            helper.assertValueEqual(observer.payloads.size(), 1, "unchanged state is not resent");
            charge(player, createTarget(helper));
            helper.assertValueEqual(player.getPersistentData().getInt(SyncIceStatePayload.CLIENT_TAG), 3, "client reserve");
            IceStoneAbilityHandler.tryUseFrostBeam(player);
            helper.assertValueEqual(observer.payloads.getLast(), new SyncIceStatePayload(true, 0), "payment sync");
            WindStoneGameTests.setStone(player, Items.AIR);
            HANDLER.onPlayerTick(new PlayerTickEvent.Post(player));
            helper.assertValueEqual(observer.payloads.getLast(), new SyncIceStatePayload(false, 0), "deactivation sync");
            helper.assertTrue(!player.getPersistentData().contains(SyncIceStatePayload.CLIENT_TAG), "client key removed");
            helper.succeed();
        } finally { removePlayer(player); }
    }

    @GameTest(template = "empty", batch = "ice_stone")
    public static void cancelledAndFullyAbsorbedBeamDamageDoNotFreeze(GameTestHelper helper) {
        ServerPlayer player = createPlayer(helper);
        Villager target = createTarget(helper);
        Consumer<LivingIncomingDamageEvent> cancel = event -> {
            if (event.getEntity() == target) event.setCanceled(true);
        };
        try {
            charge(player, target);
            IceStoneAbilityHandler.tryUseFrostBeam(player);
            NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, cancel);
            try { tickBeam(player, target, 20); }
            finally { NeoForge.EVENT_BUS.unregister(cancel); }
            helper.assertTrue(!target.hasEffect(Kots3Effects.DEEP_FREEZE), "cancelled pulse does not freeze");
            target.getAttribute(Attributes.MAX_ABSORPTION).setBaseValue(100);
            target.setAbsorptionAmount(100);
            tickBeam(player, target, 40);
            assertClose(helper, target.getHealth(), 1000, "absorption prevents health damage");
            helper.assertTrue(!target.hasEffect(Kots3Effects.DEEP_FREEZE), "absorbed pulse does not freeze");
            helper.assertValueEqual(points(player), 0, "cast price remains paid");
            helper.succeed();
        } finally { removePlayer(player); }
    }

    @GameTest(template = "empty", batch = "ice_stone")
    public static void criticalSpearAndSuppressedCriticalBeamUseAbloomMultipliers(GameTestHelper helper) {
        ServerPlayer player = createPlayer(helper);
        try {
            assertClose(helper, ElementalWeaponRegistry.getCritChance(player.getMainHandItem()), 0.14, "weapon crit chance");
            assertClose(helper, ElementalWeaponRegistry.getCritDamage(player.getMainHandItem()), 1.5, "weapon crit damage");
            player.getAttribute(AbloomModAttributes.CRIT_CHANCE).setBaseValue(
                    1.0 - ElementalWeaponRegistry.getCritChance(player.getMainHandItem()));
            Villager target = createTarget(helper);
            target.hurt(player.damageSources().playerAttack(player), 10);
            assertClose(helper, 1000 - target.getHealth(), 6 * 2.5, "critical first stage");
            target.setHealth(1000);
            target.getAttribute(AbloomModAttributes.ICE_RESIST_MOD).setBaseValue(0.275);
            PowerLock.apply(player, 200);
            charge(player, target);
            IceStoneAbilityHandler.tryUseFrostBeam(player);
            tickBeam(player, target, 60);
            assertClose(helper, 1000 - target.getHealth(), 39.6 * 0.8 * 2.5 * 0.25, "critical suppressed resisted beam");
            helper.succeed();
        } finally { removePlayer(player); }
    }

    @GameTest(template = "empty", batch = "ice_stone")
    public static void cloningPreservesReserveOnlyWithoutDeath(GameTestHelper helper) {
        ServerPlayer player = createPlayer(helper);
        ServerPlayer clone = createPlayer(helper);
        var keepInventory = helper.getLevel().getGameRules().getRule(GameRules.RULE_KEEPINVENTORY);
        boolean originalRule = keepInventory.get();
        try {
            charge(player, createTarget(helper));
            HANDLER.onPlayerClone(new PlayerEvent.Clone(clone, player, false));
            HANDLER.onPlayerTick(new PlayerTickEvent.Post(clone));
            helper.assertValueEqual(points(clone), 3, "nondeath clone preserves reserve");
            for (boolean keep : new boolean[]{false, true}) {
                keepInventory.set(keep, player.server);
                HANDLER.onPlayerClone(new PlayerEvent.Clone(clone, player, true));
                HANDLER.onPlayerTick(new PlayerTickEvent.Post(clone));
                helper.assertValueEqual(points(clone), 0, "death clone resets reserve with keepInventory=" + keep);
            }
            helper.assertValueEqual(points(player), 3, "clone does not mutate original state");
            helper.succeed();
        } finally {
            keepInventory.set(originalRule, player.server);
            removePlayer(player);
            removePlayer(clone);
        }
    }

    @GameTest(template = "empty", batch = "ice_stone")
    public static void alliesAndOwnedPetsAreExcludedFromBeamAndRewards(GameTestHelper helper) {
        ServerPlayer player = createPlayer(helper);
        var scoreboard = helper.getLevel().getScoreboard();
        var team = scoreboard.addPlayerTeam("ice_" + UUID.randomUUID().toString().substring(0, 8));
        try {
            Villager target = createTarget(helper);
            scoreboard.addPlayerToTeam(player.getScoreboardName(), team);
            scoreboard.addPlayerToTeam(target.getScoreboardName(), team);
            var pet = helper.spawn(EntityType.WOLF, new BlockPos(1, 1, 4));
            pet.setOwnerUUID(player.getUUID());
            pet.setNoAi(true);
            float petHealth = pet.getHealth();
            IceStoneAbilityHandler.onIceResonance(player, target);
            IceStoneAbilityHandler.onIceResonance(player, pet);
            helper.assertValueEqual(points(player), 0, "no allied rewards");
            charge(player, createTarget(helper));
            IceStoneAbilityHandler.tryUseFrostBeam(player);
            tickBeam(player, target, 60);
            assertClose(helper, target.getHealth(), 1000, "ally is unharmed");
            assertClose(helper, pet.getHealth(), petHealth, "pet is unharmed");
            helper.succeed();
        } finally {
            scoreboard.removePlayerTeam(team);
            removePlayer(player);
        }
    }

    @GameTest(template = "empty", batch = "ice_stone")
    public static void nestedDamageDoesNotInheritTheBeamContext(GameTestHelper helper) {
        ServerPlayer player = createPlayer(helper);
        Villager target = createTarget(helper);
        Villager nested = createTarget(helper);
        nested.setPos(helper.absoluteVec(new Vec3(5, 1, 5)));
        boolean[] observed = {false};
        Consumer<LivingDamageEvent.Pre> nestedDamage = event -> {
            if (event.getEntity() != target || !IceStoneAbilityHandler.isApplyingFrostBeam(target, player)) return;
            observed[0] = true;
            ElementDamageHandler.dealElementDamage(nested, ElementType.ICE, 10, 0, player, false);
            helper.assertTrue(IceStoneAbilityHandler.isApplyingFrostBeam(target, player), "outer context restored");
        };
        try {
            PowerLock.apply(player, 200);
            charge(player, target);
            IceStoneAbilityHandler.tryUseFrostBeam(player);
            NeoForge.EVENT_BUS.addListener(EventPriority.HIGHEST, nestedDamage);
            try { tickBeam(player, target, 20); }
            finally { NeoForge.EVENT_BUS.unregister(nestedDamage); }
            helper.assertTrue(observed[0], "nested damage actually ran");
            assertClose(helper, 1000 - nested.getHealth(), 10 * 1.075, "unrelated direct damage is not stone suppressed");
            helper.assertTrue(!nested.hasEffect(Kots3Effects.DEEP_FREEZE), "unrelated target is not frozen");
            helper.assertTrue(!IceStoneAbilityHandler.isApplyingFrostBeam(target, player), "context cleared after pulse");
            helper.succeed();
        } finally { removePlayer(player); }
    }

    @GameTest(template = "empty", batch = "ice_stone")
    public static void spearCannotBeTossedOrPlacedInFramesOrArmorStands(GameTestHelper helper) {
        ServerPlayer player = createPlayer(helper);
        try {
            var toss = new ItemTossEvent(new ItemEntity(player.level(), player.getX(), player.getY(), player.getZ(),
                    new ItemStack(Kots3Items.ICE_SPEAR.get())), player);
            EQUIPMENT.onItemToss(toss);
            helper.assertTrue(toss.isCanceled(), "spear toss cancelled");
            var frame = new ItemFrame(player.level(), helper.absolutePos(new BlockPos(2, 2, 2)), Direction.NORTH);
            var stand = new ArmorStand(EntityType.ARMOR_STAND, player.level());
            player.setItemSlot(EquipmentSlot.MAINHAND, ItemStack.EMPTY);
            player.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Kots3Items.ICE_SPEAR.get()));
            helper.assertTrue(player.getInventory().offhand.get(0).is(Kots3Items.ICE_SPEAR.get()),
                    "test spear is stored in offhand even when Better Combat masks it");
            for (var entity : List.of(frame, stand)) {
                var event = new PlayerInteractEvent.EntityInteract(player, InteractionHand.MAIN_HAND, entity);
                helper.assertTrue(event.getEntity() == player, "interaction uses the test player");
                EQUIPMENT.onEntityInteract(event);
                helper.assertTrue(event.isCanceled(), "offhand spear blocks transfer to " + entity.getType());
            }
            helper.succeed();
        } finally { removePlayer(player); }
    }

    @GameTest(template = "empty", batch = "ice_player_attack", timeoutTicks = 120, skyAccess = true)
    public static void realChargedAttacksUseThreeStagesAndTwelveBaseDamage(GameTestHelper helper) {
        var profile = new GameProfile(UUID.randomUUID(), "Kots-Ice-Attack");
        ServerPlayer player = new ServerPlayer(helper.getLevel().getServer(), helper.getLevel(), profile, ClientInformation.createDefault());
        player.connection = FakePlayerFactory.get(helper.getLevel(), profile).connection;
        player.setGameMode(GameType.SURVIVAL);
        Vec3 origin = helper.absoluteVec(new Vec3(1.5, 1.5, 1.5));
        player.setPos(origin);
        player.setNoGravity(true);
        WindStoneGameTests.setStone(player, Kots3Items.ICE_STONE.get());
        player.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(Kots3Items.ICE_SPEAR.get()));
        player.getAttribute(AbloomModAttributes.CRIT_CHANCE).setBaseValue(-1);
        helper.getLevel().addNewPlayer(player);
        Villager target = createTarget(helper);
        for (int tick = 1; tick <= 75; tick++) helper.runAtTickTime(tick, player::doTick);
        double[] expected = {7.2, 16.8, 29.7};
        for (int stage = 0; stage < 3; stage++) {
            final int hit = stage;
            helper.runAtTickTime(25 + stage * 25, () -> {
                try {
                    player.setPos(origin);
                    assertClose(helper, player.getAttributeValue(Attributes.ATTACK_DAMAGE), 12, "spear damage");
                    assertClose(helper, player.getAttributeValue(Attributes.ATTACK_SPEED), 1, "spear speed");
                    helper.assertTrue(player.getAttackStrengthScale(0.5F) > 0.99F, "fully charged attack");
                    player.attack(target);
                    assertClose(helper, 1000 - target.getHealth(), expected[hit], "charged stage " + (hit + 1));
                    if (hit == 2) helper.succeed();
                } catch (RuntimeException | Error failure) {
                    if (hit != 2) removePlayer(player);
                    throw failure;
                } finally { if (hit == 2) removePlayer(player); }
            });
        }
    }
}
