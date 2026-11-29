package com.coolfreeze23.vbparity.player.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.core.Direction;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.FireworkRocketItem;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The current game's FireworkRocketItem.
 * <ul>
 *   <li>VP-UI03: using a rocket on a block while gliding passes, so the use falls through to the boost.</li>
 *   <li>VP-UI17: a dispensed rocket starts centred on the dispenser face (0.50001 along the facing), not feet-aligned.</li>
 * </ul>
 */
@Mixin(FireworkRocketItem.class)
public abstract class FireworkRocketItemPlayerMixin {
    @Inject(method = "useOn", at = @At("HEAD"), cancellable = true)
    private void vbp$glidingBoostsInstead(UseOnContext context, CallbackInfoReturnable<InteractionResult> cir) {
        Player player = context.getPlayer();
        if (player != null && player.isFallFlying() && ParityConfig.NATIVE_FIREWORK_GLIDING.get()) {
            cir.setReturnValue(InteractionResult.PASS);
        }
    }

    @Inject(method = "getEntityPokingOutOfBlockPos", at = @At("HEAD"), cancellable = true)
    private static void vbp$centredOnFace(BlockSource source, Direction direction, CallbackInfoReturnable<Vec3> cir) {
        if (ParityConfig.NATIVE_FIREWORK_DISPENSE.get()) {
            cir.setReturnValue(source.center().add(direction.getStepX() * 0.5000099999997474, direction.getStepY() * 0.5000099999997474,
                direction.getStepZ() * 0.5000099999997474));
        }
    }
}
