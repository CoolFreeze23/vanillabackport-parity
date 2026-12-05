package com.coolfreeze23.vbparity.fformats.client;

import com.coolfreeze23.vbparity.fformats.format.Specials;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.ShieldModel;
import net.minecraft.client.model.ShulkerModel;
import net.minecraft.client.model.SkullModelBase;
import net.minecraft.client.model.TridentModel;
import net.minecraft.client.model.geom.EntityModelSet;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.blockentity.BannerRenderer;
import net.minecraft.client.renderer.blockentity.BellRenderer;
import net.minecraft.client.renderer.blockentity.ConduitRenderer;
import net.minecraft.client.renderer.blockentity.EnchantTableRenderer;
import net.minecraft.client.renderer.blockentity.SkullBlockRenderer;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.Material;
import net.minecraft.client.resources.model.ModelBakery;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.Mth;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SkullBlock;
import net.minecraft.world.level.block.entity.BannerPatternLayers;
import net.minecraft.world.level.block.entity.DecoratedPotBlockEntity;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.item.component.ResolvableProfile;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import org.joml.Matrix4f;

/**
 * The current game's special model renderers drawn with the 1.21.1 block-entity models. Each one draws in the frame the
 * native renderer does (its item definition carries the transform that 1.21.1's BlockEntityWithoutLevelRenderer built
 * in), so a pack's "transformation" lands the same. Geometry that moved between the versions is shifted to the native
 * place (banners).
 */
public final class SpecialRenderers {
    private static final Map<Object, Object> PARTS = new ConcurrentHashMap<>();
    private static final float PIXEL = 1.0F / 16.0F;

    private SpecialRenderers() {
    }

    static void clear() {
        PARTS.clear();
    }

    private static ModelPart layer(ModelLayerLocation location) {
        return (ModelPart) PARTS.computeIfAbsent(location, l -> Minecraft.getInstance().getEntityModels().bakeLayer((ModelLayerLocation) l));
    }

    @SuppressWarnings("unchecked")
    private static Map<SkullBlock.Type, SkullModelBase> skulls() {
        return (Map<SkullBlock.Type, SkullModelBase>) PARTS.computeIfAbsent("skulls",
            k -> SkullBlockRenderer.createSkullRenderers(Minecraft.getInstance().getEntityModels()));
    }

    /** Draws one special layer; false when the renderer can't be built (native draws the missing model). */
    public static boolean render(Specials.Special special, @Nullable Object argument, ItemStack stack, ItemDisplayContext context, PoseStack pose,
                                 MultiBufferSource buffers, int light, int overlay, boolean foil) {
        if (special instanceof Specials.Chest chest) {
            return chest(chest, pose, buffers, light, overlay);
        } else if (special instanceof Specials.ShulkerBox shulker) {
            return shulker(shulker, pose, buffers, light, overlay);
        } else if (special instanceof Specials.Banner banner) {
            return banner(banner, (BannerPatternLayers) argument, pose, buffers, light, overlay);
        } else if (special instanceof Specials.Shield) {
            return shield((DataComponentMap) argument, pose, buffers, light, overlay, foil);
        } else if (special instanceof Specials.Trident) {
            TridentModel model = (TridentModel) PARTS.computeIfAbsent(Specials.Trident.class, k -> new TridentModel(layer(ModelLayers.TRIDENT)));
            VertexConsumer consumer = ItemRenderer.getFoilBufferDirect(buffers, model.renderType(TridentModel.TEXTURE), false, foil);
            model.renderToBuffer(pose, consumer, light, overlay);
            return true;
        } else if (special instanceof Specials.Conduit) {
            layer(ModelLayers.CONDUIT_SHELL).render(pose, ConduitRenderer.SHELL_TEXTURE.buffer(buffers, RenderType::entitySolid), light, overlay);
            return true;
        } else if (special instanceof Specials.Bell) {
            ModelPart root = layer(ModelLayers.BELL);
            ModelPart body = root.getChild("bell_body");
            body.xRot = 0.0F;
            body.zRot = 0.0F;
            root.render(pose, BellRenderer.BELL_RESOURCE_LOCATION.buffer(buffers, RenderType::entitySolid), light, overlay);
            return true;
        } else if (special instanceof Specials.Book book) {
            return book(book, pose, buffers, light, overlay);
        } else if (special instanceof Specials.Head head) {
            return head(head, pose, buffers, light);
        } else if (special instanceof Specials.PlayerHead) {
            return playerHead((ResolvableProfile) argument, stack, pose, buffers, light);
        } else if (special instanceof Specials.DecoratedPot) {
            DecoratedPotBlockEntity pot = new DecoratedPotBlockEntity(BlockPos.ZERO, Blocks.DECORATED_POT.defaultBlockState());
            pot.setFromItem(stack);
            Minecraft.getInstance().getBlockEntityRenderDispatcher().renderItem(pot, pose, buffers, light, overlay);
            return true;
        } else if (special instanceof Specials.EndCube cube) {
            endCube(cube, pose, buffers);
            return true;
        } else if (special instanceof Specials.CopperGolemStatue) {
            // the statue's own 1.21.1 item renderer (VanillaBackport) draws it with its own transform; see FfItemRenderer
            IClientItemExtensions.of(stack).getCustomRenderer().renderByItem(stack, context, pose, buffers, light, overlay);
            return true;
        }
        return false;
    }

    /** Native ChestSpecialRenderer: ChestModel.setupAnim(openness) with the chest sheet sprite of "texture". */
    private static boolean chest(Specials.Chest chest, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        ModelLayerLocation location = chest.chestType() == ChestType.LEFT ? ModelLayers.DOUBLE_CHEST_LEFT
            : chest.chestType() == ChestType.RIGHT ? ModelLayers.DOUBLE_CHEST_RIGHT : ModelLayers.CHEST;
        ModelPart root = layer(location);
        ModelPart lid = root.getChild("lid");
        ModelPart lock = root.getChild("lock");
        lid.xRot = -(chest.openness() * (float) (Math.PI / 2));
        lock.xRot = lid.xRot;
        Material material = new Material(Sheets.CHEST_SHEET, chest.texture().withPrefix("entity/chest/"));
        root.render(pose, material.buffer(buffers, RenderType::entityCutout), light, overlay);
        return true;
    }

    /** Native ShulkerBoxSpecialRenderer: lid raised and turned by openness. */
    @SuppressWarnings({"rawtypes"})
    private static boolean shulker(Specials.ShulkerBox shulker, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        ShulkerModel model = (ShulkerModel) PARTS.computeIfAbsent(Specials.ShulkerBox.class, k -> new ShulkerModel<>(layer(ModelLayers.SHULKER)));
        ModelPart lid = model.getLid();
        float progress = shulker.openness();
        lid.setPos(0.0F, 24.0F - progress * 0.5F * 16.0F, 0.0F);
        lid.yRot = 270.0F * progress * (float) (Math.PI / 180.0);
        Material material = new Material(Sheets.SHULKER_SHEET, shulker.texture().withPrefix("entity/shulker/"));
        model.renderToBuffer(pose, material.buffer(buffers, RenderType::entityCutoutNoCull), light, overlay);
        return true;
    }

    /**
     * Native BannerSpecialRenderer. The current game's banner geometry sits 12 pixels lower (standing) or 11.5 higher and
     * 10.5 further out (wall, no pole) than 1.21.1's single banner layer, which is moved there.
     */
    private static boolean banner(Specials.Banner banner, @Nullable BannerPatternLayers patterns, PoseStack pose, MultiBufferSource buffers,
                                  int light, int overlay) {
        ModelPart root = layer(ModelLayers.BANNER);
        ModelPart flag = root.getChild("flag");
        ModelPart pole = root.getChild("pole");
        ModelPart bar = root.getChild("bar");
        boolean wall = banner.attachment() == Specials.Attachment.WALL;
        pose.pushPose();
        if (wall) {
            pose.translate(0.0F, 11.5F * PIXEL, 10.5F * PIXEL);
        } else {
            pose.translate(0.0F, -12.0F * PIXEL, 0.0F);
        }
        VertexConsumer base = ModelBakery.BANNER_BASE.buffer(buffers, RenderType::entitySolid);
        if (!wall) {
            pole.visible = true;
            pole.render(pose, base, light, overlay);
        }
        bar.render(pose, base, light, overlay);
        flag.xRot = (-0.0125F + 0.01F * Mth.cos(0.0F)) * (float) Math.PI;
        flag.y = -32.0F;
        BannerRenderer.renderPatterns(pose, buffers, light, overlay, flag, ModelBakery.BANNER_BASE, true, banner.color(),
            Objects.requireNonNullElse(patterns, BannerPatternLayers.EMPTY));
        pose.popPose();
        return true;
    }

    /** Native ShieldSpecialRenderer (the definition carries the 1, -1, -1 scale 1.21.1 applied in code). */
    private static boolean shield(@Nullable DataComponentMap components, PoseStack pose, MultiBufferSource buffers, int light, int overlay,
                                  boolean foil) {
        ShieldModel model = (ShieldModel) PARTS.computeIfAbsent(Specials.Shield.class, k -> new ShieldModel(layer(ModelLayers.SHIELD)));
        BannerPatternLayers patterns = components != null ? components.getOrDefault(DataComponents.BANNER_PATTERNS, BannerPatternLayers.EMPTY)
            : BannerPatternLayers.EMPTY;
        DyeColor baseColor = components != null ? components.get(DataComponents.BASE_COLOR) : null;
        boolean hasPatterns = !patterns.layers().isEmpty() || baseColor != null;
        Material material = hasPatterns ? ModelBakery.SHIELD_BASE : ModelBakery.NO_PATTERN_SHIELD;
        VertexConsumer consumer = material.sprite().wrap(ItemRenderer.getFoilBufferDirect(buffers, model.renderType(material.atlasLocation()), true, foil));
        model.handle().render(pose, consumer, light, overlay);
        if (hasPatterns) {
            BannerRenderer.renderPatterns(pose, buffers, light, overlay, model.plate(), material, false,
                Objects.requireNonNullElse(baseColor, DyeColor.WHITE), patterns, foil);
        } else {
            model.plate().render(pose, consumer, light, overlay);
        }
        return true;
    }

    /** Native BookSpecialRenderer / BookModel.setupAnim(State): open angle in degrees, both page flips. */
    private static boolean book(Specials.Book book, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        ModelPart root = layer(ModelLayers.BOOK);
        float openness = book.openAngle() * (float) (Math.PI / 180.0);
        ModelPart leftLid = root.getChild("left_lid");
        ModelPart rightLid = root.getChild("right_lid");
        ModelPart leftPages = root.getChild("left_pages");
        ModelPart rightPages = root.getChild("right_pages");
        ModelPart flipPage1 = root.getChild("flip_page1");
        ModelPart flipPage2 = root.getChild("flip_page2");
        leftLid.yRot = (float) Math.PI + openness;
        rightLid.yRot = -openness;
        leftPages.yRot = openness;
        rightPages.yRot = -openness;
        flipPage1.yRot = openness - openness * 2.0F * book.page1();
        flipPage2.yRot = openness - openness * 2.0F * book.page2();
        leftPages.x = Mth.sin(openness);
        rightPages.x = Mth.sin(openness);
        flipPage1.x = Mth.sin(openness);
        flipPage2.x = Mth.sin(openness);
        root.render(pose, EnchantTableRenderer.BOOK_LOCATION.buffer(buffers, RenderType::entitySolid), light, overlay);
        return true;
    }

    /** Native SkullSpecialRenderer: the kind's model (yaw 0, the definition turns it) and an optional texture. */
    private static boolean head(Specials.Head head, PoseStack pose, MultiBufferSource buffers, int light) {
        SkullModelBase model = skulls().get(head.kind());
        if (model == null) {
            return false;
        }
        RenderType type = head.textureOverride()
            .map(t -> RenderType.entityCutoutNoCullZOffset(t.withPath(p -> "textures/entity/" + p + ".png")))
            .orElseGet(() -> SkullBlockRenderer.getRenderType(head.kind(), null));
        model.setupAnim(head.animation(), 0.0F, 0.0F);
        model.renderToBuffer(pose, buffers.getBuffer(type), light, OverlayTexture.NO_OVERLAY);
        return true;
    }

    /** Native PlayerHeadSpecialRenderer: the profile's skin (resolved as 1.21.1's item renderer does). */
    private static boolean playerHead(@Nullable ResolvableProfile profile, ItemStack stack, PoseStack pose, MultiBufferSource buffers, int light) {
        SkullModelBase model = skulls().get(SkullBlock.Types.PLAYER);
        if (model == null) {
            return false;
        }
        if (profile != null && !profile.isResolved()) {
            stack.remove(DataComponents.PROFILE);
            profile.resolve().thenAcceptAsync(resolved -> stack.set(DataComponents.PROFILE, resolved), Minecraft.getInstance());
            profile = null;
        }
        model.setupAnim(0.0F, 0.0F, 0.0F);
        model.renderToBuffer(pose, buffers.getBuffer(SkullBlockRenderer.getRenderType(SkullBlock.Types.PLAYER, profile)), light,
            OverlayTexture.NO_OVERLAY);
        return true;
    }

    /** Native EndCubeSpecialRenderer: all six faces of the unit cube with the end portal or gateway effect. */
    private static void endCube(Specials.EndCube cube, PoseStack pose, MultiBufferSource buffers) {
        RenderType type = cube.effect() == Specials.EndEffect.GATEWAY ? RenderType.endGateway() : RenderType.endPortal();
        VertexConsumer consumer = buffers.getBuffer(type);
        Matrix4f m = pose.last().pose();
        face(m, consumer, 0.0F, 1.0F, 0.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F);
        face(m, consumer, 0.0F, 1.0F, 1.0F, 0.0F, 0.0F, 0.0F, 0.0F, 0.0F);
        face(m, consumer, 1.0F, 1.0F, 1.0F, 0.0F, 0.0F, 1.0F, 1.0F, 0.0F);
        face(m, consumer, 0.0F, 0.0F, 0.0F, 1.0F, 0.0F, 1.0F, 1.0F, 0.0F);
        face(m, consumer, 0.0F, 1.0F, 0.0F, 0.0F, 0.0F, 0.0F, 1.0F, 1.0F);
        face(m, consumer, 0.0F, 1.0F, 1.0F, 1.0F, 1.0F, 1.0F, 0.0F, 0.0F);
    }

    private static void face(Matrix4f m, VertexConsumer consumer, float x0, float x1, float y0, float y1, float z0, float z1, float z2, float z3) {
        consumer.addVertex(m, x0, y0, z0);
        consumer.addVertex(m, x1, y0, z1);
        consumer.addVertex(m, x1, y1, z2);
        consumer.addVertex(m, x0, y1, z3);
    }

    /** The statue keeps its own renderer's transform. */
    public static boolean ownTransform(Specials.Special special) {
        return special instanceof Specials.CopperGolemStatue;
    }
}
