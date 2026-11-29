package com.coolfreeze23.vbparity.village.mixin;

import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** PAS-RD-02: the raider banner goal picks up the banner it chased. */
@Mixin(Mob.class)
public interface MobInvoker {
    @Invoker("pickUpItem")
    void vbp$pickUpItem(ItemEntity itemEntity);
}
