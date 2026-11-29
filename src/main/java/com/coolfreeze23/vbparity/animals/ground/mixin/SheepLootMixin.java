package com.coolfreeze23.vbparity.animals.ground.mixin;

import com.coolfreeze23.vbparity.animals.ground.ShearingLoot;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.Animal;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.storage.loot.LootTable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * PAS-DS-09: native sheep shearing rolls shearing/sheep (before the sheep is marked sheared) and spawns one item per
 * count with the same toss as before. PAS-DS-10: the death table is always entities/sheep (native structure); with
 * the switch off an unsheared sheep uses the 1.21.1 colour table, kept under vbparity:entities/sheep_legacy.
 */
@Mixin(Sheep.class)
public abstract class SheepLootMixin extends Animal {
    protected SheepLootMixin(EntityType<? extends Animal> type, Level level) {
        super(type, level);
    }

    @Inject(method = "shear", at = @At("HEAD"), cancellable = true)
    private void vbp$shearingTable(SoundSource source, CallbackInfo ci) {
        if (!ParityConfig.NATIVE_SHEARING_LOOT.get() || !(this.level() instanceof ServerLevel level)) {
            return;
        }
        Sheep self = (Sheep) (Object) this;
        level.playSound(null, self, SoundEvents.SHEEP_SHEAR, source, 1.0F, 1.0F);
        for (ItemStack drop : ShearingLoot.shearing(level, self, ShearingLoot.SHEAR_SHEEP)) {
            for (int i = 0; i < drop.getCount(); i++) {
                ItemEntity item = self.spawnAtLocation(drop.copyWithCount(1), 1.0F);
                if (item != null) {
                    item.setDeltaMovement(item.getDeltaMovement().add(
                        (this.random.nextFloat() - this.random.nextFloat()) * 0.1F,
                        this.random.nextFloat() * 0.05F,
                        (this.random.nextFloat() - this.random.nextFloat()) * 0.1F));
                }
            }
        }
        self.setSheared(true);
        ci.cancel();
    }

    @Inject(method = "getDefaultLootTable", at = @At("HEAD"), cancellable = true)
    private void vbp$deathTable(CallbackInfoReturnable<ResourceKey<LootTable>> cir) {
        Sheep self = (Sheep) (Object) this;
        if (ParityConfig.NATIVE_SHEEP_LOOT.get() || self.isSheared()) {
            cir.setReturnValue(self.getType().getDefaultLootTable());
        } else {
            cir.setReturnValue(ShearingLoot.legacySheep(self.getColor().getName()));
        }
    }
}
