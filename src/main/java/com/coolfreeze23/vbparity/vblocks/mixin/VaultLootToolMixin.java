package com.coolfreeze23.vbparity.vblocks.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.vault.VaultConfig;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSet;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/** Trace E-NEW-7 (native_block_details): native vault loot gets the inserted key as its tool parameter. */
@Mixin(targets = "net.minecraft.world.level.block.entity.vault.VaultBlockEntity$Server")
public abstract class VaultLootToolMixin {
    @Unique
    private static final ThreadLocal<ItemStack> VBP$KEY = new ThreadLocal<>();

    @WrapOperation(method = "tryInsertKey", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/block/entity/vault/VaultBlockEntity$Server;resolveItemsToEject(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/level/block/entity/vault/VaultConfig;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/entity/player/Player;)Ljava/util/List;"))
    private static List<ItemStack> vbp$withKey(ServerLevel level, VaultConfig config, BlockPos pos, Player player, Operation<List<ItemStack>> original,
                                               @Local(argsOnly = true) ItemStack stack) {
        VBP$KEY.set(stack);
        try {
            return original.call(level, config, pos, player);
        } finally {
            VBP$KEY.remove();
        }
    }

    @WrapOperation(method = "resolveItemsToEject", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/storage/loot/LootParams$Builder;create(Lnet/minecraft/world/level/storage/loot/parameters/LootContextParamSet;)Lnet/minecraft/world/level/storage/loot/LootParams;"))
    private static LootParams vbp$toolParam(LootParams.Builder builder, LootContextParamSet set, Operation<LootParams> original) {
        ItemStack key = VBP$KEY.get();
        if (key != null && ParityConfig.NATIVE_BLOCK_DETAILS.get()) {
            builder.withParameter(LootContextParams.TOOL, key);
        }
        return original.call(builder, set);
    }
}
