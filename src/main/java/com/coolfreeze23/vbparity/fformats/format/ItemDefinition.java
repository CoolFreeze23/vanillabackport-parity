package com.coolfreeze23.vbparity.fformats.format;

import com.google.gson.JsonElement;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.JsonOps;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;

/** Port of the current game's ClientItem: the contents of {@code assets/<namespace>/items/<id>.json}. */
public record ItemDefinition(ModelNode model, Properties properties) {
    public static final Codec<ItemDefinition> CODEC;

    static {
        ModelNode.bootstrap();
        CODEC = RecordCodecBuilder.create(i -> i.group(
            ModelNode.CODEC.fieldOf("model").forGetter(ItemDefinition::model),
            Properties.MAP_CODEC.forGetter(ItemDefinition::properties)).apply(i, ItemDefinition::new));
    }

    public record Properties(boolean handAnimationOnSwap, boolean oversizedInGui, float swapAnimationScale) {
        public static final Properties DEFAULT = new Properties(true, false, 1.0F);
        public static final MapCodec<Properties> MAP_CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Codec.BOOL.optionalFieldOf("hand_animation_on_swap", true).forGetter(Properties::handAnimationOnSwap),
            Codec.BOOL.optionalFieldOf("oversized_in_gui", false).forGetter(Properties::oversizedInGui),
            Codec.FLOAT.optionalFieldOf("swap_animation_scale", 1.0F).forGetter(Properties::swapAnimationScale)).apply(i, Properties::new));
    }

    /** Decodes and bakes a definition (native ClientItemInfoLoader + ItemModel.Unbaked.bake with an identity transform). */
    public static DataResult<ItemDefinition> parse(JsonElement json) {
        return CODEC.parse(JsonOps.INSTANCE, json).map(definition -> {
            definition.model().bake(new Matrix4f());
            return definition;
        });
    }

    /** Native ItemModelResolver.updateForTopItem: the layers of one stack in one display context. */
    public Resolved resolve(Ctx ctx) {
        Resolved out = new Resolved();
        if (!ctx.stack.isEmpty()) {
            out.oversizedInGui = this.properties.oversizedInGui();
            this.model.resolve(ctx, out);
        }
        return out;
    }

    public Resolved resolve(ItemStack stack, ItemDisplayContext context) {
        return this.resolve(new Ctx(stack, context, null, null, 0, null));
    }
}
