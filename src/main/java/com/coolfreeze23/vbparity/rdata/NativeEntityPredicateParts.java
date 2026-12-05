package com.coolfreeze23.vbparity.rdata;

import com.coolfreeze23.vbparity.rdata.mixin.LivingEntityJumpingAccessor;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.Dynamic;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import net.minecraft.advancements.critereon.MinMaxBounds;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.monster.Slime;
import net.minecraft.world.entity.player.Player;
import org.jetbrains.annotations.Nullable;

/**
 * DATA-A07 (1-3): native entity predicate parts the 1.21.1 records have no field for, decoded by
 * {@code NativeEntityPredicates} and tested with its extras:
 * <ul>
 * <li>{@code minecraft:flags} {@code is_in_water} / {@code is_fall_flying} (native EntityFlagsPredicate);</li>
 * <li>{@code type_specific/player} {@code food} {level, saturation} (native FoodPredicate) and {@code input}
 * (native InputPredicate; 1.21.1 servers know sneak and sprint, and the movement keys only from a riding player's input
 * packet, which is what is tested);</li>
 * <li>{@code type_specific/cube_mob} {@code size}: every cube mob, slimes and magma cubes and the sulfur cube (native
 * {@code instanceof AbstractCubeMob}).</li>
 * </ul>
 */
public record NativeEntityPredicateParts(Optional<Boolean> inWater, Optional<Boolean> fallFlying,
                                         @Nullable MinMaxBounds.Ints foodLevel, @Nullable MinMaxBounds.Doubles saturation,
                                         Map<String, Boolean> input, @Nullable MinMaxBounds.Ints cubeSize) {
    public static final NativeEntityPredicateParts NONE = new NativeEntityPredicateParts(Optional.empty(), Optional.empty(), null, null, Map.of(), null);
    private static final String[] INPUT_KEYS = {"forward", "backward", "left", "right", "jump", "sneak", "sprint"};

    public static boolean hasNativeFlags(Dynamic<?> flags) {
        return flags.get("is_in_water").result().isPresent() || flags.get("is_fall_flying").result().isPresent();
    }

    public static <T> Dynamic<T> withoutNativeFlags(Dynamic<T> flags) {
        return flags.remove("is_in_water").remove("is_fall_flying");
    }

    public static boolean hasNativePlayerParts(Dynamic<?> player) {
        return player.get("food").result().isPresent() || player.get("input").result().isPresent();
    }

    public static <T> Dynamic<T> withoutNativePlayerParts(Dynamic<T> player) {
        return player.remove("food").remove("input");
    }

    public static <T> DataResult<NativeEntityPredicateParts> decode(Map<String, Dynamic<T>> extras) {
        Optional<Boolean> inWater = Optional.empty();
        Optional<Boolean> fallFlying = Optional.empty();
        MinMaxBounds.Ints foodLevel = null;
        MinMaxBounds.Doubles saturation = null;
        Map<String, Boolean> input = new LinkedHashMap<>();
        MinMaxBounds.Ints cubeSize = null;
        Dynamic<T> flags = extras.get("flags");
        if (flags != null) {
            inWater = flags.get("is_in_water").asBoolean().result();
            fallFlying = flags.get("is_fall_flying").asBoolean().result();
        }
        Dynamic<T> player = extras.get("player");
        if (player != null) {
            Optional<Dynamic<T>> food = player.get("food").result();
            if (food.isPresent()) {
                DataResult<MinMaxBounds.Ints> level = food.get().get("level").result().map(MinMaxBounds.Ints.CODEC::parse)
                    .orElse(DataResult.success(MinMaxBounds.Ints.ANY));
                DataResult<MinMaxBounds.Doubles> sat = food.get().get("saturation").result().map(MinMaxBounds.Doubles.CODEC::parse)
                    .orElse(DataResult.success(MinMaxBounds.Doubles.ANY));
                if (level.error().isPresent() || sat.error().isPresent()) {
                    return DataResult.error(() -> "Invalid food predicate");
                }
                foodLevel = level.getOrThrow();
                saturation = sat.getOrThrow();
            }
            Optional<Dynamic<T>> keys = player.get("input").result();
            if (keys.isPresent()) {
                for (String key : INPUT_KEYS) {
                    Optional<Boolean> value = keys.get().get(key).asBoolean().result();
                    value.ifPresent(v -> input.put(key, v));
                }
            }
        }
        Dynamic<T> cube = extras.get("cube_mob");
        if (cube != null) {
            DataResult<MinMaxBounds.Ints> size = cube.get("size").result().map(MinMaxBounds.Ints.CODEC::parse)
                .orElse(DataResult.success(MinMaxBounds.Ints.ANY));
            if (size.error().isPresent()) {
                return DataResult.error(() -> "Invalid cube_mob size");
            }
            cubeSize = size.getOrThrow();
        }
        return DataResult.success(new NativeEntityPredicateParts(inWater, fallFlying, foodLevel, saturation, Map.copyOf(input), cubeSize));
    }

    public boolean test(Entity entity) {
        if (this.inWater.isPresent() && entity.isInWater() != this.inWater.get()) {
            return false;
        }
        if (this.fallFlying.isPresent() && (entity instanceof LivingEntity living && living.isFallFlying()) != this.fallFlying.get()) {
            return false;
        }
        if (this.foodLevel != null || !this.input.isEmpty()) {
            if (!(entity instanceof Player player)) {
                return false;
            }
            if (this.foodLevel != null && (!this.foodLevel.matches(player.getFoodData().getFoodLevel())
                || !this.saturation.matches(player.getFoodData().getSaturationLevel()))) {
                return false;
            }
            for (Map.Entry<String, Boolean> e : this.input.entrySet()) {
                if (inputKey(player, e.getKey()) != e.getValue()) {
                    return false;
                }
            }
        }
        if (this.cubeSize != null) {
            int size;
            if (entity instanceof Slime slime) {
                size = slime.getSize();
            } else if (entity instanceof com.blackgear.vanillabackport.common.level.entities.mob.monster.sulfur_cube.AbstractCubeMob cube) {
                size = cube.getSize();
            } else {
                return false;
            }
            return this.cubeSize.matches(size);
        }
        return true;
    }

    private static boolean inputKey(Player player, String key) {
        // native InputPredicate tests the client's last input packet (ldata/NativeInput) where the client sends it
        if (player instanceof net.minecraft.server.level.ServerPlayer serverPlayer) {
            Boolean reported = com.coolfreeze23.vbparity.ldata.NativeInput.key(serverPlayer, key);
            if (reported != null) {
                return reported;
            }
        }
        return switch (key) {
            case "forward" -> player.zza > 0.0F;
            case "backward" -> player.zza < 0.0F;
            case "left" -> player.xxa > 0.0F;
            case "right" -> player.xxa < 0.0F;
            case "jump" -> ((LivingEntityJumpingAccessor) player).vbp$jumping();
            case "sneak" -> player.isShiftKeyDown();
            case "sprint" -> player.isSprinting();
            default -> false;
        };
    }
}
