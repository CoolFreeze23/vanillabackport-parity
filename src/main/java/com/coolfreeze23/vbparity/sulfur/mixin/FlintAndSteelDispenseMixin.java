package com.coolfreeze23.vbparity.sulfur.mixin;

import com.blackgear.vanillabackport.common.level.entities.mob.monster.sulfur_cube.SulfurCube;
import com.coolfreeze23.vbparity.sulfur.TntExplodes;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.dispenser.BlockSource;
import net.minecraft.core.dispenser.OptionalDispenseItemBehavior;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.DispenserBlock;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The flint and steel dispenser behaviour (DispenseItemBehavior$8 in 1.21.1, FlintAndSteelDispenseItemBehavior natively).
 * <ul>
 * <li>Native tryIgniteExplosiveEntities: a sulfur cube that can explode in front of the dispenser is primed first
 * (primeTime(false)), and the flint and steel takes 1 damage, instead of fire being placed.</li>
 * <li>SULFUR-15: with tnt_explodes off, native TntBlock.prime fails, so the TNT block stays and the dispense fails
 * (no damage, fail sound). 1.21.1 removed the block anyway.</li>
 * </ul>
 */
@Mixin(targets = "net.minecraft.core.dispenser.DispenseItemBehavior$8")
public abstract class FlintAndSteelDispenseMixin extends OptionalDispenseItemBehavior {
    @Inject(
        method = "execute(Lnet/minecraft/core/dispenser/BlockSource;Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/world/item/ItemStack;",
        at = @At("HEAD"),
        cancellable = true
    )
    private void vbp$igniteSulfurCube(BlockSource source, ItemStack stack, CallbackInfoReturnable<ItemStack> cir) {
        ServerLevel level = source.level();
        BlockPos target = source.pos().relative(source.state().getValue(DispenserBlock.FACING));
        List<SulfurCube> cubes = level.getEntitiesOfClass(SulfurCube.class, new AABB(target), SulfurCube::canExplode);
        if (!cubes.isEmpty()) {
            this.setSuccess(true);
            ((SulfurCubeInvoker) cubes.get(0)).vbp$primeTime(false);
            stack.hurtAndBreak(1, level, null, item -> {
            });
            cir.setReturnValue(stack);
        }
    }

    @WrapOperation(
        method = "execute(Lnet/minecraft/core/dispenser/BlockSource;Lnet/minecraft/world/item/ItemStack;)Lnet/minecraft/world/item/ItemStack;",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;removeBlock(Lnet/minecraft/core/BlockPos;Z)Z")
    )
    private boolean vbp$tntNotPrimed(ServerLevel level, BlockPos pos, boolean isMoving, Operation<Boolean> original) {
        if (TntExplodes.disabled(level)) {
            this.setSuccess(false);
            return false;
        }
        return original.call(level, pos, isMoving);
    }
}
