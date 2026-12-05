package com.coolfreeze23.vbparity.fdata.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.stats.Stat;
import net.minecraft.stats.StatFormatter;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

/** FIN-SERVER-17. Native StatFormatter.TIME writes minutes as " min" (1.21.1: " m", like the distance stats). */
@Mixin(Stat.class)
public abstract class StatTimeSuffixMixin {
    @Shadow
    @Final
    private StatFormatter formatter;

    @ModifyReturnValue(method = "format", at = @At("RETURN"))
    private String vbp$minutes(String text) {
        if (this.formatter == StatFormatter.TIME && text.endsWith(" m") && ParityConfig.on(ParityConfig.NATIVE_STAT_TIME_SUFFIX)) {
            return text.substring(0, text.length() - 2) + " min";
        }
        return text;
    }
}
