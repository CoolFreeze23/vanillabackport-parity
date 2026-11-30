package com.coolfreeze23.vbparity.rdata.mixin;

import com.coolfreeze23.vbparity.rdata.NativeJigsaw;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.mojang.datafixers.util.Either;
import com.mojang.serialization.Codec;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePiecesBuilder;
import net.minecraft.world.level.levelgen.structure.structures.JigsawStructure;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * DATA-S04 (1): {@code max_distance_from_center} also decodes the native object form; its vertical value is applied
 * while this structure's pieces are assembled (see {@code JigsawPlacementNativeMixin}). The int form is unchanged.
 */
@Mixin(JigsawStructure.class)
public abstract class JigsawStructureNativeMixin {
    /** The codec lambda's second {@code Codec.intRange} is {@code max_distance_from_center} (the first is {@code size}). */
    @ModifyExpressionValue(method = "lambda$static$10", at = @At(value = "INVOKE",
        target = "Lcom/mojang/serialization/Codec;intRange(II)Lcom/mojang/serialization/Codec;", ordinal = 1))
    private static Codec<Integer> vbp$objectForm(Codec<Integer> horizontal) {
        return NativeJigsaw.maxDistanceCodec(horizontal);
    }

    @Inject(method = "<init>(Lnet/minecraft/world/level/levelgen/structure/Structure$StructureSettings;Lnet/minecraft/core/Holder;Ljava/util/Optional;ILnet/minecraft/world/level/levelgen/heightproviders/HeightProvider;ZLjava/util/Optional;ILjava/util/List;Lnet/minecraft/world/level/levelgen/structure/pools/DimensionPadding;Lnet/minecraft/world/level/levelgen/structure/templatesystem/LiquidSettings;)V",
        at = @At("TAIL"))
    private void vbp$takeVertical(CallbackInfo ci) {
        Integer vertical = NativeJigsaw.DECODED_VERTICAL.get();
        NativeJigsaw.DECODED_VERTICAL.remove();
        if (vertical != null) {
            NativeJigsaw.VERTICAL.put(this, vertical);
        }
    }

    @ModifyReturnValue(method = "findGenerationPoint", at = @At("RETURN"))
    private Optional<Structure.GenerationStub> vbp$assembleWithVertical(Optional<Structure.GenerationStub> stub) {
        Integer vertical = NativeJigsaw.VERTICAL.get(this);
        if (vertical == null || stub.isEmpty() || stub.get().generator().left().isEmpty()) {
            return stub;
        }
        Consumer<StructurePiecesBuilder> pieces = stub.get().generator().left().get();
        Consumer<StructurePiecesBuilder> wrapped = builder -> {
            Integer previous = NativeJigsaw.ASSEMBLING_VERTICAL.get();
            NativeJigsaw.ASSEMBLING_VERTICAL.set(vertical);
            try {
                pieces.accept(builder);
            } finally {
                NativeJigsaw.ASSEMBLING_VERTICAL.set(previous);
            }
        };
        return Optional.of(new Structure.GenerationStub(stub.get().position(), Either.left(wrapped)));
    }
}
