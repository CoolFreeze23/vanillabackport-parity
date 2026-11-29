package com.coolfreeze23.vbparity.hostile.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.List;
import java.util.function.Predicate;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.animal.AbstractGolem;
import net.minecraft.world.entity.monster.Shulker;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Shulkers as in the current game:
 * <ul>
 * <li>HOS-I04 ({@code native_shulker_peek_dimensions}): a floor shulker's dimensions (so its eye height) grow by
 * {@code 1 + peek} while it opens, refreshed on every peek change. The hitbox comes from {@code makeBoundingBox} and is
 * unchanged.</li>
 * <li>HOS-I05 ({@code native_shulker_scaled_bounds}): attachment tests and lid pushes use a box centred on the block
 * or the shulker, so scaled shulkers are not shifted toward +X/+Z.</li>
 * <li>HOS-I12 ({@code native_shulker_scaled_bounds}, client): the teleport slide is multiplied by the scale.</li>
 * </ul>
 */
@Mixin(Shulker.class)
public abstract class ShulkerMixin extends AbstractGolem {
    @Shadow
    private float currentPeekAmountO;
    @Shadow
    private float currentPeekAmount;

    protected ShulkerMixin(EntityType<? extends AbstractGolem> type, Level level) {
        super(type, level);
    }

    @Shadow
    public abstract Direction getAttachFace();

    @Shadow
    private boolean isPositionBlocked(BlockPos pos) {
        throw new AssertionError();
    }

    @Override
    public EntityDimensions getDefaultDimensions(Pose pose) {
        EntityDimensions dimensions = super.getDefaultDimensions(pose);
        if (this.getAttachFace() == Direction.DOWN && this.currentPeekAmount > 0.0F && ParityConfig.NATIVE_SHULKER_PEEK_DIMENSIONS.get()) {
            return dimensions.scale(1.0F, 1.0F + this.currentPeekAmount);
        }
        return dimensions;
    }

    @Inject(method = "onPeekAmountChange", at = @At(value = "INVOKE", shift = At.Shift.AFTER,
        target = "Lnet/minecraft/world/entity/monster/Shulker;reapplyPosition()V"))
    private void vbp$refreshDimensions(CallbackInfo ci) {
        if (ParityConfig.NATIVE_SHULKER_PEEK_DIMENSIONS.get()) {
            this.refreshDimensions();
        }
    }

    @Unique
    private static float vbp$physicalPeek(float amount) {
        return 0.5F - Mth.sin((0.5F + amount) * (float) Math.PI) * 0.5F;
    }

    /** Native {@code Shulker.getProgressDeltaAabb(size, direction, from, to, position)}. */
    @Unique
    private static AABB vbp$progressDeltaAabb(float size, Direction direction, float progressFrom, float progressTo, Vec3 position) {
        AABB boundsAtBottomCenter = new AABB(-size * 0.5, 0.0, -size * 0.5, size * 0.5, size, size * 0.5);
        double maxMovement = Math.max(progressFrom, progressTo);
        double minMovement = Math.min(progressFrom, progressTo);
        AABB aabb = boundsAtBottomCenter.expandTowards(
                direction.getStepX() * maxMovement * size, direction.getStepY() * maxMovement * size, direction.getStepZ() * maxMovement * size)
            .contract(
                -direction.getStepX() * (1.0 + minMovement) * size,
                -direction.getStepY() * (1.0 + minMovement) * size,
                -direction.getStepZ() * (1.0 + minMovement) * size);
        return aabb.move(position.x, position.y, position.z);
    }

    @Inject(method = "canStayAt", at = @At("HEAD"), cancellable = true)
    private void vbp$centredCanStayAt(BlockPos target, Direction face, CallbackInfoReturnable<Boolean> cir) {
        if (!ParityConfig.NATIVE_SHULKER_SCALED_BOUNDS.get()) {
            return;
        }
        if (this.isPositionBlocked(target)) {
            cir.setReturnValue(false);
            return;
        }
        Direction oppositeFace = face.getOpposite();
        if (!this.level().loadedAndEntityCanStandOnFace(target.relative(face), this, oppositeFace)) {
            cir.setReturnValue(false);
            return;
        }
        AABB fullyOpened = vbp$progressDeltaAabb(this.getScale(), oppositeFace, -1.0F, 1.0F, Vec3.atBottomCenterOf(target)).deflate(1.0E-6);
        cir.setReturnValue(this.level().noCollision(this, fullyOpened));
    }

    @WrapOperation(method = "onPeekAmountChange", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/Level;getEntities(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;)Ljava/util/List;"))
    private List<Entity> vbp$centredPushBox(Level level, Entity self, AABB box, Predicate<? super Entity> filter, Operation<List<Entity>> original) {
        if (ParityConfig.NATIVE_SHULKER_SCALED_BOUNDS.get()) {
            box = vbp$progressDeltaAabb(this.getScale(), this.getAttachFace().getOpposite(), vbp$physicalPeek(this.currentPeekAmountO),
                vbp$physicalPeek(this.currentPeekAmount), this.position());
        }
        return original.call(level, self, box, filter);
    }

    @ModifyVariable(method = "getRenderPosition", at = @At(value = "STORE", ordinal = 1), ordinal = 0)
    private double vbp$slideByScale(double slide) {
        return ParityConfig.NATIVE_SHULKER_SCALED_BOUNDS.get() ? slide * this.getScale() : slide;
    }
}
