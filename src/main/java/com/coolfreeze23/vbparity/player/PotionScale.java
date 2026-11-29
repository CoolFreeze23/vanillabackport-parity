package com.coolfreeze23.vbparity.player;

import com.coolfreeze23.vbparity.player.mixin.MobEffectInstanceAccessor;
import com.mojang.serialization.Codec;
import java.util.function.Consumer;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.alchemy.PotionContents;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;
import org.jetbrains.annotations.Nullable;

/**
 * VP-ME03: the current game's {@code minecraft:potion_duration_scale} item component (tipped arrow 0.125, lingering
 * potion 0.25, everything else 1.0) and {@code PotionContents.forEachEffect(consumer, scale)}: base AND custom effects
 * get {@code max(floor(duration * scale), 1)}, infinite effects stay infinite.
 *
 * <p>The component is registered only if nothing registered it first (SYS-31 plans the same id); the item defaults are
 * applied here by item, so no vanilla item's default components change.
 */
@EventBusSubscriber(modid = "vbparity", bus = EventBusSubscriber.Bus.MOD)
public final class PotionScale {
    public static final ResourceLocation ID = ResourceLocation.withDefaultNamespace("potion_duration_scale");
    @Nullable
    private static DataComponentType<?> type;
    private static boolean looked;

    private PotionScale() {
    }

    @SubscribeEvent(priority = EventPriority.LOWEST)
    public static void register(RegisterEvent event) {
        event.register(Registries.DATA_COMPONENT_TYPE, helper -> {
            if (!BuiltInRegistries.DATA_COMPONENT_TYPE.containsKey(ID)) {
                helper.register(ID, DataComponentType.<Float>builder()
                    .persistent(Codec.floatRange(0.0F, Float.MAX_VALUE))
                    .networkSynchronized(ByteBufCodecs.FLOAT)
                    .build());
            }
        });
    }

    @Nullable
    public static DataComponentType<?> type() {
        if (!looked) {
            type = BuiltInRegistries.DATA_COMPONENT_TYPE.get(ID);
            looked = true;
        }
        return type;
    }

    /** The stack's duration scale: the component when present, else the current game's default for the item. */
    public static float of(ItemStack stack) {
        DataComponentType<?> t = type();
        if (t != null && stack.get(t) instanceof Float f) {
            return f;
        }
        if (stack.is(Items.TIPPED_ARROW)) {
            return 0.125F;
        }
        if (stack.is(Items.LINGERING_POTION)) {
            return 0.25F;
        }
        return 1.0F;
    }

    /** Native {@code MobEffectInstance.withScaledDuration}. */
    public static MobEffectInstance scaled(MobEffectInstance effect, float scale) {
        MobEffectInstance copy = new MobEffectInstance(effect);
        ((MobEffectInstanceAccessor) copy).vbp$setDuration(copy.mapDuration(d -> Math.max(Mth.floor(d * scale), 1)));
        return copy;
    }

    /** Native {@code PotionContents.forEachEffect(consumer, durationScale)}. */
    public static void forEachEffect(PotionContents contents, Consumer<MobEffectInstance> consumer, float scale) {
        contents.potion().ifPresent(potion -> {
            for (MobEffectInstance effect : potion.value().getEffects()) {
                consumer.accept(scaled(effect, scale));
            }
        });
        for (MobEffectInstance effect : contents.customEffects()) {
            consumer.accept(scaled(effect, scale));
        }
    }

    /** Implemented by AreaEffectCloud (AreaEffectCloudScaleMixin). */
    public interface CloudScale {
        void vbp$setPotionDurationScale(float scale);

        float vbp$potionDurationScale();
    }
}
