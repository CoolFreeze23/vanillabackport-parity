package com.coolfreeze23.vbparity.systems.component.mixin;

import com.coolfreeze23.vbparity.systems.component.NativeComponents;
import com.coolfreeze23.vbparity.systems.component.type.VariantComponents;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import java.util.function.Consumer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Native {@code EntityType.appendDefaultStackConfig}: an entity spawned from an item (spawn egg, bucket, armor stand,
 * boat, minecart) first takes the stack's entity-variant components, then its custom name and entity data.
 */
@Mixin(EntityType.class)
public abstract class EntityStackConfigMixin {
    @ModifyReturnValue(method = "createDefaultStackConfig", at = @At("RETURN"))
    private static <T extends Entity> Consumer<T> vbp$applyComponents(Consumer<T> original, ServerLevel level, ItemStack stack, Player player) {
        if (!NativeComponents.on()) {
            return original;
        }
        ItemStack copy = stack.copy();
        Consumer<T> components = entity -> VariantComponents.applyAll(entity, copy);
        return components.andThen(original);
    }
}
