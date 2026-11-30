package com.coolfreeze23.vbparity.animals.bee.mixin;

import com.blackgear.vanillabackport.common.registries.blocks.ModBlocks;
import com.coolfreeze23.vbparity.animals.bee.BeeForaging;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Bee;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.pathfinder.PathType;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * PAS-FA-03: hive/flower range 48. PAS-FA-04: native ValidateHiveGoal/ValidateFlowerGoal (built where native builds them).
 * PAS-FA-06: only the fire block itself is forbidden. PAS-FA-07: any rain sends bees home.
 * PAS-FA-09: a wither rose or open eyeblossom is used up and gives Wither 40 / Poison 25 instead of breeding.
 */
@Mixin(Bee.class)
public abstract class BeeForagingMixin extends Animal {
    protected BeeForagingMixin(EntityType<? extends Animal> type, Level level) {
        super(type, level);
    }

    @ModifyConstant(method = "isTooFarAway", constant = @Constant(intValue = 32))
    private int vbp$range(int range) {
        return BeeForaging.on() ? 48 : range;
    }

    @ModifyArg(
        method = "<init>",
        at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/animal/Bee;setPathfindingMalus(Lnet/minecraft/world/level/pathfinder/PathType;F)V", ordinal = 0),
        index = 0
    )
    private PathType vbp$fireMalus(PathType type) {
        return BeeForaging.on() ? PathType.DAMAGE_FIRE : type;
    }

    @WrapOperation(method = "wantsToEnterHive", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;isRaining()Z"))
    private boolean vbp$anyRain(Level level, Operation<Boolean> original) {
        com.coolfreeze23.vbparity.sweep.env.EnvSystem env = BeeForaging.on() ? com.coolfreeze23.vbparity.sweep.env.EnvRuntime.system(level) : null;
        if (env != null) {
            // Native Bee.wantsToEnterHive: gameplay/bees_stay_in_hive at the bee (night timeline, any rain or thunder).
            return env.getValue(com.coolfreeze23.vbparity.sweep.env.EnvAttributes.BEES_STAY_IN_HIVE, ((Bee) (Object) this).position());
        }
        return BeeForaging.on() ? BeeForaging.rainKeepsBeesIn(level) : original.call(level);
    }

    @Inject(method = "registerGoals", at = @At(value = "NEW", target = "net/minecraft/world/entity/animal/Bee$BeePollinateGoal"))
    private void vbp$validateGoals(CallbackInfo ci) {
        if (BeeForaging.on()) {
            Bee self = (Bee) (Object) this;
            this.goalSelector.addGoal(3, new BeeForaging.ValidateHiveGoal(self));
            this.goalSelector.addGoal(3, new BeeForaging.ValidateFlowerGoal(self));
        }
    }

    @Override
    public InteractionResult mobInteract(Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (ParityConfig.NATIVE_BEE_FLOWER_EFFECTS.get() && this.isFood(held)) {
            MobEffectInstance effect = null;
            if (held.is(Items.WITHER_ROSE)) {
                effect = new MobEffectInstance(MobEffects.WITHER, 40);
            } else if (held.is(ModBlocks.OPEN_EYEBLOSSOM.get().asItem())) {
                effect = new MobEffectInstance(MobEffects.POISON, 25);
            }
            if (effect != null) {
                this.usePlayerItem(player, hand, held);
                if (!this.level().isClientSide) {
                    this.addEffect(effect);
                }
                return InteractionResult.sidedSuccess(this.level().isClientSide);
            }
        }
        return super.mobInteract(player, hand);
    }
}
