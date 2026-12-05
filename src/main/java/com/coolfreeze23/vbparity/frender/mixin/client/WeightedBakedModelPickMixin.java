package com.coolfreeze23.vbparity.frender.mixin.client;

import com.coolfreeze23.vbparity.frender.model.NativeVariantPick;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.resources.model.WeightedBakedModel;
import net.minecraft.util.RandomSource;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/**
 * FIN-RENDER-02: weighted block-model variants (quads and NeoForge's per-variant render types) are picked with the
 * current game's {@code nextInt(totalWeight)}; the original {@code nextLong()} draw is not made, so the random sequence
 * handed on to the chosen model matches too.
 */
@Mixin(WeightedBakedModel.class)
public abstract class WeightedBakedModelPickMixin {
    @Shadow
    @Final
    private int totalWeight;

    @WrapOperation(
        method = {
            "getQuads(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/core/Direction;Lnet/minecraft/util/RandomSource;Lnet/neoforged/neoforge/client/model/data/ModelData;Lnet/minecraft/client/renderer/RenderType;)Ljava/util/List;",
            "getRenderTypes(Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/util/RandomSource;Lnet/neoforged/neoforge/client/model/data/ModelData;)Lnet/neoforged/neoforge/client/ChunkRenderTypeSet;"
        },
        at = @At(value = "INVOKE", target = "Lnet/minecraft/util/RandomSource;nextLong()J")
    )
    private long vbp$nativePick(RandomSource random, Operation<Long> original) {
        return NativeVariantPick.applies(this.totalWeight) ? NativeVariantPick.pick(random, this.totalWeight) : original.call(random);
    }
}
