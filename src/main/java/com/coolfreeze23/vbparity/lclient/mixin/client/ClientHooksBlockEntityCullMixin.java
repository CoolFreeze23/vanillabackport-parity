package com.coolfreeze23.vbparity.lclient.mixin.client;

import com.coolfreeze23.vbparity.lclient.LClient;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderDispatcher;
import net.minecraft.client.renderer.culling.Frustum;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.client.ClientHooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Native 26.2 LevelRenderer draws every block entity of a visible section (plus the global ones), like vanilla 1.21.1;
 * it has no per-block-entity frustum test. NeoForge adds one against the renderer's render bounding box (one block by
 * default), so a renderer that draws past that box (modded or resource-pack models) pops out when its box leaves the
 * screen (switch native_block_entity_renderers).
 */
@Mixin(value = ClientHooks.class, remap = false)
public abstract class ClientHooksBlockEntityCullMixin {
    @Inject(method = "isBlockEntityRendererVisible", at = @At("HEAD"), cancellable = true)
    private static void vbp$noBlockEntityCulling(BlockEntityRenderDispatcher dispatcher, BlockEntity blockEntity, Frustum frustum,
                                                 CallbackInfoReturnable<Boolean> cir) {
        if (LClient.blockEntityRenderers()) {
            cir.setReturnValue(dispatcher.getRenderer(blockEntity) != null);
        }
    }
}
