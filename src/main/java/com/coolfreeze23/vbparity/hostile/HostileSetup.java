package com.coolfreeze23.vbparity.hostile;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.PackType;
import net.minecraft.server.packs.repository.Pack;
import net.minecraft.server.packs.repository.PackSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.SpawnPlacementType;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.LevelReader;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.AddPackFindersEvent;
import net.neoforged.neoforge.event.entity.EntityAttributeModificationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;

/** Mod-bus registrations for the hostile-mob parity work. */
@EventBusSubscriber(modid = "vbparity", bus = EventBusSubscriber.Bus.MOD)
public final class HostileSetup {
    private HostileSetup() {
    }

    /** HOS-S05: the current game's ghast has {@code flying_speed} 0.06 (added only if no other mod did). */
    @SubscribeEvent
    public static void onAttributes(EntityAttributeModificationEvent event) {
        if (!event.has(EntityType.GHAST, Attributes.FLYING_SPEED)) {
            event.add(EntityType.GHAST, Attributes.FLYING_SPEED, 0.06);
        }
    }

    /** HOS-I11: the advancement data for the current game's ominous banner, only while its switch is on. */
    @SubscribeEvent
    public static void onAddPackFinders(AddPackFindersEvent event) {
        if (event.getPackType() == PackType.SERVER_DATA && ParityConfig.nativeOminousBanner()) {
            event.addPackFinders(ResourceLocation.fromNamespaceAndPath("vbparity", "resourcepacks/native_ominous_banner"), PackType.SERVER_DATA,
                Component.literal("VanillaBackport Parity: native_ominous_banner"), PackSource.BUILT_IN, true, Pack.Position.TOP);
        }
    }

    /** On-ground placement while {@code native_hostile_spawn_placements} is on, else 1.21.1's "no restrictions". */
    private static final SpawnPlacementType GROUND_WHEN_NATIVE = new SpawnPlacementType() {
        private SpawnPlacementType current() {
            return ParityConfig.nativeSpawnPlacements() ? SpawnPlacementTypes.ON_GROUND : SpawnPlacementTypes.NO_RESTRICTIONS;
        }

        @Override
        public boolean isSpawnPositionOk(LevelReader level, BlockPos pos, @Nullable EntityType<?> type) {
            return this.current().isSpawnPositionOk(level, pos, type);
        }

        @Override
        public BlockPos adjustSpawnPosition(LevelReader level, BlockPos pos) {
            return this.current().adjustSpawnPosition(level, pos);
        }
    };

    /**
     * HOS-P15 (breeze part; the zoglin and warden are the undead slice's): the current game registers the breeze as
     * on-ground with {@code checkAnyLightMonsterSpawnRules} (1.21.1: none, so anywhere and always). Only datapack
     * natural spawns use it. Registered early so a mod that replaces it later wins.
     */
    @SubscribeEvent(priority = EventPriority.HIGH)
    public static void onSpawnPlacements(RegisterSpawnPlacementsEvent event) {
        event.register(EntityType.BREEZE, GROUND_WHEN_NATIVE, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
            (type, level, reason, pos, random) -> !ParityConfig.nativeSpawnPlacements()
                || Monster.checkAnyLightMonsterSpawnRules(type, level, reason, pos, random),
            RegisterSpawnPlacementsEvent.Operation.REPLACE);
    }
}
