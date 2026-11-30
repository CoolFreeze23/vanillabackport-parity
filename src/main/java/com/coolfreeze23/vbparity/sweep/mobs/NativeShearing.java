package com.coolfreeze23.vbparity.sweep.mobs;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Shearable;
import net.minecraft.world.entity.animal.MushroomCow;
import net.minecraft.world.entity.animal.Sheep;
import net.minecraft.world.entity.animal.SnowGolem;
import net.minecraft.world.entity.monster.Bogged;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.IShearable;
import org.jetbrains.annotations.Nullable;

/**
 * The current game's shearing of the four vanilla shearable mobs. Native {@code mobInteract} and the shears dispenser call
 * {@code Shearable.shear} once: the mob spawns its own drops (sheep with their toss, mooshrooms with no pickup delay, the
 * snow golem's pumpkin at eye height, the bogged's mushrooms at its height). NeoForge's {@code IShearable.onSheared}
 * instead captures those drops and {@code spawnShearedDrop} spawns them a second time, so every drop builds a second
 * ItemEntity (three more level-random draws) and a sheep draws its five toss floats twice per wool item.
 * <p>
 * Only the exact vanilla classes are routed this way; subclasses (other mods' mobs) keep NeoForge's path.
 */
public final class NativeShearing {
    private NativeShearing() {
    }

    public static boolean on() {
        return ParityConfig.on(ParityConfig.NATIVE_SHEAR_FLOW);
    }

    public static boolean isNativeShearable(Object target) {
        Class<?> type = target.getClass();
        return type == Sheep.class || type == MushroomCow.class || type == SnowGolem.class || type == Bogged.class;
    }

    /**
     * Wraps {@code IShearable.onSheared}: for the four vanilla mobs (switch on) the mob is sheared the native way and no
     * drops are handed back for a second spawn.
     */
    public static List<ItemStack> onSheared(IShearable target, @Nullable Player player, ItemStack tool, Level level, BlockPos pos,
                                            java.util.function.Supplier<List<ItemStack>> original) {
        if (!on() || !isNativeShearable(target)) {
            return original.get();
        }
        if (!level.isClientSide && target instanceof Shearable shearable && target instanceof Entity) {
            shearable.shear(player == null ? SoundSource.BLOCKS : SoundSource.PLAYERS);
        }
        return List.of();
    }
}
