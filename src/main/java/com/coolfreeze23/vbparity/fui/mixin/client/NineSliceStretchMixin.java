package com.coolfreeze23.vbparity.fui.mixin.client;

import com.coolfreeze23.vbparity.fui.client.NineSliceStretch;
import com.coolfreeze23.vbparity.fui.client.StretchInner;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.mojang.serialization.MapCodec;
import net.minecraft.client.resources.metadata.gui.GuiSpriteScaling;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

/**
 * FIN-CLIENTUI-09: the native nine-slice field {@code stretch_inner} (optional, default false) is read from GUI sprite
 * metadata and kept on the record; GuiGraphicsStretchInnerMixin draws such sprites stretched.
 */
@Mixin(GuiSpriteScaling.NineSlice.class)
public abstract class NineSliceStretchMixin implements StretchInner {
    @Unique
    private boolean vbp$stretchInner;

    @ModifyExpressionValue(method = "<clinit>",
        at = @At(value = "INVOKE", target = "Lcom/mojang/serialization/MapCodec;validate(Ljava/util/function/Function;)Lcom/mojang/serialization/MapCodec;"))
    private static MapCodec<GuiSpriteScaling.NineSlice> vbp$stretchInnerField(MapCodec<GuiSpriteScaling.NineSlice> codec) {
        return NineSliceStretch.wrap(codec);
    }

    @Override
    public boolean vbp$stretchInner() {
        return this.vbp$stretchInner;
    }

    @Override
    public void vbp$setStretchInner(boolean stretch) {
        this.vbp$stretchInner = stretch;
    }
}
