package com.coolfreeze23.vbparity.player.mixin;

import com.coolfreeze23.vbparity.player.LavaSound;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import com.llamalad7.mixinextras.sugar.Share;
import com.llamalad7.mixinextras.sugar.ref.LocalBooleanRef;
import net.minecraft.core.component.DataComponents;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MoverType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Explosion;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * The current game's ItemEntity.
 * <ul>
 *   <li>VP-HX08 (resting items still apply inside-block effects) is vblocks' ItemEntityInsidePathMixin, the one hook;
 *   native_item_resting_block_effects gates it together with native_inside_block_path.</li>
 *   <li>VP-HX09 (native_item_explosion_rules): an explosion affects items only if it would affect block-like entities
 *   (never wind charges; with mobGriefing off only DESTROY explosions); with mobGriefing off a Mob's damage cannot
 *   destroy an item (that half is HOS-B15 on the undead branch).</li>
 *   <li>VP-HX14 (native_pickup_stat): the take animation and picked_up statistic count the whole stack.</li>
 *   <li>VP-HX12 / VP-HX15 (native_player_fixes): an item loaded without Health has 5; the entity name is the item name
 *   (item_name component) rather than the description id.</li>
 * </ul>
 */
@Mixin(ItemEntity.class)
public abstract class ItemEntityPlayerMixin extends Entity implements LavaSound {
    @Shadow
    private int health;

    protected ItemEntityPlayerMixin(EntityType<?> type, Level level) {
        super(type, level);
    }

    @Shadow
    public abstract ItemStack getItem();

    @Override
    public boolean ignoreExplosion(Explosion explosion) {
        if (ParityConfig.NATIVE_ITEM_EXPLOSION_RULES.get()) {
            Entity source = explosion.getDirectSourceEntity();
            boolean notWindCharge = source == null || source.getType() != EntityType.WIND_CHARGE && source.getType() != EntityType.BREEZE_WIND_CHARGE;
            boolean griefing = this.level().getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING);
            Explosion.BlockInteraction interaction = explosion.getBlockInteraction();
            boolean destroys = interaction == Explosion.BlockInteraction.DESTROY || interaction == Explosion.BlockInteraction.DESTROY_WITH_DECAY;
            boolean affects = griefing ? notWindCharge : destroys && notWindCharge;
            if (!affects) {
                return true;
            }
        }
        return super.ignoreExplosion(explosion);
    }

    /** NeoForge's partial-pickup count is put back to the whole stack (the take packet and the stat, as natively). */
    @ModifyVariable(method = "playerTouch", at = @At(value = "STORE", ordinal = 1), ordinal = 0)
    private int vbp$wholeStackCount(int picked, @Local(ordinal = 1) ItemStack originalCopy) {
        return ParityConfig.NATIVE_PICKUP_STAT.get() ? originalCopy.getCount() : picked;
    }

    @Inject(method = "readAdditionalSaveData", at = @At("TAIL"))
    private void vbp$defaultHealth(CompoundTag tag, CallbackInfo ci) {
        if (!tag.contains("Health", 99) && ParityConfig.NATIVE_PLAYER_FIXES.get()) {
            this.health = 5;
        }
    }

    @Inject(method = "getName", at = @At("HEAD"), cancellable = true)
    private void vbp$itemName(CallbackInfoReturnable<Component> cir) {
        if (this.getCustomName() == null && ParityConfig.NATIVE_PLAYER_FIXES.get()) {
            ItemStack stack = this.getItem();
            Component itemName = stack.get(DataComponents.ITEM_NAME);
            cir.setReturnValue(itemName != null ? itemName : stack.getItem().getName(stack));
        }
    }

    @Override
    public boolean vbp$shouldPlayLavaHurtSound() {
        return this.health <= 0 || this.tickCount % 10 == 0;
    }
}
