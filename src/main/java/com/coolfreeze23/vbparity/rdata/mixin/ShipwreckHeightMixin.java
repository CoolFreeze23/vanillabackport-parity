package com.coolfreeze23.vbparity.rdata.mixin;

import com.coolfreeze23.vbparity.rdata.ShipwreckHeightAccess;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.levelgen.structure.pieces.StructurePieceSerializationContext;
import net.minecraft.world.level.levelgen.structure.structures.ShipwreckPieces;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * DATA-S03: a shipwreck piece levels itself once, in the first chunk that places it, and every later chunk (also after
 * a reload, through the native {@code height_adjusted} tag) places it at that height. 1.21.1 re-levelled it in every
 * chunk it crosses (split hulls, a fresh beached {@code nextInt(3)} per chunk). Pieces from saves without the tag read
 * false and level once, as natively.
 */
@Mixin(ShipwreckPieces.ShipwreckPiece.class)
public abstract class ShipwreckHeightMixin implements ShipwreckHeightAccess {
    @Unique
    private boolean vbp$heightAdjusted;

    @Override
    public boolean vbp$heightAdjusted() {
        return this.vbp$heightAdjusted;
    }

    @Inject(method = "<init>(Lnet/minecraft/world/level/levelgen/structure/templatesystem/StructureTemplateManager;Lnet/minecraft/nbt/CompoundTag;)V", at = @At("TAIL"))
    private void vbp$load(StructureTemplateManager manager, CompoundTag tag, CallbackInfo ci) {
        this.vbp$heightAdjusted = tag.getBoolean("height_adjusted");
    }

    @Inject(method = "addAdditionalSaveData", at = @At("TAIL"))
    private void vbp$save(StructurePieceSerializationContext context, CompoundTag tag, CallbackInfo ci) {
        tag.putBoolean("height_adjusted", this.vbp$heightAdjusted);
    }

    @Inject(method = "adjustPositionHeight", at = @At("TAIL"))
    private void vbp$adjusted(int height, CallbackInfo ci) {
        this.vbp$heightAdjusted = true;
    }

    @WrapOperation(method = "postProcess", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/levelgen/structure/structures/ShipwreckPieces$ShipwreckPiece;isTooBigToFitInWorldGenRegion()Z"))
    private boolean vbp$keepHeight(ShipwreckPieces.ShipwreckPiece piece, Operation<Boolean> original) {
        // true takes the branch that places the piece at its stored templatePosition without levelling it again
        return original.call(piece) || (this.vbp$heightAdjusted && ParityConfig.on(ParityConfig.NATIVE_SHIPWRECK_HEIGHT));
    }
}
