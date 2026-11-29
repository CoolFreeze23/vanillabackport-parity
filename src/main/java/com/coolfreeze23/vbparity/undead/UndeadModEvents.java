package com.coolfreeze23.vbparity.undead;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.SpawnPlacementTypes;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.level.levelgen.Heightmap;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.entity.EntityAttributeModificationEvent;
import net.neoforged.neoforge.event.entity.RegisterSpawnPlacementsEvent;

/** Startup registrations of the native undead and piglin-family rules. */
@EventBusSubscriber(modid = "vbparity", bus = EventBusSubscriber.Bus.MOD)
public final class UndeadModEvents {
    private UndeadModEvents() {
    }

    /**
     * HOS-P02 / HOS-P03: native default FOLLOW_RANGE of the piglin brute is 12 and of the warden 24 (1.21.1: the mob
     * default 16). Path ranges and node budgets are fixed when a mob is built, so this is applied at startup.
     */
    @SubscribeEvent
    public static void onAttributes(EntityAttributeModificationEvent event) {
        if (!ParityConfig.on(ParityConfig.NATIVE_BRAIN_FOLLOW_RANGE)) {
            return;
        }
        event.add(EntityType.PIGLIN_BRUTE, Attributes.FOLLOW_RANGE, 12.0);
        event.add(EntityType.WARDEN, Attributes.FOLLOW_RANGE, 24.0);
    }

    /**
     * HOS-P15 (zoglin and warden; the breeze part is left to the breeze work): native SpawnPlacements registers the
     * zoglin ON_GROUND with checkAnyLightMonsterSpawnRules (1.21.1: none) and the warden with checkMonsterSpawnRules
     * (1.21.1: checkMobSpawnRules). Only datapack natural spawns use these. The rule reads the switch at use time; the
     * zoglin's placement type is fixed at startup. A mod that registers a zoglin placement later (normal priority)
     * still wins.
     */
    @SubscribeEvent(priority = EventPriority.HIGHEST)
    public static void onSpawnPlacements(RegisterSpawnPlacementsEvent event) {
        if (!ParityConfig.nativeSpawnPlacements()) {
            return;
        }
        event.register(EntityType.ZOGLIN, SpawnPlacementTypes.ON_GROUND, Heightmap.Types.MOTION_BLOCKING_NO_LEAVES,
            (type, level, reason, pos, random) -> !ParityConfig.nativeSpawnPlacements()
                || Monster.checkAnyLightMonsterSpawnRules(type, level, reason, pos, random),
            RegisterSpawnPlacementsEvent.Operation.REPLACE);
        event.register(EntityType.WARDEN,
            (type, level, reason, pos, random) -> ParityConfig.nativeSpawnPlacements()
                ? Monster.checkMonsterSpawnRules(type, level, reason, pos, random)
                : Mob.checkMobSpawnRules(type, level, reason, pos, random),
            RegisterSpawnPlacementsEvent.Operation.REPLACE);
    }
}
