package com.coolfreeze23.vbparity.frender.mixin.client;

import com.coolfreeze23.vbparity.frender.FRender;
import com.coolfreeze23.vbparity.frender.client.NativeSpriteMipmaps;
import com.coolfreeze23.vbparity.frender.texture.TextureMipmapSection;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import net.minecraft.client.renderer.texture.SpriteLoader;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.metadata.MetadataSectionSerializer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * FIN-RENDER-04: only the block atlas is stitched with mipmaps (NativeSpriteMipmaps.atlasMipLevel).
 * FIN-CLIENTUI-08: sprites keep the current game's mipmap fields of their .mcmeta (TextureMipmapSection); 1.21.1 only
 * copies the animation section onto a sprite.
 */
@Mixin(SpriteLoader.class)
public abstract class SpriteLoaderMipmapMixin {
    @Shadow
    @Final
    private ResourceLocation location;

    @ModifyVariable(method = "stitch", at = @At("HEAD"), argsOnly = true)
    private int vbp$nativeAtlasMipLevel(int mipLevel) {
        return NativeSpriteMipmaps.atlasMipLevel(this.location, mipLevel);
    }

    @ModifyVariable(
        method = "loadAndStitch(Lnet/minecraft/server/packs/resources/ResourceManager;Lnet/minecraft/resources/ResourceLocation;ILjava/util/concurrent/Executor;Ljava/util/Collection;)Ljava/util/concurrent/CompletableFuture;",
        at = @At("HEAD"), argsOnly = true
    )
    private Collection<MetadataSectionSerializer<?>> vbp$mipmapSection(Collection<MetadataSectionSerializer<?>> sections) {
        if (!FRender.mipmaps() || sections.contains(TextureMipmapSection.SERIALIZER)) {
            return sections;
        }
        List<MetadataSectionSerializer<?>> withMipmaps = new ArrayList<>(sections);
        withMipmaps.add(TextureMipmapSection.SERIALIZER);
        return withMipmaps;
    }
}
