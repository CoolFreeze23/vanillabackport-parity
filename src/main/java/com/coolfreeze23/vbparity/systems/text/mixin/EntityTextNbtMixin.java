package com.coolfreeze23.vbparity.systems.text.mixin;

import com.coolfreeze23.vbparity.systems.text.NativeTextCodecs;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/** SYS-28. An entity's {@code CustomName} (a text display's {@code text}, a command minecart's {@code LastOutput}) in component form. */
@Mixin(Entity.class)
public abstract class EntityTextNbtMixin {
    @ModifyVariable(method = "load", at = @At("HEAD"), argsOnly = true)
    private CompoundTag vbp$nativeText(CompoundTag tag) {
        Entity self = (Entity) (Object) this;
        if (self.level() == null) {
            return tag;
        }
        return self instanceof Display.TextDisplay
            ? NativeTextCodecs.normalizeTextKeys(tag, self.registryAccess(), "CustomName", "text")
            : NativeTextCodecs.normalizeTextKeys(tag, self.registryAccess(), "CustomName", "LastOutput");
    }
}
