package com.coolfreeze23.vbparity.sulfur.mixin;

import com.blackgear.vanillabackport.common.level.entities.mob.monster.sulfur_cube.SulfurCube;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.sulfur.SulfurLeash;
import net.minecraft.core.BlockPos;
import net.minecraft.core.dispenser.ShearsDispenseItemBehavior;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.IShearable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * AI-SLF-D1: native ShearsDispenseItemBehavior#tryShearEntity walks every entity in front of the dispenser and cuts its
 * leash connections before it may shear it, so a leashed block-holding sulfur cube loses its leash on the first pulse and
 * its block on the second. Always for sulfur cubes (VB content); for other entities behind native_dispenser_leash_shears.
 * Once the first shearable living entity comes up, the 1.21.1 loop runs unchanged and picks that same entity (both lists
 * come from the same section walk).
 */
@Mixin(ShearsDispenseItemBehavior.class)
public abstract class ShearsDispenseMixin {
    @Inject(method = "tryShearLivingEntity", at = @At("HEAD"), cancellable = true)
    private static void vbp$leashBeforeShearing(ServerLevel level, BlockPos pos, ItemStack stack, CallbackInfoReturnable<Boolean> cir) {
        boolean everyEntity = ParityConfig.NATIVE_DISPENSER_LEASH_SHEARS.get();
        for (Entity entity : level.getEntitiesOfClass(Entity.class, new AABB(pos), EntitySelector.NO_SPECTATORS)) {
            if ((everyEntity || entity instanceof SulfurCube) && SulfurLeash.shearOffAllLeashConnections(entity)) {
                cir.setReturnValue(true);
                return;
            }
            if (entity instanceof LivingEntity && entity instanceof IShearable shearable && shearable.isShearable(null, stack, level, pos)) {
                return;
            }
        }
    }
}
