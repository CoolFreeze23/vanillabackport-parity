package com.coolfreeze23.vbparity.vblocks.mixin;

import com.coolfreeze23.vbparity.vblocks.BlockInteractLoot;
import com.google.common.collect.BiMap;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.function.Consumer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSet;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Native loot parameter sets 1.21.1 lacks or narrows.
 * VBLK-D01: minecraft:block_interact, unless another mod registered that id.
 * Trace E-NEW-7: native minecraft:vault also takes an optional tool (the inserted key). Optional parameters only widen
 * what a table may use, so this is always on; the key is passed only while native_block_details is on.
 */
@Mixin(LootContextParamSets.class)
public abstract class LootParamSetsMixin {
    @Shadow
    @Final
    private static BiMap<ResourceLocation, LootContextParamSet> REGISTRY;

    @WrapOperation(method = "<clinit>", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/storage/loot/parameters/LootContextParamSets;register(Ljava/lang/String;Ljava/util/function/Consumer;)Lnet/minecraft/world/level/storage/loot/parameters/LootContextParamSet;"))
    private static LootContextParamSet vbp$vaultTool(String name, Consumer<LootContextParamSet.Builder> builder, Operation<LootContextParamSet> original) {
        if ("vault".equals(name)) {
            return original.call(name, builder.andThen(b -> b.optional(LootContextParams.TOOL)));
        }
        return original.call(name, builder);
    }

    @Inject(method = "<clinit>", at = @At("TAIL"))
    private static void vbp$blockInteract(CallbackInfo ci) {
        LootContextParamSet existing = REGISTRY.get(BlockInteractLoot.PARAM_SET_ID);
        if (existing == null) {
            REGISTRY.put(BlockInteractLoot.PARAM_SET_ID, BlockInteractLoot.PARAM_SET);
            existing = BlockInteractLoot.PARAM_SET;
        }
        BlockInteractLoot.registered = existing;
    }
}
