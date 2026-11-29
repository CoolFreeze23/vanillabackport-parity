package com.coolfreeze23.vbparity.undead.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.undead.UndeadParity;
import java.util.List;
import java.util.Optional;
import net.minecraft.world.entity.ai.behavior.OneShot;
import net.minecraft.world.entity.ai.behavior.declarative.BehaviorBuilder;
import net.minecraft.world.entity.ai.memory.MemoryModuleType;
import net.minecraft.world.entity.monster.hoglin.Hoglin;
import net.minecraft.world.entity.monster.piglin.AbstractPiglin;
import net.minecraft.world.entity.monster.piglin.Piglin;
import net.minecraft.world.entity.monster.piglin.StartHuntingHoglin;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * HOS-P04: 1.21.1 StartHuntingHoglin tests {@code tryGet(NEAREST_VISIBLE_ADULT_PIGLINS).map(anyHuntedRecently).isPresent()},
 * which is true whenever another adult piglin is visible, so piglin groups never start a hunt. Native uses
 * {@code filter(...)}: blocked only while a visible piglin has HUNTED_RECENTLY. The behaviour is the same builder with
 * that one test, reading the switch each time it runs (off = the 1.21.1 test). Built here rather than by targeting the
 * compiler-named lambda.
 */
@Mixin(StartHuntingHoglin.class)
public abstract class StartHuntingHoglinMixin {
    @Inject(method = "create", at = @At("HEAD"), cancellable = true)
    private static void vbp$nativeHunt(CallbackInfoReturnable<OneShot<Piglin>> cir) {
        cir.setReturnValue(BehaviorBuilder.create(
            i -> i.group(
                    i.present(MemoryModuleType.NEAREST_VISIBLE_HUNTABLE_HOGLIN),
                    i.absent(MemoryModuleType.ANGRY_AT),
                    i.absent(MemoryModuleType.HUNTED_RECENTLY),
                    i.registered(MemoryModuleType.NEAREST_VISIBLE_ADULT_PIGLINS)
                )
                .apply(i, (huntable, angryAt, huntedRecently, nearestPiglins) -> (level, body, time) -> {
                    if (!body.isBaby() && !vbp$blocked(i.tryGet(nearestPiglins))) {
                        Hoglin hoglin = i.get(huntable);
                        PiglinAiInvoker.vbp$setAngerTarget(body, hoglin);
                        PiglinAiInvoker.vbp$dontKillAnyMoreHoglinsForAWhile(body);
                        PiglinAiInvoker.vbp$broadcastAngerTarget(body, hoglin);
                        i.tryGet(nearestPiglins).ifPresent(list -> list.forEach(p -> PiglinAiInvoker.vbp$dontKillAnyMoreHoglinsForAWhile(p)));
                        return true;
                    }
                    return false;
                })
        ));
    }

    @Unique
    private static boolean vbp$blocked(Optional<List<AbstractPiglin>> piglins) {
        if (UndeadParity.on(ParityConfig.NATIVE_PIGLIN_GROUP_HUNTING)) {
            return piglins.filter(list -> list.stream().anyMatch(p -> vbp$huntedRecently(p))).isPresent();
        }
        return piglins.map(list -> list.stream().anyMatch(p -> vbp$huntedRecently(p))).isPresent();
    }

    @Unique
    private static boolean vbp$huntedRecently(AbstractPiglin piglin) {
        return piglin.getBrain().hasMemoryValue(MemoryModuleType.HUNTED_RECENTLY);
    }
}
