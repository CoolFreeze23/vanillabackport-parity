package com.coolfreeze23.vbparity.rentity.mixin;

import com.coolfreeze23.vbparity.rentity.REntity;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import java.util.List;
import java.util.function.BiConsumer;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.tags.BlockTags;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.CompassItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Small native LivingEntity ports:
 * <ul>
 * <li>RES-ENT-L05: effect particles draw no random numbers on the server (native tickClient only).</li>
 * <li>RES-ENT-L06: the starting yaw is one nextFloat() of the entity's own random (1.21.1: Math.random), so later
 * entity-random draws (sensor start delays...) line up with native.</li>
 * <li>RES-ENT-L07: death poof particles start 10x their velocity back (client).</li>
 * <li>RES-ENT-L08: loaded without Health, a living entity takes its loaded max health.</li>
 * <li>RES-ENT-L09: dismounting from a removed vehicle, or one in a portal, searches the nearest free spot for a rider of
 * at most 4x4.</li>
 * <li>RES-ENT-L10: non-players tick their equipment's lodestone compasses (native EntityEquipment.tick).</li>
 * <li>RES-ENT-L11: broken equipment (damage at or above max) gives no attribute modifiers.</li>
 * </ul>
 */
@Mixin(LivingEntity.class)
public abstract class LivingEntityResidualMixin extends Entity {
    protected LivingEntityResidualMixin(EntityType<?> type, Level level) {
        super(type, level);
    }

    @WrapOperation(method = "tickEffects", at = @At(value = "INVOKE", target = "Ljava/util/List;isEmpty()Z"))
    private boolean vbp$noServerParticleDraws(List<ParticleOptions> particles, Operation<Boolean> original) {
        if (!this.level().isClientSide && REntity.on(ParityConfig.NATIVE_EFFECT_PARTICLE_RNG)) {
            return true;
        }
        return original.call(particles);
    }

    @Redirect(method = "<init>", at = @At(value = "INVOKE", target = "Ljava/lang/Math;random()D", ordinal = 2))
    private double vbp$yawFromEntityRandom() {
        return REntity.on(ParityConfig.NATIVE_PLAYER_FIXES) ? (double) this.random.nextFloat() : Math.random();
    }

    @WrapOperation(method = "makePoofParticles", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/Level;addParticle(Lnet/minecraft/core/particles/ParticleOptions;DDDDDD)V"))
    private void vbp$poofBack(Level level, ParticleOptions particle, double x, double y, double z, double xa, double ya, double za, Operation<Void> original) {
        if (REntity.on(ParityConfig.NATIVE_POOF_PARTICLES)) {
            original.call(level, particle, x - xa * 10.0, y - ya * 10.0, z - za * 10.0, xa, ya, za);
        } else {
            original.call(level, particle, x, y, z, xa, ya, za);
        }
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void vbp$healthDefaultsToMax(CompoundTag tag, CallbackInfo ci) {
        if (!tag.contains("Health", 99) && REntity.on(ParityConfig.NATIVE_PLAYER_FIXES)) {
            ((LivingEntity) (Object) this).setHealth(((LivingEntity) (Object) this).getMaxHealth());
        }
    }

    @WrapOperation(method = "dismountVehicle", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;dismountTo(DDD)V"))
    private void vbp$freeDismountSpot(LivingEntity self, double x, double y, double z, Operation<Void> original, @Local(argsOnly = true) Entity vehicle) {
        if (REntity.on(ParityConfig.NATIVE_DISMOUNT_FREE_POSITION) && !self.isRemoved()
            && (vehicle.isRemoved() || self.level().getBlockState(vehicle.blockPosition()).is(BlockTags.PORTALS))
            && self.getBbWidth() <= 4.0F && self.getBbHeight() <= 4.0F) {
            double halfHeight = self.getBbHeight() / 2.0;
            Vec3 center = new Vec3(x, y, z).add(0.0, halfHeight, 0.0);
            VoxelShape allowedCenters = Shapes.create(AABB.ofSize(center, self.getBbWidth(), self.getBbHeight(), self.getBbWidth()));
            Vec3 target = self.level().findFreePosition(self, allowedCenters, center, self.getBbWidth(), self.getBbHeight(), self.getBbWidth())
                .map(pos -> pos.add(0.0, -halfHeight, 0.0))
                .orElse(new Vec3(x, y, z));
            original.call(self, target.x, target.y, target.z);
            return;
        }
        original.call(self, x, y, z);
    }

    @Inject(method = "aiStep", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getDeltaMovement()Lnet/minecraft/world/phys/Vec3;", ordinal = 1))
    private void vbp$equipmentTick(CallbackInfo ci) {
        if (this.level().isClientSide || (Object) this instanceof Player || !REntity.on(ParityConfig.NATIVE_EQUIPMENT_TICK)) {
            return;
        }
        LivingEntity self = (LivingEntity) (Object) this;
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            ItemStack stack = self.getItemBySlot(slot);
            if (!stack.isEmpty() && stack.getItem() instanceof CompassItem) {
                stack.inventoryTick(this.level(), self, -1, slot == EquipmentSlot.MAINHAND);
            }
        }
    }

    @WrapWithCondition(method = "collectEquipmentChanges", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/item/ItemStack;forEachModifier(Lnet/minecraft/world/entity/EquipmentSlot;Ljava/util/function/BiConsumer;)V", ordinal = 1))
    private boolean vbp$brokenGivesNoModifiers(ItemStack stack, EquipmentSlot slot, BiConsumer<Holder<Attribute>, AttributeModifier> action) {
        return !(REntity.on(ParityConfig.NATIVE_EQUIP_LOCATION_EFFECTS) && stack.isDamageableItem() && stack.getDamageValue() >= stack.getMaxDamage());
    }
}
