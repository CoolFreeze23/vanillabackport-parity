package com.coolfreeze23.vbparity.rdata.mixin;

import com.coolfreeze23.vbparity.rdata.NativeOrderListenerSet;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import java.util.Set;
import net.minecraft.advancements.critereon.SimpleCriterionTrigger;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * DATA-A03: a player's listener set for a trigger iterates in native order (see {@link NativeOrderListenerSet}), so
 * advancements completed by one event are awarded in the same order on every server start, as natively. The set is
 * made by the {@code computeIfAbsent} lambda of {@code addPlayerListener}.
 */
@Mixin(SimpleCriterionTrigger.class)
public abstract class SimpleCriterionTriggerOrderMixin {
    @ModifyReturnValue(method = "lambda$addPlayerListener$0(Lnet/minecraft/server/PlayerAdvancements;)Ljava/util/Set;", at = @At("RETURN"))
    private static Set<?> vbp$nativeOrder(Set<?> original) {
        return ParityConfig.on(ParityConfig.NATIVE_AWARD_ORDER) ? new NativeOrderListenerSet<>() : original;
    }
}
