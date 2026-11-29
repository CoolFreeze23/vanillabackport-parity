package com.coolfreeze23.vbparity.vbabies;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.variants.client.BabyRendering;
import com.coolfreeze23.vbparity.vbabies.model.BabyArmadilloModel;
import com.coolfreeze23.vbparity.vbabies.model.BabyBeeModel;
import com.coolfreeze23.vbparity.vbabies.model.BabyCamelModel;
import com.coolfreeze23.vbparity.vbabies.model.BabyGoatModel;
import com.coolfreeze23.vbparity.vbabies.model.BabyHoglinModel;
import com.coolfreeze23.vbparity.vbabies.model.BabyOcelotModel;
import com.coolfreeze23.vbparity.vbabies.model.BabyPandaModel;
import com.coolfreeze23.vbparity.vbabies.model.BabyPolarBearModel;
import com.coolfreeze23.vbparity.vbabies.model.BabyStriderModel;
import com.coolfreeze23.vbparity.vbabies.model.BabyTurtleModel;
import java.util.Locale;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.ArmadilloRenderer;
import net.minecraft.client.renderer.entity.BeeRenderer;
import net.minecraft.client.renderer.entity.CamelRenderer;
import net.minecraft.client.renderer.entity.GoatRenderer;
import net.minecraft.client.renderer.entity.HoglinRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.OcelotRenderer;
import net.minecraft.client.renderer.entity.PandaRenderer;
import net.minecraft.client.renderer.entity.PolarBearRenderer;
import net.minecraft.client.renderer.entity.StriderRenderer;
import net.minecraft.client.renderer.entity.TurtleRenderer;
import net.minecraft.client.renderer.entity.ZoglinRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Bee;
import net.minecraft.world.entity.animal.Panda;
import net.minecraft.world.entity.monster.Strider;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import org.jetbrains.annotations.Nullable;

/**
 * CL-11 native baby models (native AgeableMobRenderer: a dedicated baby model and baby texture, no baby scaling):
 * goat, panda, hoglin, zoglin, strider, turtle, polar bear, bee, ocelot, camel, armadillo.
 * (Baby squid, glow squid and dolphin are animals/water.)
 */
@EventBusSubscriber(modid = "vbparity", bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class BabiesA {
    private BabiesA() {
    }

    public static final ModelLayerLocation GOAT = layer("goat_baby");
    public static final ModelLayerLocation PANDA = layer("panda_baby");
    public static final ModelLayerLocation HOGLIN = layer("hoglin_baby");
    public static final ModelLayerLocation STRIDER = layer("strider_baby");
    public static final ModelLayerLocation TURTLE = layer("turtle_baby");
    public static final ModelLayerLocation POLAR_BEAR = layer("polar_bear_baby");
    public static final ModelLayerLocation BEE = layer("bee_baby");
    public static final ModelLayerLocation OCELOT = layer("ocelot_baby");
    public static final ModelLayerLocation CAMEL = layer("camel_baby");
    public static final ModelLayerLocation ARMADILLO = layer("armadillo_baby");

    private static ModelLayerLocation layer(String name) {
        return new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath("vbparity", name), "main");
    }

    @SubscribeEvent
    public static void registerLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(GOAT, BabyGoatModel::createBodyLayer);
        event.registerLayerDefinition(PANDA, BabyPandaModel::createBodyLayer);
        event.registerLayerDefinition(HOGLIN, BabyHoglinModel::createBodyLayer);
        event.registerLayerDefinition(STRIDER, BabyStriderModel::createBodyLayer);
        event.registerLayerDefinition(TURTLE, BabyTurtleModel::createBodyLayer);
        event.registerLayerDefinition(POLAR_BEAR, BabyPolarBearModel::createBodyLayer);
        event.registerLayerDefinition(BEE, BabyBeeModel::createBodyLayer);
        event.registerLayerDefinition(OCELOT, BabyOcelotModel::createBodyLayer);
        event.registerLayerDefinition(CAMEL, BabyCamelModel::createBodyLayer);
        event.registerLayerDefinition(ARMADILLO, BabyArmadilloModel::createBodyLayer);
    }

    private static ResourceLocation tex(String path) {
        return ResourceLocation.withDefaultNamespace("textures/entity/" + path + ".png");
    }

    /** A kit that shows {@code model} with {@code texture} for babies while the switch is on. */
    static BabyRendering.Kit baby(EntityModel<?> model, Function<LivingEntity, ResourceLocation> texture, boolean skipScale) {
        return new BabyRendering.Kit() {
            @Override
            public EntityModel<?> select(LivingEntity entity, EntityModel<?> current, float partialTick) {
                return entity.isBaby() && ParityConfig.NATIVE_BABY_MODELS.get() ? model : null;
            }

            @Override
            public ResourceLocation texture(LivingEntity entity) {
                return entity.isBaby() && ParityConfig.NATIVE_BABY_MODELS.get() ? texture.apply(entity) : null;
            }

            @Override
            public boolean skipScale(LivingEntity entity) {
                return skipScale && entity.isBaby() && ParityConfig.NATIVE_BABY_MODELS.get();
            }
        };
    }

    @Nullable
    public static BabyRendering.Kit create(LivingEntityRenderer<?, ?> renderer, EntityRendererProvider.Context context, EntityModel<?> vanillaModel) {
        Class<?> type = renderer.getClass();
        if (type == GoatRenderer.class) {
            return baby(new BabyGoatModel(context.bakeLayer(GOAT)), e -> tex("goat/goat_baby"), false);
        } else if (type == PandaRenderer.class) {
            return baby(new BabyPandaModel(context.bakeLayer(PANDA)), e -> {
                Panda.Gene gene = ((Panda) e).getVariant();
                return tex("panda/" + (gene == Panda.Gene.NORMAL ? "" : gene.getSerializedName().toLowerCase(Locale.ROOT) + "_") + "panda_baby");
            }, false);
        } else if (type == HoglinRenderer.class) {
            return baby(new BabyHoglinModel<net.minecraft.world.entity.monster.hoglin.Hoglin>(context.bakeLayer(HOGLIN)), e -> tex("hoglin/hoglin_baby"), false);
        } else if (type == ZoglinRenderer.class) {
            return baby(new BabyHoglinModel<net.minecraft.world.entity.monster.Zoglin>(context.bakeLayer(HOGLIN)), e -> tex("hoglin/zoglin_baby"), false);
        } else if (type == StriderRenderer.class) {
            return baby(new BabyStriderModel(context.bakeLayer(STRIDER)),
                e -> tex(((Strider) e).isSuffocating() ? "strider/strider_cold_baby" : "strider/strider_baby"), true);
        } else if (type == TurtleRenderer.class) {
            return baby(new BabyTurtleModel(context.bakeLayer(TURTLE)), e -> tex("turtle/turtle_baby"), false);
        } else if (type == PolarBearRenderer.class) {
            return baby(new BabyPolarBearModel(context.bakeLayer(POLAR_BEAR)), e -> tex("bear/polarbear_baby"), true);
        } else if (type == ArmadilloRenderer.class) {
            return baby(new BabyArmadilloModel(context.bakeLayer(ARMADILLO)), e -> tex("armadillo/armadillo_baby"), false);
        } else if (type == CamelRenderer.class) {
            return baby(new BabyCamelModel(context.bakeLayer(CAMEL)), e -> tex("camel/camel_baby"), false);
        } else if (type == OcelotRenderer.class) {
            return baby(new BabyOcelotModel(context.bakeLayer(OCELOT)), e -> tex("cat/ocelot_baby"), false);
        } else if (type == BeeRenderer.class) {
            return baby(new BabyBeeModel(context.bakeLayer(BEE)), e -> {
                Bee bee = (Bee) e;
                return tex("bee/bee" + (bee.isAngry() ? "_angry" : "") + (bee.hasNectar() ? "_nectar" : "") + "_baby");
            }, false);
        }
        return null;
    }
}
