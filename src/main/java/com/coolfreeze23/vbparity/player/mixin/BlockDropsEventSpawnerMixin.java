package com.coolfreeze23.vbparity.player.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.block.SpawnerBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.event.level.BlockDropsEvent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * VP-HX10 (native_spawner_xp): the current game's SpawnerBlock pops its 15-43 XP without processBlockExperience, so
 * Silk Touch does not cancel it (NeoForge's MC-273642 fix routes it through the enchantments).
 */
@Mixin(value = BlockDropsEvent.class, remap = false)
public abstract class BlockDropsEventSpawnerMixin {
    @WrapOperation(method = "<init>", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/item/enchantment/EnchantmentHelper;processBlockExperience(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/item/ItemStack;I)I"))
    private int vbp$spawnerKeepsXp(ServerLevel level, ItemStack tool, int amount, Operation<Integer> original, @Local(argsOnly = true) BlockState state) {
        if (state.getBlock() instanceof SpawnerBlock && ParityConfig.NATIVE_SPAWNER_XP.get()) {
            return amount;
        }
        return original.call(level, tool, amount);
    }
}
