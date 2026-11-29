package com.coolfreeze23.vbparity.village.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.village.OminousBanners;
import it.unimi.dsi.fastutil.ints.Int2LongOpenHashMap;
import javax.annotation.Nullable;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.ai.goal.Goal;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.raid.Raider;
import net.minecraft.world.level.pathfinder.Path;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * PAS-RD-02 / HOS-I02, the only hook for this goal: native (26.2) {@code Raider.ObtainRaidLeaderBannerGoal}. Banners are searched within the raider's follow
 * range (x8 vertically), only one with a fully reachable path is pursued (unreachable ones are skipped for 600 ticks),
 * the goal keeps running until the path is done or the banner is gone, and the pursued banner is picked up within 1.414.
 * Switch: native_raid_banner_pickup AND its alias native_raider_banner_goal.
 */
@Mixin(Raider.ObtainRaidLeaderBannerGoal.class)
public abstract class ObtainRaidLeaderBannerGoalMixin extends Goal {
    @Shadow
    @Final
    private Raider mob;

    @Unique
    private Int2LongOpenHashMap vbp$unreachableBannerCache = new Int2LongOpenHashMap();
    @Unique
    @Nullable
    private Path vbp$pathToBanner;
    @Unique
    @Nullable
    private ItemEntity vbp$pursuedBanner;

    @Unique
    private boolean vbp$cannotPickUpBanner() {
        if (!this.mob.hasActiveRaid()) {
            return true;
        } else if (this.mob.getCurrentRaid().isOver()) {
            return true;
        } else if (!this.mob.canBeLeader()) {
            return true;
        } else if (OminousBanners.isOminous(this.mob.getItemBySlot(EquipmentSlot.HEAD), this.mob.registryAccess().lookupOrThrow(Registries.BANNER_PATTERN))) {
            return true;
        } else {
            Raider leader = this.mob.getCurrentRaid().getLeader(this.mob.getWave());
            return leader != null && leader.isAlive();
        }
    }

    @Inject(method = "canUse", at = @At("HEAD"), cancellable = true)
    private void vbp$nativeCanUse(CallbackInfoReturnable<Boolean> cir) {
        if (!ParityConfig.nativeRaidBannerGoal()) {
            return;
        }
        if (this.vbp$cannotPickUpBanner()) {
            cir.setReturnValue(false);
            return;
        }
        Int2LongOpenHashMap tempCache = new Int2LongOpenHashMap();
        double followRange = this.mob.getAttributeValue(Attributes.FOLLOW_RANGE);
        long gameTime = this.mob.level().getGameTime();
        for (ItemEntity banner : this.mob.level().getEntitiesOfClass(ItemEntity.class, this.mob.getBoundingBox().inflate(followRange, 8.0, followRange),
            RaiderAccessor.vbp$allowedItems())) {
            long unreachableUntil = this.vbp$unreachableBannerCache.getOrDefault(banner.getId(), Long.MIN_VALUE);
            if (gameTime < unreachableUntil) {
                tempCache.put(banner.getId(), unreachableUntil);
            } else {
                Path path = this.mob.getNavigation().createPath(banner, 1);
                if (path != null && path.canReach()) {
                    this.vbp$pathToBanner = path;
                    this.vbp$pursuedBanner = banner;
                    cir.setReturnValue(true);
                    return;
                }
                tempCache.put(banner.getId(), gameTime + 600L);
            }
        }
        this.vbp$unreachableBannerCache = tempCache;
        cir.setReturnValue(false);
    }

    @Override
    public boolean canContinueToUse() {
        if (!ParityConfig.nativeRaidBannerGoal()) {
            return super.canContinueToUse();
        }
        if (this.vbp$pursuedBanner == null || this.vbp$pathToBanner == null) {
            return false;
        } else if (this.vbp$pursuedBanner.isRemoved()) {
            return false;
        } else {
            return !this.vbp$pathToBanner.isDone() && !this.vbp$cannotPickUpBanner();
        }
    }

    @Override
    public void start() {
        if (ParityConfig.nativeRaidBannerGoal() && this.vbp$pathToBanner != null) {
            this.mob.getNavigation().moveTo(this.vbp$pathToBanner, 1.15F);
        }
    }

    @Override
    public void stop() {
        this.vbp$pathToBanner = null;
        this.vbp$pursuedBanner = null;
    }

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void vbp$nativeTick(CallbackInfo ci) {
        if (ParityConfig.nativeRaidBannerGoal()) {
            ci.cancel();
            if (this.vbp$pursuedBanner != null && this.vbp$pursuedBanner.closerThan(this.mob, 1.414)) {
                ((MobInvoker) this.mob).vbp$pickUpItem(this.vbp$pursuedBanner);
            }
        }
    }
}
