package com.coolfreeze23.vbparity.sweep.sys.mixin;

import com.coolfreeze23.vbparity.sweep.sys.ItemSpawnComponents;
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
 * Native {@code EntityType.appendComponentsConfig}: an entity made from an item (spawn egg, bucket, armor stand, boat,
 * minecart, item frame, painting) takes the stack's {@code custom_data} as its {@code data} compound, before the stack's
 * entity data applies (1.21.1 ignored custom_data).
 */
@Mixin(EntityType.class)
public abstract class EntityStackCustomDataMixin {
    @ModifyReturnValue(method = "createDefaultStackConfig", at = @At("RETURN"))
    private static <T extends Entity> Consumer<T> vbp$customData(Consumer<T> original, ServerLevel level, ItemStack stack, Player player) {
        if (!ItemSpawnComponents.on()) {
            return original;
        }
        ItemStack copy = stack.copy();
        Consumer<T> data = entity -> ItemSpawnComponents.applyCustomData(entity, copy);
        return data.andThen(original);
    }
}
