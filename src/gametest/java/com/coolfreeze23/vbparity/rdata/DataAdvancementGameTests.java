package com.coolfreeze23.vbparity.rdata;

import com.coolfreeze23.vbparity.VBParity;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import net.minecraft.advancements.Advancement;
import net.minecraft.advancements.AdvancementHolder;
import net.minecraft.advancements.AdvancementRewards;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.advancements.Criterion;
import net.minecraft.advancements.CriterionTrigger;
import net.minecraft.advancements.CriterionTriggerInstance;
import net.minecraft.advancements.critereon.EntityPredicate;
import net.minecraft.advancements.critereon.SimpleCriterionTrigger;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.game.ClientboundUpdateAdvancementsPacket;
import net.minecraft.resources.RegistryOps;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.PlayerAdvancements;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.EffectCures;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** residual-datacode.md work items 4-6 and 14 (DATA-A01..A06, A08, A03): advancement code against native. */
@GameTestHolder(VBParity.MOD_ID)
@PrefixGameTestTemplate(false)
public class DataAdvancementGameTests {
    private static final String T = "misc_platform";

    private static JsonElement json(String text) {
        return JsonParser.parseString(text);
    }

    private static Criterion<?> criterion(ServerLevel level, String text) {
        return Criterion.CODEC.parse(RegistryOps.create(JsonOps.INSTANCE, level.registryAccess()), json(text)).getOrThrow();
    }

    /** One criterion listened to for a player: {@link #done()} tells whether the trigger matched since the last reset. */
    static final class Watch<T extends CriterionTriggerInstance> {
        final ServerPlayer player;
        final AdvancementHolder holder;

        @SuppressWarnings("unchecked")
        Watch(ServerPlayer player, String id, Criterion<?> criterion) {
            this.player = player;
            this.holder = Advancement.Builder.advancement().addCriterion("c", criterion).build(ResourceLocation.fromNamespaceAndPath("vbparity", "rdata_watch/" + id));
            Criterion<T> c = (Criterion<T>) criterion;
            c.trigger().addPlayerListener(player.getAdvancements(), new CriterionTrigger.Listener<>(c.triggerInstance(), this.holder, "c"));
        }

        boolean done() {
            return this.player.getAdvancements().getOrStartProgress(this.holder).isDone();
        }

        void reset() {
            this.player.getAdvancements().revoke(this.holder, "c");
        }
    }

    // ------------------------------------------------------------------ DATA-A01 stepping_on needs the ground

    /**
     * DATA-A01: a player in leather boots sinking in powder snow (not on the ground) does not match {@code stepping_on}
     * and does not get "Light as a Rabbit"; standing on the snow does. Switch off: the sinking player matches (1.21.1).
     */
    @GameTest(template = T)
    public static void rdata_stepping_on_needs_ground(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        RDataTestUtil.TestPlayer tp = RDataTestUtil.player(h, "rdata-a01");
        ServerPlayer player = tp.player();
        try {
            BlockPos snow = h.absolutePos(new BlockPos(1, 2, 1));
            level.setBlock(snow, Blocks.POWDER_SNOW.defaultBlockState(), 3);
            player.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.LEATHER_BOOTS));
            EntityPredicate predicate = EntityPredicate.CODEC.parse(RegistryOps.create(JsonOps.INSTANCE, level.registryAccess()),
                json("{\"stepping_on\":{\"block\":{\"blocks\":\"minecraft:powder_snow\"}}}")).getOrThrow();
            AdvancementHolder rabbit = level.getServer().getAdvancements().get(ResourceLocation.withDefaultNamespace("adventure/walk_on_powder_snow_with_leather_boots"));
            h.assertTrue(rabbit != null, "no Light as a Rabbit advancement");
            // sinking: inside the snow block, not on the ground
            player.teleportTo(snow.getX() + 0.5, snow.getY() + 0.5, snow.getZ() + 0.5);
            player.setOnGround(false);
            boolean sinkingOn = RDataTestUtil.withSwitch(ParityConfig.NATIVE_STEPPING_ON_GROUND, true, () -> predicate.matches(player, player));
            RDataTestUtil.withSwitch(ParityConfig.NATIVE_STEPPING_ON_GROUND, true, () -> CriteriaTriggers.LOCATION.trigger(player));
            h.assertFalse(sinkingOn, "native stepping_on matched a player sinking in powder snow");
            h.assertFalse(player.getAdvancements().getOrStartProgress(rabbit).isDone(), "Light as a Rabbit granted while sinking");
            boolean sinkingOff = RDataTestUtil.withSwitch(ParityConfig.NATIVE_STEPPING_ON_GROUND, false, () -> predicate.matches(player, player));
            h.assertTrue(sinkingOff, "1.21.1 did not match the sinking player (test not sensitive)");
            // standing on the snow block
            player.teleportTo(snow.getX() + 0.5, snow.getY() + 1.0, snow.getZ() + 0.5);
            player.setOnGround(true);
            h.assertTrue(RDataTestUtil.withSwitch(ParityConfig.NATIVE_STEPPING_ON_GROUND, true, () -> predicate.matches(player, player)), "standing on snow does not match");
            RDataTestUtil.withSwitch(ParityConfig.NATIVE_STEPPING_ON_GROUND, true, () -> CriteriaTriggers.LOCATION.trigger(player));
            h.assertTrue(player.getAdvancements().getOrStartProgress(rabbit).isDone(), "Light as a Rabbit not granted standing on the snow");
        } finally {
            tp.remove();
        }
        h.succeed();
    }

    // ------------------------------------------------------------------ DATA-A02 quiet grant everything

    private static List<ClientboundUpdateAdvancementsPacket> advancementPackets(List<Object> sent) {
        List<ClientboundUpdateAdvancementsPacket> out = new ArrayList<>();
        for (Object o : sent) {
            if (o instanceof ClientboundUpdateAdvancementsPacket p) {
                out.add(p);
            }
        }
        return out;
    }

    /** Packets that would make the client show a toast: not a reset, with a completed advancement whose display shows toasts. */
    private static int toastPackets(ServerLevel level, List<ClientboundUpdateAdvancementsPacket> packets) {
        int n = 0;
        for (ClientboundUpdateAdvancementsPacket p : packets) {
            if (p.shouldReset()) {
                continue;
            }
            for (var e : p.getProgress().entrySet()) {
                AdvancementHolder holder = level.getServer().getAdvancements().get(e.getKey());
                if (holder != null && holder.value().display().map(d -> d.shouldShowToast()).orElse(false)) {
                    var progress = e.getValue();
                    progress.update(holder.value().requirements());
                    if (progress.isDone()) {
                        n++;
                        break;
                    }
                }
            }
        }
        return n;
    }

    /**
     * DATA-A02: {@code /advancement grant <player> everything} completes every advancement, and the progress reaches the
     * client in a reset packet (no toasts, as native's {@code showAdvancements=false}); with the switch off it arrives in a
     * normal update, which shows a toast for every completed advancement. Other grant modes are unchanged.
     */
    @GameTest(template = T, timeoutTicks = 400)
    public static void rdata_grant_everything_quiet(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        for (boolean on : new boolean[]{true, false}) {
            RDataTestUtil.TestPlayer tp = RDataTestUtil.player(h, on ? "rdata-a02-on" : "rdata-a02-off");
            ServerPlayer player = tp.player();
            try {
                player.getAdvancements().flushDirty(player);
                tp.drain();
                RDataTestUtil.withSwitch(ParityConfig.NATIVE_GRANT_EVERYTHING_QUIET, on, () -> {
                    try {
                        level.getServer().getCommands().getDispatcher().execute("advancement grant " + player.getGameProfile().getName() + " everything",
                            level.getServer().createCommandSourceStack().withSuppressedOutput());
                    } catch (com.mojang.brigadier.exceptions.CommandSyntaxException e) {
                        throw new IllegalStateException(e);
                    }
                });
                player.getAdvancements().flushDirty(player);
                List<ClientboundUpdateAdvancementsPacket> packets = advancementPackets(tp.drain());
                AdvancementHolder story = level.getServer().getAdvancements().get(ResourceLocation.withDefaultNamespace("story/mine_stone"));
                h.assertTrue(player.getAdvancements().getOrStartProgress(story).isDone(), "grant everything did not grant");
                h.assertFalse(packets.isEmpty(), "no advancement packet captured");
                int toasts = toastPackets(level, packets);
                VBParity.LOG.info("[rdata_grant_everything] switch {}: {} packets, {} with toasts, resets {}", on, packets.size(), toasts,
                    packets.stream().filter(ClientboundUpdateAdvancementsPacket::shouldReset).count());
                if (on) {
                    h.assertTrue(toasts == 0, "native grant everything sent " + toasts + " toast packets");
                    h.assertTrue(packets.stream().anyMatch(p -> p.shouldReset() && p.getProgress().containsKey(story.id())), "the grant's progress was not sent");
                } else {
                    h.assertTrue(toasts > 0, "1.21.1 sent no toast packet (test not sensitive)");
                }
            } finally {
                tp.remove();
            }
        }
        // another mode keeps its toasts
        RDataTestUtil.TestPlayer tp = RDataTestUtil.player(h, "rdata-a02-only");
        try {
            ServerPlayer player = tp.player();
            player.getAdvancements().flushDirty(player);
            tp.drain();
            RDataTestUtil.withSwitch(ParityConfig.NATIVE_GRANT_EVERYTHING_QUIET, true, () -> {
                try {
                    level.getServer().getCommands().getDispatcher().execute("advancement grant " + player.getGameProfile().getName() + " only minecraft:story/mine_stone",
                        level.getServer().createCommandSourceStack().withSuppressedOutput());
                } catch (com.mojang.brigadier.exceptions.CommandSyntaxException e) {
                    throw new IllegalStateException(e);
                }
            });
            player.getAdvancements().flushDirty(player);
            h.assertTrue(toastPackets(level, advancementPackets(tp.drain())) == 1, "grant only lost its toast");
        } finally {
            tp.remove();
        }
        h.succeed();
    }

    // ------------------------------------------------------------------ DATA-A03 award order

    private record NativeKey(AdvancementHolder advancement, String criterion) {
    }

    /**
     * DATA-A03: a player's listeners for a trigger iterate in native order: that of a {@code HashMap} keyed by
     * (advancement, criterion), native {@code TriggerInstanceKey}. Switch off: 1.21.1's identity-hashed set.
     */
    @GameTest(template = T)
    @SuppressWarnings("unchecked")
    public static void rdata_award_order_native(GameTestHelper h) {
        RDataTestUtil.TestPlayer a = RDataTestUtil.withSwitch(ParityConfig.NATIVE_AWARD_ORDER, true, () -> RDataTestUtil.player(h, "rdata-a03-on"));
        RDataTestUtil.TestPlayer b = RDataTestUtil.withSwitch(ParityConfig.NATIVE_AWARD_ORDER, false, () -> RDataTestUtil.player(h, "rdata-a03-off"));
        try {
            Map<PlayerAdvancements, Set<CriterionTrigger.Listener<?>>> players = (Map<PlayerAdvancements, Set<CriterionTrigger.Listener<?>>>)
                RDataTestUtil.get(CriteriaTriggers.INVENTORY_CHANGED, SimpleCriterionTrigger.class, "players");
            Set<CriterionTrigger.Listener<?>> set = players.get(a.player().getAdvancements());
            h.assertTrue(set instanceof NativeOrderListenerSet, "listeners are kept in " + (set == null ? null : set.getClass()));
            h.assertTrue(set.size() > 20, "too few inventory_changed listeners: " + set.size());
            Map<NativeKey, CriterionTrigger.Listener<?>> nativeMap = new HashMap<>();
            for (CriterionTrigger.Listener<?> l : set) {
                nativeMap.put(new NativeKey(l.advancement(), l.criterion()), l);
            }
            List<CriterionTrigger.Listener<?>> order = new ArrayList<>(set);
            h.assertTrue(order.equals(new ArrayList<>(nativeMap.values())), "listener order is not native's");
            h.assertFalse(players.get(b.player().getAdvancements()) instanceof NativeOrderListenerSet, "switch off still used the native set");
        } finally {
            a.remove();
            b.remove();
        }
        h.succeed();
    }

    // ------------------------------------------------------------------ DATA-A04 inventory slot count

    /** DATA-A04: an empty player inventory counts 43 empty slots (body and saddle), 41 with the switch off. */
    @GameTest(template = T)
    public static void rdata_inventory_changed_43_slots(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        RDataTestUtil.TestPlayer tp = RDataTestUtil.player(h, "rdata-a04");
        try {
            ServerPlayer player = tp.player();
            player.getInventory().clearContent();
            Watch<?> native43 = new Watch<>(player, "a04_43", criterion(level, "{\"trigger\":\"minecraft:inventory_changed\",\"conditions\":{\"slots\":{\"empty\":43}}}"));
            Watch<?> old41 = new Watch<>(player, "a04_41", criterion(level, "{\"trigger\":\"minecraft:inventory_changed\",\"conditions\":{\"slots\":{\"empty\":41}}}"));
            RDataTestUtil.withSwitch(ParityConfig.NATIVE_INVENTORY_SLOT_COUNT, true, () -> CriteriaTriggers.INVENTORY_CHANGED.trigger(player, player.getInventory(), ItemStack.EMPTY));
            h.assertTrue(native43.done() && !old41.done(), "native: empty=43 " + native43.done() + ", empty=41 " + old41.done());
            native43.reset();
            RDataTestUtil.withSwitch(ParityConfig.NATIVE_INVENTORY_SLOT_COUNT, false, () -> CriteriaTriggers.INVENTORY_CHANGED.trigger(player, player.getInventory(), ItemStack.EMPTY));
            h.assertTrue(!native43.done() && old41.done(), "switch off: empty=43 " + native43.done() + ", empty=41 " + old41.done());
        } finally {
            tp.remove();
        }
        h.succeed();
    }

    // ------------------------------------------------------------------ DATA-A05 fall_after_explosion

    /**
     * DATA-A05: {@code fall_after_explosion} fires only after an explosion hit (not after a mace smash, which only moves
     * the impulse point), once per explosion (the next fall start consumes it), and the point is saved as
     * {@code last_explosion_impact_pos}. Switch off: the mace point fires and a second fall fires again.
     */
    @GameTest(template = T)
    public static void rdata_fall_after_explosion_native(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        for (boolean on : new boolean[]{true, false}) {
            RDataTestUtil.TestPlayer tp = RDataTestUtil.player(h, on ? "rdata-a05-on" : "rdata-a05-off");
            ServerPlayer player = tp.player();
            try {
                Watch<?> watch = new Watch<>(player, "a05_" + on, criterion(level, "{\"trigger\":\"minecraft:fall_after_explosion\",\"conditions\":{}}"));
                Vec3 below = player.position().add(0.0, -1.0, 0.0);
                RDataTestUtil.withSwitch(ParityConfig.NATIVE_EXPLOSION_FALL_TRIGGER, on, () -> {
                    // a mace smash: impulse point only
                    player.currentImpulseImpactPos = below;
                    player.fallDistance = 1.0F;
                    player.trackStartFallingPosition();
                });
                h.assertTrue(watch.done() != on, (on ? "native" : "1.21.1") + ": mace point fired " + watch.done());
                watch.reset();
                player.resetFallDistance();
                RDataTestUtil.withSwitch(ParityConfig.NATIVE_EXPLOSION_FALL_TRIGGER, on, () -> {
                    player.onExplosionHit(null);
                    player.fallDistance = 1.0F;
                    player.trackStartFallingPosition();
                });
                h.assertTrue(watch.done(), "explosion fall did not fire");
                watch.reset();
                player.resetFallDistance();
                RDataTestUtil.withSwitch(ParityConfig.NATIVE_EXPLOSION_FALL_TRIGGER, on, () -> {
                    player.fallDistance = 1.0F;
                    player.trackStartFallingPosition();
                });
                h.assertTrue(watch.done() != on, (on ? "native" : "1.21.1") + ": second fall fired " + watch.done());
                if (on) {
                    player.onExplosionHit(null);
                    CompoundTag tag = new CompoundTag();
                    player.addAdditionalSaveData(tag);
                    h.assertTrue(tag.contains("last_explosion_impact_pos"), "last_explosion_impact_pos not saved");
                    RDataTestUtil.TestPlayer other = RDataTestUtil.player(h, "rdata-a05-load");
                    try {
                        other.player().readAdditionalSaveData(tag);
                        h.assertTrue(((ExplosionImpactAccess) other.player()).vbp$explosionImpactPos() != null, "last_explosion_impact_pos not read");
                    } finally {
                        other.remove();
                    }
                }
            } finally {
                tp.remove();
            }
        }
        h.succeed();
    }

    // ------------------------------------------------------------------ DATA-A06 reward luck

    /** DATA-A06: reward loot is rolled with luck 0 (table: 0 rolls + 1 bonus roll of stone); switch off: luck 10 gives 10 stone. */
    @GameTest(template = T)
    public static void rdata_reward_loot_without_luck(GameTestHelper h) {
        RDataTestUtil.TestPlayer tp = RDataTestUtil.player(h, "rdata-a06");
        try {
            ServerPlayer player = tp.player();
            player.addEffect(new MobEffectInstance(MobEffects.LUCK, 400, 9));
            h.assertTrue(player.getLuck() >= 10.0F, "luck " + player.getLuck());
            AdvancementRewards rewards = new AdvancementRewards(0, List.of(ResourceKey.create(Registries.LOOT_TABLE,
                ResourceLocation.fromNamespaceAndPath("vbparity", "rdata_luck"))), List.of(), Optional.empty());
            player.getInventory().clearContent();
            RDataTestUtil.withSwitch(ParityConfig.NATIVE_REWARD_LUCK, true, () -> rewards.grant(player));
            int on = player.getInventory().countItem(Items.STONE);
            player.getInventory().clearContent();
            RDataTestUtil.withSwitch(ParityConfig.NATIVE_REWARD_LUCK, false, () -> rewards.grant(player));
            int off = player.getInventory().countItem(Items.STONE);
            h.assertTrue(on == 0 && off == 10, "stone: native " + on + " (expected 0), 1.21.1 " + off + " (expected 10)");
        } finally {
            tp.remove();
        }
        h.succeed();
    }

    // ------------------------------------------------------------------ DATA-A08 effects_changed batch

    /**
     * DATA-A08: removing all effects (also by milk) fires {@code effects_changed} once, after the effects are gone, so a
     * criterion requiring speed does not match; switch off: the first per-effect trigger still sees speed.
     */
    @GameTest(template = T)
    public static void rdata_effects_changed_once_per_batch(GameTestHelper h) {
        ServerLevel level = h.getLevel();
        RDataTestUtil.TestPlayer tp = RDataTestUtil.player(h, "rdata-a08");
        try {
            ServerPlayer player = tp.player();
            String withSpeed = "{\"trigger\":\"minecraft:effects_changed\",\"conditions\":{\"effects\":{\"minecraft:speed\":{}}}}";
            for (String how : new String[]{"all", "milk"}) {
                for (boolean on : new boolean[]{true, false}) {
                    Watch<?> speed = new Watch<>(player, "a08_" + how + on, criterion(level, withSpeed));
                    Watch<?> any = new Watch<>(player, "a08_any_" + how + on, criterion(level, "{\"trigger\":\"minecraft:effects_changed\",\"conditions\":{}}"));
                    player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, 400));
                    player.addEffect(new MobEffectInstance(MobEffects.DIG_SPEED, 400));
                    speed.reset();
                    any.reset();
                    RDataTestUtil.withSwitch(ParityConfig.NATIVE_EFFECTS_CHANGED_BATCH, on, () -> {
                        if (how.equals("all")) {
                            player.removeAllEffects();
                        } else {
                            player.removeEffectsCuredBy(EffectCures.MILK);
                        }
                    });
                    h.assertTrue(player.getActiveEffects().isEmpty(), "effects left");
                    h.assertTrue(any.done(), how + ": effects_changed did not fire");
                    h.assertTrue(speed.done() != on, how + (on ? ": native matched an intermediate effect set" : ": 1.21.1 did not see the intermediate set"));
                }
            }
        } finally {
            tp.remove();
        }
        h.succeed();
    }
}
