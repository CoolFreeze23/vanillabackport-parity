package com.coolfreeze23.vbparity.vblocks.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.sugar.Local;
import java.util.Collections;
import java.util.List;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.items.VanillaInventoryCodeHooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/**
 * VBLK-E01: native HopperBlockEntity picks a container entity with entities.get(level.getRandom().nextInt(size)).
 * NeoForge shuffles the list with an unseeded random instead. The native pick goes first; the others follow in
 * their order, so an entity without an item handler (mods) still falls through to the next.
 */
@Mixin(VanillaInventoryCodeHooks.class)
public abstract class HopperEntityPickMixin {
    @Redirect(method = "getItemHandlerAt", at = @At(value = "INVOKE", target = "Ljava/util/Collections;shuffle(Ljava/util/List;)V"))
    private static void vbp$nativePick(List<?> list, @Local(argsOnly = true) Level level) {
        if (!ParityConfig.NATIVE_RNG_ORDER.get()) {
            Collections.shuffle(list);
            return;
        }
        int picked = level.random.nextInt(list.size());
        if (picked != 0) {
            Collections.rotate(list.subList(0, picked + 1), 1);
        }
    }
}
