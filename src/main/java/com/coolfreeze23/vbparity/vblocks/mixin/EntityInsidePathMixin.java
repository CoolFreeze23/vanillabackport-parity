package com.coolfreeze23.vbparity.vblocks.mixin;

import com.coolfreeze23.vbparity.vblocks.InsideBlockPath;
import com.coolfreeze23.vbparity.vblocks.InsideEffects;
import com.coolfreeze23.vbparity.vblocks.InsidePathEntity;
import com.coolfreeze23.vbparity.vblocks.VBlocks;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import it.unimi.dsi.fastutil.longs.LongOpenHashSet;
import it.unimi.dsi.fastutil.longs.LongSet;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.CrashReport;
import net.minecraft.CrashReportCategory;
import net.minecraft.ReportedException;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.entity.monster.Strider;
import net.minecraft.world.entity.monster.Vex;
import net.minecraft.world.entity.vehicle.AbstractMinecart;
import net.minecraft.world.entity.vehicle.Boat;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EndPortalBlock;
import net.minecraft.world.level.block.LavaCauldronBlock;
import net.minecraft.world.level.block.LayeredCauldronBlock;
import net.minecraft.world.level.block.PowderSnowBlock;
import net.minecraft.world.level.block.TripWireBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.level.material.Fluids;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * VBLK-X01: native 26.2 inside-block effects.
 * <ul>
 * <li>move() records each movement (start, end, requested delta) in movementThisTick (100 at most, the oldest two
 * merged) instead of checking blocks; its stepOn call and its fire / extinguish tail move into
 * applyEffectsFromBlocks, as native.</li>
 * <li>applyEffectsFromBlocks (called at native's points, see InsidePathEntity) walks the recorded path: each movement
 * axis by axis in Direction.axisStepOrder (BlockGetter.forEachBlockIntersectedBetween, 16 steps, then the end box),
 * blocks entered only when the swept box crosses their inside shape (end portal, tripwire, powder snow, cauldron
 * contents), vanilla water and lava entered through their fluid box. Fire, powder snow, cauldrons, water and lava
 * queue their effects in an {@link InsideEffects.Collector}, which applies them in native order after the walk; then
 * rain clears fire, the extinguish sound plays, and an unignited entity's fire ticks reset.</li>
 * <li>Direct 1.21.1 checkInsideBlocks() calls become native applyEffectsFromBlocks (boats twice; minecarts at their end
 * position, as native OldMinecartBehavior); Strider and Vex calls are dropped (native has them only in aiStep).</li>
 * </ul>
 */
@Mixin(Entity.class)
public abstract class EntityInsidePathMixin implements InsidePathEntity {
    @Shadow
    public double xo;
    @Shadow
    public double yo;
    @Shadow
    public double zo;
    @Shadow
    public boolean noPhysics;

    @Unique
    private final ArrayDeque<Vec3[]> vbp$movementThisTick = new ArrayDeque<>();
    @Unique
    private final List<Vec3[]> vbp$finalMovements = new ArrayList<>();
    @Unique
    private final InsideEffects.Collector vbp$collector = new InsideEffects.Collector();

    @Shadow
    public abstract Vec3 position();

    @Shadow
    public abstract AABB getBoundingBox();

    @Shadow
    public abstract Level level();

    @Shadow
    public abstract boolean isAlive();

    @Shadow
    public abstract boolean isRemoved();

    @Shadow
    public abstract boolean onGround();

    @Shadow
    public abstract BlockPos getOnPosLegacy();

    @Shadow
    public abstract boolean isOnFire();

    @Shadow
    public abstract int getTicksFrozen();

    @Shadow
    public abstract int getRemainingFireTicks();

    @Shadow
    public abstract void setRemainingFireTicks(int ticks);

    @Shadow
    protected abstract int getFireImmuneTicks();

    @Shadow
    protected abstract void playEntityOnFireExtinguishedSound();

    @Shadow
    protected abstract void onInsideBlock(BlockState state);

    @Shadow
    public abstract void fillCrashReportCategory(CrashReportCategory category);

    @Shadow
    private boolean isInRain() {
        throw new AssertionError();
    }

    // ---- recording in move() ----

    @WrapOperation(method = "move", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;collide(Lnet/minecraft/world/phys/Vec3;)Lnet/minecraft/world/phys/Vec3;"))
    private Vec3 vbp$recordMove(Entity self, Vec3 delta, Operation<Vec3> original) {
        Vec3 movement = original.call(self, delta);
        if (InsidePathEntity.on()) {
            double movementLength = movement.lengthSqr();
            if (movementLength > 1.0E-7 || delta.lengthSqr() - movementLength < 1.0E-7) {
                Vec3 from = this.position();
                this.vbp$addMovement(new Vec3[] {from, from.add(movement), delta});
            }
        }
        return movement;
    }

    @Unique
    private void vbp$addMovement(Vec3[] movement) {
        if (this.vbp$movementThisTick.size() >= 100) {
            Vec3[] first = this.vbp$movementThisTick.removeFirst();
            Vec3[] second = this.vbp$movementThisTick.removeFirst();
            this.vbp$movementThisTick.addFirst(new Vec3[] {first[0], second[1], null});
        }
        this.vbp$movementThisTick.add(movement);
    }

    /**
     * move()'s inside-block check (and any other tryCheckInsideBlocks caller) does nothing: the effects come from
     * applyEffectsFromBlocks. Cancelled in the callee so that other wrappers of the call in move (sulfur restitution) run.
     */
    @Inject(method = "tryCheckInsideBlocks", at = @At("HEAD"), cancellable = true)
    private void vbp$noCheckInMove(CallbackInfo ci) {
        if (InsidePathEntity.on()) {
            ci.cancel();
        }
    }

    @WrapWithCondition(method = "move", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/block/Block;stepOn(Lnet/minecraft/world/level/Level;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/block/state/BlockState;Lnet/minecraft/world/entity/Entity;)V"))
    private boolean vbp$noStepOnInMove(Block block, Level level, BlockPos pos, BlockState state, Entity entity) {
        return !InsidePathEntity.on();
    }

    @Inject(method = "move", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/Level;getBlockStatesIfLoaded(Lnet/minecraft/world/phys/AABB;)Ljava/util/stream/Stream;"), cancellable = true)
    private void vbp$noFireTailInMove(MoverType type, Vec3 pos, CallbackInfo ci) {
        if (InsidePathEntity.on()) {
            this.level().getProfiler().pop();
            ci.cancel();
        }
    }

    @Inject(method = "move", at = @At("RETURN"))
    private void vbp$minecartAfterMove(MoverType type, Vec3 pos, CallbackInfo ci) {
        // native AbstractMinecart.move (old behaviour): super.move, then applyEffectsFromBlocks at the end position
        if ((Object) this instanceof AbstractMinecart && InsidePathEntity.on()) {
            this.vbp$minecartApply();
        }
    }

    @Inject(method = "moveTo(DDDFF)V", at = @At("TAIL"))
    private void vbp$clearOnTeleport(double x, double y, double z, float yRot, float xRot, CallbackInfo ci) {
        this.vbp$movementThisTick.clear();
    }

    // ---- direct 1.21.1 calls ----

    @Inject(method = "checkInsideBlocks", at = @At("HEAD"), cancellable = true)
    private void vbp$direct(CallbackInfo ci) {
        if (!InsidePathEntity.on()) {
            return;
        }
        ci.cancel();
        Object self = this;
        if (self instanceof Strider || self instanceof Vex) {
            return;
        }
        if (self instanceof AbstractMinecart) {
            this.vbp$minecartApply();
            return;
        }
        if (self instanceof Boat) {
            // RES-ENT-P08: boats apply their two passes before tickBubbleColumn (rentity BoatInsideEffectsOrderMixin)
            return;
        }
        this.vbp$applyEffectsFromBlocks();
    }

    // ---- native API ----

    @Unique
    private void vbp$minecartApply() {
        this.vbp$applyEffectsFromBlocks(this.position(), this.position());
        this.vbp$movementThisTick.clear();
    }

    @Override
    public void vbp$applyEffectsFromBlocks() {
        this.vbp$finalMovements.clear();
        this.vbp$finalMovements.addAll(this.vbp$movementThisTick);
        this.vbp$movementThisTick.clear();
        Vec3 position = this.position();
        if (this.vbp$finalMovements.isEmpty()) {
            this.vbp$finalMovements.add(new Vec3[] {new Vec3(this.xo, this.yo, this.zo), position, null});
        } else {
            Vec3 last = this.vbp$finalMovements.get(this.vbp$finalMovements.size() - 1)[1];
            if (last.distanceToSqr(position) > 9.9999994E-11F) {
                this.vbp$finalMovements.add(new Vec3[] {last, position, null});
            }
        }
        this.vbp$apply(this.vbp$finalMovements);
    }

    @Override
    public void vbp$applyEffectsFromBlocksForLastMovements() {
        this.vbp$apply(this.vbp$finalMovements);
    }

    @Override
    public void vbp$applyEffectsFromBlocks(Vec3 from, Vec3 to) {
        List<Vec3[]> single = new ArrayList<>(1);
        single.add(new Vec3[] {from, to, null});
        this.vbp$apply(single);
    }

    @Override
    public void vbp$removeLatestMovementRecording() {
        if (!this.vbp$movementThisTick.isEmpty()) {
            this.vbp$movementThisTick.removeLast();
        }
    }

    @Override
    public void vbp$clearMovementThisTick() {
        this.vbp$movementThisTick.clear();
    }

    /** Native Entity.applyEffectsFromBlocks(List). */
    @Unique
    private void vbp$apply(List<Vec3[]> movements) {
        if (this.isRemoved() || this.noPhysics) {
            return;
        }
        Entity self = (Entity) (Object) this;
        if (this.onGround()) {
            BlockPos effectPos = this.getOnPosLegacy();
            BlockState effectState = this.level().getBlockState(effectPos);
            effectState.getBlock().stepOn(this.level(), effectPos, effectState, self);
        }
        boolean wasOnFire = this.isOnFire();
        boolean wasFreezing = this.getTicksFrozen() > 0; // RES-ENT-E10: native isFreezing()
        int previousFireTicks = this.getRemainingFireTicks();
        this.vbp$checkInsideBlocks(movements);
        this.vbp$collector.applyAndClear(self);
        if (this.isInRain()) {
            this.setRemainingFireTicks(Math.min(0, this.getRemainingFireTicks()));
        }
        if (wasOnFire && !this.isOnFire() || wasFreezing && !(this.getTicksFrozen() > 0)) {
            this.playEntityOnFireExtinguishedSound();
        }
        boolean ignitedThisTick = this.getRemainingFireTicks() > previousFireTicks;
        if (!this.level().isClientSide && !this.isOnFire() && !ignitedThisTick) {
            this.setRemainingFireTicks(-this.getFireImmuneTicks());
        }
    }

    /** Native Entity.checkInsideBlocks(List, StepBasedCollector). */
    @Unique
    private void vbp$checkInsideBlocks(List<Vec3[]> movements) {
        AABB box = this.getBoundingBox();
        Vec3 current = this.position();
        for (Vec3[] movement : movements) {
            AABB area = box.move(movement[0].subtract(current)).minmax(box.move(movement[1].subtract(current)));
            if (!this.level().hasChunksAt(BlockPos.containing(area.minX, area.minY, area.minZ), BlockPos.containing(area.maxX, area.maxY, area.maxZ))) {
                return; // never load chunks along a path; native walks only near, loaded positions in practice
            }
        }
        InsideEffects.Collector outer = InsideEffects.CURRENT.get();
        InsideEffects.CURRENT.set(this.vbp$collector);
        try {
            LongSet visited = new LongOpenHashSet();
            for (Vec3[] movement : movements) {
                Vec3 pos = movement[0];
                Vec3 delta = movement[1].subtract(movement[0]);
                int maxIterations = 16;
                if (movement[2] != null && delta.lengthSqr() > 0.0) {
                    for (Direction.Axis axis : InsideBlockPath.axisStepOrder(movement[2])) {
                        double axisMove = InsideBlockPath.get(delta, axis);
                        if (axisMove != 0.0) {
                            Vec3 to = InsideBlockPath.relative(pos, axis, axisMove);
                            maxIterations -= this.vbp$checkInside(pos, to, current, visited, maxIterations);
                            pos = to;
                        }
                    }
                } else {
                    maxIterations -= this.vbp$checkInside(movement[0], movement[1], current, visited, 16);
                }
                if (maxIterations <= 0) {
                    this.vbp$checkInside(movement[1], movement[1], current, visited, 1);
                }
            }
        } finally {
            InsideEffects.CURRENT.set(outer);
        }
    }

    @Unique
    private int vbp$checkInside(Vec3 from, Vec3 to, Vec3 current, LongSet visited, int maxIterations) {
        AABB box = this.getBoundingBox();
        AABB targetBox = box.move(to.subtract(current)).deflate(1.0E-5F);
        AABB fromBox = box.move(from.subtract(current));
        Vec3 travel = to.subtract(from);
        boolean movedFar = from.distanceToSqr(to) > Mth.square(0.9999900000002526);
        AtomicInteger iterations = new AtomicInteger();
        Entity self = (Entity) (Object) this;
        Level level = this.level();
        InsideBlockPath.forEachBlockIntersectedBetween(from, to, targetBox, (pos, iteration) -> {
            if (!this.isAlive()) {
                return false;
            }
            if (iteration >= maxIterations) {
                return false;
            }
            iterations.set(iteration);
            BlockState state = level.getBlockState(pos);
            if (state.isAir()) {
                return true;
            }
            VoxelShape shape = vbp$insideShape(state, level, pos, self);
            boolean shaped = shape != Shapes.block();
            boolean insideBlock = !shaped || InsideBlockPath.collidedAlongVector(fromBox, travel, shape.move(pos.getX(), pos.getY(), pos.getZ()).toAabbs());
            FluidState fluid = state.getFluidState();
            boolean insideFluid = vbp$vanillaFluid(fluid) && vbp$collidedWithFluid(fluid, level, pos, fromBox, travel);
            if ((insideBlock || insideFluid) && visited.add(pos.asLong())) {
                if (insideBlock) {
                    boolean precise = movedFar || targetBox.intersects(new AABB(pos));
                    boolean wasVisit = VBlocks.PATH_VISIT.get();
                    boolean wasPrecise = VBlocks.PATH_PRECISE.get();
                    VBlocks.PATH_VISIT.set(shaped);
                    VBlocks.PATH_PRECISE.set(precise);
                    try {
                        this.vbp$collector.advanceStep(iteration);
                        state.entityInside(level, pos, self);
                        this.onInsideBlock(state);
                    } catch (Throwable throwable) {
                        CrashReport report = CrashReport.forThrowable(throwable, "Colliding entity with block");
                        CrashReportCategory category = report.addCategory("Block being collided with");
                        CrashReportCategory.populateBlockDetails(category, level, pos, state);
                        this.fillCrashReportCategory(report.addCategory("Entity being checked for collision"));
                        throw new ReportedException(report);
                    } finally {
                        VBlocks.PATH_VISIT.set(wasVisit);
                        VBlocks.PATH_PRECISE.set(wasPrecise);
                    }
                }
                if (insideFluid) {
                    this.vbp$collector.advanceStep(iteration);
                    vbp$fluidInside(fluid, this.vbp$collector);
                }
            }
            return true;
        });
        return iterations.get() + 1;
    }

    @Unique
    private static boolean vbp$vanillaFluid(FluidState fluid) {
        return !fluid.isEmpty() && (fluid.is(net.minecraft.tags.FluidTags.WATER) && fluid.getType().isSame(Fluids.WATER)
            || fluid.getType().isSame(Fluids.LAVA));
    }

    /** Native Entity.collidedWithFluid: the swept box against the fluid's box (FluidState.getAABB). */
    @Unique
    private static boolean vbp$collidedWithFluid(FluidState fluid, Level level, BlockPos pos, AABB fromBox, Vec3 travel) {
        float height = fluid.getHeight(level, pos);
        AABB fluidBox = new AABB(pos.getX(), pos.getY(), pos.getZ(), pos.getX() + 1.0, pos.getY() + height, pos.getZ() + 1.0);
        return InsideBlockPath.collidedAlongVector(fromBox, travel, List.of(fluidBox));
    }

    /** Native WaterFluid.entityInside (EXTINGUISH) and LavaFluid.entityInside (CLEAR_FREEZE, LAVA_IGNITE, then lavaHurt). */
    @Unique
    private static void vbp$fluidInside(FluidState fluid, InsideEffects.Collector collector) {
        if (fluid.getType().isSame(Fluids.LAVA)) {
            collector.apply(InsideEffects.Type.CLEAR_FREEZE);
            collector.apply(InsideEffects.Type.LAVA_IGNITE);
            collector.runAfter(InsideEffects.Type.LAVA_IGNITE, Entity::lavaHurt);
        } else {
            collector.apply(InsideEffects.Type.EXTINGUISH);
        }
    }

    /**
     * Native getEntityInsideCollisionShape: Shapes.block() except end portal and tripwire (their shape), powder snow
     * (its collision shape for the entity, or a full block), and the cauldrons (walls plus their contents).
     */
    @Unique
    private static VoxelShape vbp$insideShape(BlockState state, Level level, BlockPos pos, Entity entity) {
        Block block = state.getBlock();
        if (block instanceof EndPortalBlock || block instanceof TripWireBlock) {
            return state.getShape(level, pos);
        }
        if (block instanceof PowderSnowBlock) {
            VoxelShape collision = state.getCollisionShape(level, pos, CollisionContext.of(entity));
            return collision.isEmpty() ? Shapes.block() : collision;
        }
        if (block instanceof LavaCauldronBlock) {
            return InsideBlockPath.cauldronShape(15.0);
        }
        if (block instanceof LayeredCauldronBlock) {
            return InsideBlockPath.cauldronShape(6.0 + 3.0 * state.getValue(LayeredCauldronBlock.LEVEL));
        }
        return Shapes.block();
    }
}
