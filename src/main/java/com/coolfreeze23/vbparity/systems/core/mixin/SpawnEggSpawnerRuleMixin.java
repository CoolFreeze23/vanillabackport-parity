package com.coolfreeze23.vbparity.systems.core.mixin;

import com.coolfreeze23.vbparity.systems.core.NativeRules;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.context.UseOnContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** SYS-10: with {@code spawner_blocks_work} off a spawn egg does not retype a spawner: "Spawner blocks are not enabled", FAIL. */
@Mixin(SpawnEggItem.class)
public abstract class SpawnEggSpawnerRuleMixin {
    @Inject(method = "useOn", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/Spawner;setEntityId(Lnet/minecraft/world/entity/EntityType;Lnet/minecraft/util/RandomSource;)V"),
        cancellable = true)
    private void vbp$spawnerBlocksWork(UseOnContext context, CallbackInfoReturnable<InteractionResult> cir) {
        if (!NativeRules.spawnerBlocksWork(context.getLevel())) {
            if (context.getPlayer() instanceof ServerPlayer player) {
                player.sendSystemMessage(Component.translatable("advMode.notEnabled.spawner"));
            }
            cir.setReturnValue(InteractionResult.FAIL);
        }
    }
}
