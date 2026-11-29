package com.coolfreeze23.vbparity.systems.component.mixin;

import net.minecraft.world.entity.animal.TropicalFish;
import net.minecraft.world.item.DyeColor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(TropicalFish.class)
public interface TropicalFishInvoker {
    @Invoker("setPackedVariant")
    void vbp$setPackedVariant(int packed);

    @Invoker("packVariant")
    static int vbp$packVariant(TropicalFish.Pattern pattern, DyeColor base, DyeColor patternColor) {
        throw new AssertionError();
    }
}
