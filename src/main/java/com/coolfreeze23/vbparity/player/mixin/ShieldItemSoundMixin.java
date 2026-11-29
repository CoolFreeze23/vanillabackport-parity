package com.coolfreeze23.vbparity.player.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ShieldItem;
import org.spongepowered.asm.mixin.Mixin;

/** VP-DM13: a shield's break sound is item.shield.break (native BREAK_SOUND component), played once by the break event. */
@Mixin(ShieldItem.class)
public abstract class ShieldItemSoundMixin extends Item {
    protected ShieldItemSoundMixin(Properties properties) {
        super(properties);
    }

    @Override
    public SoundEvent getBreakingSound() {
        return ParityConfig.on(ParityConfig.NATIVE_SHIELD_BREAK_SOUND) ? SoundEvents.SHIELD_BREAK : super.getBreakingSound();
    }
}
