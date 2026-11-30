package com.coolfreeze23.vbparity.sweep.mobs.mixin;

import com.coolfreeze23.vbparity.player.PotionNames;
import java.util.Objects;
import net.minecraft.world.item.alchemy.PotionContents;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * VP-ME07: the current game's PotionContents record has {@code custom_name} as a field, so two potions that differ only
 * by it are different components and do not stack. Here the name lives beside the 1.21.1 record (PotionNames), and the
 * record's equals and hashCode take it into account. Potions without a name compare exactly as before.
 */
@Mixin(PotionContents.class)
public abstract class PotionContentsNameEqualityMixin {
    @Inject(method = "equals", at = @At("HEAD"), cancellable = true)
    private void vbp$nameDiffers(Object other, CallbackInfoReturnable<Boolean> cir) {
        if (other instanceof PotionContents contents && other != (Object) this
            && !Objects.equals(PotionNames.name((PotionContents) (Object) this), PotionNames.name(contents))) {
            cir.setReturnValue(false);
        }
    }

    @Inject(method = "hashCode", at = @At("RETURN"), cancellable = true)
    private void vbp$nameHash(CallbackInfoReturnable<Integer> cir) {
        String name = PotionNames.name((PotionContents) (Object) this);
        if (name != null) {
            cir.setReturnValue(31 * cir.getReturnValueI() + name.hashCode());
        }
    }
}
