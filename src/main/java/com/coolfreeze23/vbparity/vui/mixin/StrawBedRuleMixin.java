package com.coolfreeze23.vbparity.vui.mixin;

import com.blackgear.vanillabackport.common.level.blocks.StrawBedBlock;
import com.coolfreeze23.vbparity.sweep.env.EnvBeds;
import com.coolfreeze23.vbparity.sweep.env.StrawBedRule;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.npc.Villager;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.phys.AABB;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 26.3 straw bed by {@code minecraft:gameplay/straw_bed_rule} (AbstractBedBlock.useWithoutItem / onStopSleeping) while
 * the environment-attribute system runs: the bed is destroyed on use where the rule says destroy_on_use (VB: where the
 * dimension's beds don't work), showing the rule's message; an occupied bed first kicks a sleeping villager out; leaving
 * it destroys it only where the rule says destroy_on_leave (VB: always). The sleep checks read the same rule
 * (EnvBeds.rule).
 */
@Mixin(StrawBedBlock.class)
public abstract class StrawBedRuleMixin {
    @WrapOperation(method = "useWithoutItem", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/dimension/DimensionType;bedWorks()Z"))
    private boolean vbp$destroyOnUse(DimensionType type, Operation<Boolean> original, @Local(argsOnly = true) Level level,
                                     @Local(argsOnly = true) BlockPos pos, @Local(argsOnly = true) Player player) {
        StrawBedRule rule = EnvBeds.strawRule(level, pos);
        if (rule == null) {
            return original.call(type);
        }
        if (rule.destroyOnUse()) {
            rule.errorMessage().ifPresent(message -> player.displayClientMessage(message, true));
            return false;
        }
        return true;
    }

    @WrapOperation(method = "useWithoutItem", at = @At(value = "INVOKE", ordinal = 0,
        target = "Lnet/minecraft/world/entity/player/Player;displayClientMessage(Lnet/minecraft/network/chat/Component;Z)V"))
    private void vbp$kickVillager(Player player, Component message, boolean overlay, Operation<Void> original,
                                  @Local(argsOnly = true) Level level, @Local(argsOnly = true) BlockPos pos) {
        if (EnvBeds.strawRule(level, pos) != null) {
            List<Villager> villagers = level.getEntitiesOfClass(Villager.class, new AABB(pos), LivingEntity::isSleeping);
            if (!villagers.isEmpty()) {
                villagers.get(0).stopSleeping();
                return;
            }
        }
        original.call(player, message, overlay);
    }

    @Inject(method = "onStopSleeping", at = @At("HEAD"), cancellable = true)
    private void vbp$destroyOnLeave(Level level, BlockPos pos, CallbackInfo ci) {
        StrawBedRule rule = EnvBeds.strawRule(level, pos);
        if (rule != null && !rule.destroyOnLeave()) {
            ci.cancel();
        }
    }
}
