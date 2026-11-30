package com.coolfreeze23.vbparity.engine.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Predicate;
import javax.annotation.Nullable;
import net.minecraft.util.AbortableIterationConsumer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.EnderDragonPart;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.level.entity.LevelEntityGetter;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.entity.PartEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * ENG-C06: native Level.getEntities and dragon parts.
 * <ul>
 * <li>Untyped: a dragon's parts are left out when the dragon itself is the excluded entity.</li>
 * <li>Typed: a dragon's parts follow the dragon right after it is found (no box test of their own, same type test,
 * selector and limit), instead of being added at the end by their own boxes. Other mods' part entities keep NeoForge's
 * trailing pass.</li>
 * </ul>
 */
@Mixin(Level.class)
public abstract class LevelDragonPartsMixin {
    @ModifyExpressionValue(method = "getEntities(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;)Ljava/util/List;",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;getPartEntities()Ljava/util/Collection;"), remap = false)
    private Collection<PartEntity<?>> vbp$notTheExcludedDragonsParts(Collection<PartEntity<?>> parts, @Local(argsOnly = true) @Nullable Entity except) {
        if (parts.isEmpty() || except == null || !ParityConfig.on(ParityConfig.NATIVE_DRAGON_PART_LOOKUPS)) {
            return parts;
        }
        List<PartEntity<?>> kept = new ArrayList<>(parts.size());
        for (PartEntity<?> part : parts) {
            if (!(part instanceof EnderDragonPart dragonPart) || dragonPart.parentMob != except) {
                kept.add(part);
            }
        }
        return kept;
    }

    @ModifyExpressionValue(method = "getEntities(Lnet/minecraft/world/level/entity/EntityTypeTest;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;Ljava/util/List;I)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;getPartEntities()Ljava/util/Collection;"), remap = false)
    private Collection<PartEntity<?>> vbp$dragonPartsFollowDragon(Collection<PartEntity<?>> parts) {
        if (parts.isEmpty() || !ParityConfig.on(ParityConfig.NATIVE_DRAGON_PART_LOOKUPS)) {
            return parts;
        }
        List<PartEntity<?>> kept = new ArrayList<>(parts.size());
        for (PartEntity<?> part : parts) {
            if (!(part instanceof EnderDragonPart)) {
                kept.add(part);
            }
        }
        return kept;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    @WrapOperation(method = "getEntities(Lnet/minecraft/world/level/entity/EntityTypeTest;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;Ljava/util/List;I)V",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/entity/LevelEntityGetter;get(Lnet/minecraft/world/level/entity/EntityTypeTest;Lnet/minecraft/world/phys/AABB;Lnet/minecraft/util/AbortableIterationConsumer;)V"))
    private void vbp$partsAfterDragon(LevelEntityGetter getter, EntityTypeTest type, AABB bounds, AbortableIterationConsumer consumer, Operation<Void> original,
                                      @Local(argsOnly = true) Predicate selector, @Local(argsOnly = true) List output, @Local(argsOnly = true) int maxResults) {
        if (!ParityConfig.on(ParityConfig.NATIVE_DRAGON_PART_LOOKUPS)) {
            original.call(getter, type, bounds, consumer);
            return;
        }
        AbortableIterationConsumer wrapped = entity -> {
            AbortableIterationConsumer.Continuation result = consumer.accept(entity);
            if (result == AbortableIterationConsumer.Continuation.CONTINUE && entity instanceof EnderDragon dragon) {
                for (EnderDragonPart part : dragon.getSubEntities()) {
                    Object cast = type.tryCast(part);
                    if (cast != null && selector.test(cast)) {
                        output.add(cast);
                        if (output.size() >= maxResults) {
                            return AbortableIterationConsumer.Continuation.ABORT;
                        }
                    }
                }
            }
            return result;
        };
        original.call(getter, type, bounds, wrapped);
    }
}
