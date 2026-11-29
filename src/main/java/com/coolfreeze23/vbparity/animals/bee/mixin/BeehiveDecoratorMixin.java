package com.coolfreeze23.vbparity.animals.bee.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import java.util.List;
import net.minecraft.Util;
import net.minecraft.world.level.levelgen.feature.treedecorators.BeehiveDecorator;
import net.minecraft.world.level.levelgen.feature.treedecorators.TreeDecorator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** PAS-FA-20: natural bee nests pick their side with the decorator's world-generation random, as native does. */
@Mixin(BeehiveDecorator.class)
public abstract class BeehiveDecoratorMixin {
    @WrapOperation(method = "place", at = @At(value = "INVOKE", target = "Ljava/util/Collections;shuffle(Ljava/util/List;)V"))
    private void vbp$seededShuffle(List<?> list, Operation<Void> original, @Local(argsOnly = true) TreeDecorator.Context context) {
        if (ParityConfig.NATIVE_WORLDGEN_NEST_SHUFFLE.get()) {
            Util.shuffle(list, context.random());
        } else {
            original.call(list);
        }
    }
}
