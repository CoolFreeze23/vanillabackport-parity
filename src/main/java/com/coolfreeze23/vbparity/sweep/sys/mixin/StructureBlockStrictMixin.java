package com.coolfreeze23.vbparity.sweep.sys.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.systems.time.NativeBlockPlacement;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.block.entity.StructureBlockEntity;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * SYS-32 structure-block {@code strict} (26.2 {@code StructureBlockEntity}): the flag is saved and loaded, and a load-mode
 * placement uses {@code setKnownShape(strict)} with flags {@code 2 | (strict ? 816 : 0)}, as {@code /place template} does
 * (SYS-23's native placement: removal side effects are not run, a strict placement also skips onPlace and shape updates).
 * The 1.21.1 structure block screen has no strict toggle (its packet has no such bit), so the flag is set with NBT.
 */
@Mixin(StructureBlockEntity.class)
public abstract class StructureBlockStrictMixin {
    @Unique
    private boolean vbp$strict;

    @Unique
    private static boolean vbp$on() {
        return ParityConfig.on(ParityConfig.NATIVE_STRUCTURE_BLOCK_STRICT);
    }

    @Inject(method = "loadAdditional", at = @At("TAIL"))
    private void vbp$loadStrict(CompoundTag tag, HolderLookup.Provider registries, CallbackInfo ci) {
        this.vbp$strict = tag.getBoolean("strict");
    }

    @Inject(method = "saveAdditional", at = @At("TAIL"))
    private void vbp$saveStrict(CompoundTag tag, HolderLookup.Provider registries, CallbackInfo ci) {
        if (vbp$on()) {
            tag.putBoolean("strict", this.vbp$strict);
        }
    }

    @WrapOperation(method = "placeStructure(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/level/levelgen/structure/templatesystem/StructureTemplate;)V",
        at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/levelgen/structure/templatesystem/StructureTemplate;placeInWorld(Lnet/minecraft/world/level/ServerLevelAccessor;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/levelgen/structure/templatesystem/StructurePlaceSettings;Lnet/minecraft/util/RandomSource;I)Z"))
    private boolean vbp$nativePlacement(StructureTemplate template, ServerLevelAccessor level, BlockPos offset, BlockPos pos,
                                        StructurePlaceSettings settings, RandomSource random, int flags, Operation<Boolean> original) {
        if (!vbp$on() || !NativeBlockPlacement.enabled()) {
            return original.call(template, level, offset, pos, settings, random, flags);
        }
        boolean strict = this.vbp$strict;
        settings.setKnownShape(strict);
        int nativeFlags = strict ? NativeBlockPlacement.STRICT_FLAGS : flags;
        return NativeBlockPlacement.callActive(strict, () -> original.call(template, level, offset, pos, settings, random, nativeFlags));
    }

}
