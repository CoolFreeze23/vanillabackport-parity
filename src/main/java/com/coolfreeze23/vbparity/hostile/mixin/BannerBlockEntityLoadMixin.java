package com.coolfreeze23.vbparity.hostile.mixin;

import com.coolfreeze23.vbparity.village.OminousBanners;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.block.entity.BannerBlockEntity;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** HOS-I11: a placed legacy ominous banner's kept components get the current game's name and rarity when loaded. */
@Mixin(BlockEntity.class)
public abstract class BannerBlockEntityLoadMixin {
    @Shadow
    public abstract DataComponentMap components();

    @Shadow
    public abstract void setComponents(DataComponentMap components);

    @Inject(method = "loadWithComponents", at = @At("TAIL"))
    private void vbp$fixOminousBanner(CompoundTag tag, HolderLookup.Provider registries, CallbackInfo ci) {
        if ((Object) this instanceof BannerBlockEntity && OminousBanners.on()) {
            DataComponentMap fixed = OminousBanners.fix(this.components());
            if (fixed != null) {
                this.setComponents(fixed);
            }
        }
    }
}
