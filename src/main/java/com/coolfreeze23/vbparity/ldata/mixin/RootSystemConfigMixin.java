package com.coolfreeze23.vbparity.ldata.mixin;

import com.coolfreeze23.vbparity.ldata.worldgen.NativeFeatureFields;
import com.mojang.serialization.Codec;
import net.minecraft.world.level.levelgen.feature.configurations.RootSystemConfiguration;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** DATA-F05: the native fields of this configuration ({@link NativeFeatureFields#rootSystem}). */
@Mixin(RootSystemConfiguration.class)
public abstract class RootSystemConfigMixin implements NativeFeatureFields.Holder {
    @Shadow
    @Final
    @Mutable
    public static Codec<RootSystemConfiguration> CODEC;

    @Unique
    private Object vbp$nativeFields;

    @Inject(method = "<clinit>", at = @At("TAIL"))
    private static void vbp$wrapCodec(CallbackInfo ci) {
        CODEC = NativeFeatureFields.rootSystem(CODEC);
    }

    @Override
    public Object vbp$nativeFields() {
        return this.vbp$nativeFields;
    }

    @Override
    public void vbp$setNativeFields(Object fields) {
        this.vbp$nativeFields = fields;
    }
}
