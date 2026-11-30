package com.coolfreeze23.vbparity.rentity.mixin;

import java.util.Map;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(AttributeInstance.class)
public interface AttributeInstanceAccessor {
    @Accessor("permanentModifiers")
    Map<ResourceLocation, AttributeModifier> vbp$rentity$permanentModifiers();
}
