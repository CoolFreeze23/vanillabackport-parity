package com.coolfreeze23.vbparity.rdata.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import java.util.Map;
import net.minecraft.Util;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.levelgen.feature.MonsterRoomFeature;
import net.neoforged.neoforge.registries.datamaps.builtin.MonsterRoomMob;
import net.neoforged.neoforge.registries.datamaps.builtin.NeoForgeDataMaps;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * DATA-F02: the dungeon spawner mob is {@code Util.getRandom(MOBS, random)} ({@code nextInt(4)} over skeleton, zombie,
 * zombie, spider), as natively, while NeoForge's {@code neoforge:monster_room_mobs} data map is still its default
 * (skeleton 100, zombie 200, spider 100). A pack or mod that edits the map keeps NeoForge's weighted draw.
 */
@Mixin(MonsterRoomFeature.class)
public abstract class MonsterRoomMobMixin {
    @Shadow
    @Final
    private static EntityType<?>[] MOBS;

    @Inject(method = "randomEntityId", at = @At("HEAD"), cancellable = true)
    private void vbp$nativeDraw(RandomSource random, CallbackInfoReturnable<EntityType<?>> cir) {
        if (ParityConfig.on(ParityConfig.NATIVE_DUNGEON_MOB_PICK) && vbp$defaultMap()) {
            cir.setReturnValue(Util.getRandom(MOBS, random));
        }
    }

    @Unique
    private static boolean vbp$defaultMap() {
        Map<ResourceKey<EntityType<?>>, MonsterRoomMob> map = BuiltInRegistries.ENTITY_TYPE.getDataMap(NeoForgeDataMaps.MONSTER_ROOM_MOBS);
        return map.size() == 3 && vbp$weight(map, EntityType.SKELETON) == 100 && vbp$weight(map, EntityType.ZOMBIE) == 200
            && vbp$weight(map, EntityType.SPIDER) == 100;
    }

    @Unique
    private static int vbp$weight(Map<ResourceKey<EntityType<?>>, MonsterRoomMob> map, EntityType<?> type) {
        MonsterRoomMob mob = map.get(BuiltInRegistries.ENTITY_TYPE.getResourceKey(type).orElseThrow());
        return mob == null ? -1 : mob.weight().asInt();
    }
}
