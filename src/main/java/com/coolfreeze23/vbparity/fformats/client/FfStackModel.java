package com.coolfreeze23.vbparity.fformats.client;

import com.coolfreeze23.vbparity.fformats.format.Ctx;
import com.coolfreeze23.vbparity.fformats.format.ItemDefinition;
import com.coolfreeze23.vbparity.fformats.format.Resolved;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.renderer.block.model.ItemOverrides;
import net.minecraft.client.renderer.block.model.ItemTransforms;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What ItemRenderer.getModel returns for a stack that has an item definition. The display context is not known yet, so
 * this carries the stack, level, owner and seed; ItemRenderer.render resolves and draws the layers (FfItemRenderer). The
 * BakedModel answers that other code asks before drawing follow native's first layer: usesBlockLight for the GUI,
 * isGui3d and the transforms for the ground.
 */
public final class FfStackModel implements BakedModel {
    final ItemDefinition definition;
    final ItemStack stack;
    @Nullable final Level level;
    @Nullable final Entity owner;
    final int seed;

    FfStackModel(ItemDefinition definition, ItemStack stack, @Nullable Level level, @Nullable Entity owner, int seed) {
        this.definition = definition;
        this.stack = stack;
        this.level = level;
        this.owner = owner;
        this.seed = seed;
    }

    /** Native ItemModelResolver.updateForTopItem in the given context. */
    public Resolved resolve(ItemDisplayContext context) {
        return this.definition.resolve(new Ctx(this.stack, context, this.level, this.owner, this.seed, ItemDefinitions::find));
    }

    /** The 1.21.1 model standing for native's first layer in this context. */
    BakedModel primary(ItemDisplayContext context) {
        Resolved resolved = this.resolve(context);
        if (resolved.isEmpty()) {
            return Minecraft.getInstance().getModelManager().getMissingModel();
        }
        Resolved.Layer layer = resolved.layers.get(0);
        if (layer.kind() == Resolved.Kind.LEGACY) {
            LivingEntity living = this.owner instanceof LivingEntity l ? l : null;
            return Minecraft.getInstance().getItemRenderer().getModel(layer.legacyStack(), this.level, living, this.seed);
        }
        return ItemDefinitions.model(layer.kind() == Resolved.Kind.MISSING ? null : layer.model());
    }

    @Override
    public List<BakedQuad> getQuads(@Nullable BlockState state, @Nullable Direction direction, RandomSource random) {
        return this.primary(ItemDisplayContext.NONE).getQuads(state, direction, random);
    }

    @Override
    public boolean useAmbientOcclusion() {
        return this.primary(ItemDisplayContext.NONE).useAmbientOcclusion();
    }

    @Override
    public boolean isGui3d() {
        return this.primary(ItemDisplayContext.GROUND).isGui3d();
    }

    @Override
    public boolean usesBlockLight() {
        Resolved resolved = this.resolve(ItemDisplayContext.GUI);
        // native ItemStackRenderState.usesBlockLight: the first layer; an item with no layers does not
        return !resolved.isEmpty() && this.primary(ItemDisplayContext.GUI).usesBlockLight();
    }

    @Override
    public boolean isCustomRenderer() {
        return false;
    }

    @Override
    public TextureAtlasSprite getParticleIcon() {
        return this.primary(ItemDisplayContext.NONE).getParticleIcon();
    }

    @Override
    @SuppressWarnings("deprecation")
    public ItemTransforms getTransforms() {
        return this.primary(ItemDisplayContext.GROUND).getTransforms();
    }

    @Override
    public ItemOverrides getOverrides() {
        return ItemOverrides.EMPTY;
    }

    /** Callers that measure a model (dropped-item and shelf bounds) see the first layer's model in that context. */
    @Override
    public BakedModel applyTransform(ItemDisplayContext context, PoseStack poseStack, boolean leftHand) {
        return this.primary(context).applyTransform(context, poseStack, leftHand);
    }
}
