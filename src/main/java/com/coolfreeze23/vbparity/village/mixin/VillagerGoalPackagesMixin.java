package com.coolfreeze23.vbparity.village.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.village.NativeAcquirePoi;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.Optional;
import java.util.function.Predicate;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.PathfinderMob;
import net.minecraft.world.entity.ai.behavior.BehaviorControl;
import net.minecraft.world.entity.ai.behavior.VillagerGoalPackages;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** PAS-VB-02: native villagers acquire a HOME bed only when nobody sleeps in it ({@code validateBedPoi}). */
@Mixin(VillagerGoalPackages.class)
public abstract class VillagerGoalPackagesMixin {
    @WrapOperation(method = "getCorePackage", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/entity/ai/behavior/AcquirePoi;create(Ljava/util/function/Predicate;Lnet/minecraft/world/entity/ai/memory/MemoryModuleType;ZLjava/util/Optional;)Lnet/minecraft/world/entity/ai/behavior/BehaviorControl;",
        ordinal = 0))
    private static BehaviorControl<PathfinderMob> vbp$validBedsOnly(Predicate<Holder<PoiType>> pois, MemoryModuleType<GlobalPos> memory, boolean onlyIfAdult,
                                                                   Optional<Byte> event, Operation<BehaviorControl<PathfinderMob>> original) {
        // Read when the villager's brain is made (spawn, load, profession change).
        return ParityConfig.NATIVE_VILLAGER_BED_CLAIMS.get()
            ? NativeAcquirePoi.create(pois, memory, onlyIfAdult, event, NativeAcquirePoi::validateBedPoi)
            : original.call(pois, memory, onlyIfAdult, event);
    }
}
