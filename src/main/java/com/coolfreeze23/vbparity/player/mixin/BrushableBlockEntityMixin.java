package com.coolfreeze23.vbparity.player.mixin;

import com.coolfreeze23.vbparity.player.ArchaeologyLoot;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BrushableBlockEntity;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSet;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * VP-UI20 (native_player_fixes): brushing passes the brush as the loot TOOL, as the current game's archaeology loot does
 * (match_tool and enchanted-brush conditions work). The NeoForge attacker parameter in fishing is left alone.
 */
@Mixin(BrushableBlockEntity.class)
public abstract class BrushableBlockEntityMixin {
    @WrapOperation(method = "unpackLootTable", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/storage/loot/LootParams$Builder;create(Lnet/minecraft/world/level/storage/loot/parameters/LootContextParamSet;)Lnet/minecraft/world/level/storage/loot/LootParams;"))
    private LootParams vbp$brushTool(LootParams.Builder builder, LootContextParamSet set, Operation<LootParams> original, @Local(argsOnly = true) Player player) {
        if (!ParityConfig.NATIVE_PLAYER_FIXES.get()) {
            return original.call(builder, set);
        }
        builder.withParameter(LootContextParams.TOOL, player.getUseItem());
        return original.call(builder, ArchaeologyLoot.ARCHAEOLOGY_WITH_TOOL);
    }
}
