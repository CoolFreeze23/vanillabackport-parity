package com.coolfreeze23.vbparity.animals.bee;

import com.coolfreeze23.vbparity.animals.bee.mixin.BeeAccess;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.animal.Bee;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.DoublePlantBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.DoubleBlockHalf;

/** Native 26.2 bee foraging helpers (PAS-FA-02..07, 17). */
public final class BeeForaging {
    /** Native {@code #minecraft:bee_attractive}. */
    public static final TagKey<Block> BEE_ATTRACTIVE = TagKey.create(Registries.BLOCK, ResourceLocation.withDefaultNamespace("bee_attractive"));

    private BeeForaging() {
    }

    public static boolean on() {
        return ParityConfig.NATIVE_BEE_FORAGING.get();
    }

    /** Native {@code Bee.attractsBees}. */
    public static boolean attractsBees(BlockState state) {
        if (!state.is(BEE_ATTRACTIVE)) {
            return false;
        }
        if (state.hasProperty(BlockStateProperties.WATERLOGGED) && state.getValue(BlockStateProperties.WATERLOGGED)) {
            return false;
        }
        return !state.is(Blocks.SUNFLOWER) || state.getValue(DoublePlantBlock.HALF) == DoubleBlockHalf.UPPER;
    }

    /** Native {@code BEES_STAY_IN_HIVE} weather part: true under any rain or thunder (step lerp at 0). */
    public static boolean rainKeepsBeesIn(Level level) {
        return level.getRainLevel(1.0F) > 0.0F || level.getThunderLevel(1.0F) > 0.0F;
    }

    /** Native {@code Bee.ValidateHiveGoal}: every 20-40 ticks drops a loaded hive that is no longer valid. */
    public static final class ValidateHiveGoal extends Goal {
        private final Bee bee;
        private final int cooldown;
        private long lastValidateTick = -1L;

        public ValidateHiveGoal(Bee bee) {
            this.bee = bee;
            this.cooldown = Mth.nextInt(bee.getRandom(), 20, 40);
        }

        @Override
        public boolean canUse() {
            return on() && !this.bee.isAngry() && this.bee.level().getGameTime() > this.lastValidateTick + this.cooldown;
        }

        @Override
        public boolean canContinueToUse() {
            return false;
        }

        @Override
        public void start() {
            BeeAccess access = (BeeAccess) this.bee;
            if (access.vbp$hivePos() != null && this.bee.level().isLoaded(access.vbp$hivePos()) && !access.vbp$isHiveValid()) {
                access.vbp$setHivePos(null);
                access.vbp$setHiveCooldown(200);
            }
            this.lastValidateTick = this.bee.level().getGameTime();
        }
    }

    /** Native {@code Bee.ValidateFlowerGoal}: replaces the 1.21.1 flower checks in the travel and pollinate goals. */
    public static final class ValidateFlowerGoal extends Goal {
        private final Bee bee;
        private final int cooldown;
        private long lastValidateTick = -1L;

        public ValidateFlowerGoal(Bee bee) {
            this.bee = bee;
            this.cooldown = Mth.nextInt(bee.getRandom(), 20, 40);
        }

        @Override
        public boolean canUse() {
            return on() && !this.bee.isAngry() && this.bee.level().getGameTime() > this.lastValidateTick + this.cooldown;
        }

        @Override
        public boolean canContinueToUse() {
            return false;
        }

        @Override
        public void start() {
            BeeAccess access = (BeeAccess) this.bee;
            if (access.vbp$savedFlowerPos() != null && this.bee.level().isLoaded(access.vbp$savedFlowerPos())
                && !attractsBees(this.bee.level().getBlockState(access.vbp$savedFlowerPos()))) {
                access.vbp$setSavedFlowerPos(null);
                access.vbp$setFlowerCooldown(Mth.nextInt(this.bee.getRandom(), 20, 60));
            }
            this.lastValidateTick = this.bee.level().getGameTime();
        }
    }
}
