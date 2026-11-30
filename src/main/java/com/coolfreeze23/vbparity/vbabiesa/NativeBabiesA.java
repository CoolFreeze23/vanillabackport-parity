package com.coolfreeze23.vbparity.vbabiesa;

import com.coolfreeze23.vbparity.rng.client.BabyZombieHorseModel;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.variants.client.BabyRendering;
import com.coolfreeze23.vbparity.vbabiesa.model.BabyAxolotlModel;
import com.coolfreeze23.vbparity.vbabiesa.model.BabyDonkeyModel;
import com.coolfreeze23.vbparity.vbabiesa.model.BabyFoxModel;
import com.coolfreeze23.vbparity.vbabiesa.model.BabyLlamaModel;
import com.coolfreeze23.vbparity.vbabiesa.model.SniffletModel;
import java.util.function.Function;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.renderer.entity.AxolotlRenderer;
import net.minecraft.client.renderer.entity.ChestedHorseRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.FoxRenderer;
import net.minecraft.client.renderer.entity.HorseRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.LlamaRenderer;
import net.minecraft.client.renderer.entity.SnifferRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.Fox;
import net.minecraft.world.entity.animal.axolotl.Axolotl;
import net.minecraft.world.entity.animal.horse.Horse;
import net.minecraft.world.entity.animal.horse.Llama;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import org.jetbrains.annotations.Nullable;

/**
 * CL-11 native baby models, part A (native AgeableMobRenderer: a dedicated baby model and baby texture, no renderer
 * baby scaling): horse, skeleton horse, donkey, mule, llama, trader llama, fox, axolotl, sniffer (snifflet).
 * The zombie horse foal is {@code rng.client.BabyZombieHorseModel}; horse and skeleton horse foals use the same native
 * BabyHorseModel (native registers the same mesh for all three).
 */
@EventBusSubscriber(modid = "vbparity", bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class NativeBabiesA {
    private NativeBabiesA() {
    }

    public static final ModelLayerLocation HORSE = layer("horse_baby", "main");
    public static final ModelLayerLocation SKELETON_HORSE = layer("skeleton_horse_baby", "main");
    public static final ModelLayerLocation DONKEY = layer("donkey_baby", "main");
    public static final ModelLayerLocation MULE = layer("mule_baby", "main");
    public static final ModelLayerLocation LLAMA = layer("llama_baby", "main");
    public static final ModelLayerLocation LLAMA_DECOR = layer("llama_baby", "decor");
    public static final ModelLayerLocation TRADER_LLAMA = layer("trader_llama_baby", "main");
    public static final ModelLayerLocation FOX = layer("fox_baby", "main");
    public static final ModelLayerLocation AXOLOTL = layer("axolotl_baby", "main");
    public static final ModelLayerLocation SNIFFER = layer("sniffer_baby", "main");

    public static final ResourceLocation TRADER_LLAMA_BABY_DECOR = ResourceLocation.withDefaultNamespace("textures/entity/equipment/llama_body/trader_llama_baby.png");

    private static ModelLayerLocation layer(String name, String part) {
        return new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath("vbparity", name), part);
    }

    @SubscribeEvent
    public static void registerLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(HORSE, BabyZombieHorseModel::createBodyLayer);
        event.registerLayerDefinition(SKELETON_HORSE, BabyZombieHorseModel::createBodyLayer);
        event.registerLayerDefinition(DONKEY, BabyDonkeyModel::createBabyLayer);
        event.registerLayerDefinition(MULE, BabyDonkeyModel::createBabyLayer);
        event.registerLayerDefinition(LLAMA, () -> BabyLlamaModel.createBodyLayer(CubeDeformation.NONE));
        event.registerLayerDefinition(LLAMA_DECOR, () -> BabyLlamaModel.createBodyLayer(new CubeDeformation(0.2F)));
        event.registerLayerDefinition(TRADER_LLAMA, () -> BabyLlamaModel.createBodyLayer(CubeDeformation.NONE));
        event.registerLayerDefinition(FOX, BabyFoxModel::createBodyLayer);
        event.registerLayerDefinition(AXOLOTL, BabyAxolotlModel::createBodyLayer);
        event.registerLayerDefinition(SNIFFER, SniffletModel::createBodyLayer);
    }

    private static ResourceLocation tex(String path) {
        return ResourceLocation.withDefaultNamespace("textures/entity/" + path + ".png");
    }

    public static boolean on(LivingEntity entity) {
        return entity.isBaby() && ParityConfig.NATIVE_BABY_MODELS.get();
    }

    private static BabyRendering.Kit baby(EntityModel<?> model, Function<LivingEntity, ResourceLocation> texture, boolean skipScale) {
        return new BabyRendering.Kit() {
            @Override
            public EntityModel<?> select(LivingEntity entity, EntityModel<?> current, float partialTick) {
                return on(entity) ? model : null;
            }

            @Override
            public ResourceLocation texture(LivingEntity entity) {
                return on(entity) ? texture.apply(entity) : null;
            }

            @Override
            public boolean skipScale(LivingEntity entity) {
                return skipScale && on(entity);
            }
        };
    }

    /** The kit for the skeleton horse foal (UndeadHorseRenderer is shared with the zombie horse kit in BabyRendering). */
    public static BabyRendering.Kit skeletonHorse(EntityRendererProvider.Context context) {
        return baby(new BabyZombieHorseModel(context.bakeLayer(SKELETON_HORSE)), e -> tex("horse/horse_skeleton_baby"), false);
    }

    @Nullable
    public static BabyRendering.Kit create(LivingEntityRenderer<?, ?> renderer, EntityRendererProvider.Context context, EntityModel<?> vanillaModel) {
        Class<?> type = renderer.getClass();
        if (type == HorseRenderer.class) {
            return baby(new BabyZombieHorseModel(context.bakeLayer(HORSE)),
                e -> tex("horse/horse_" + horseVariant((Horse) e) + "_baby"), true);
        } else if (type == ChestedHorseRenderer.class) {
            BabyDonkeyModel donkey = new BabyDonkeyModel(context.bakeLayer(DONKEY));
            BabyDonkeyModel mule = new BabyDonkeyModel(context.bakeLayer(MULE));
            return new BabyRendering.Kit() {
                @Override
                public EntityModel<?> select(LivingEntity entity, EntityModel<?> current, float partialTick) {
                    if (!on(entity)) {
                        return null;
                    }
                    return entity.getType() == EntityType.MULE ? mule : entity.getType() == EntityType.DONKEY ? donkey : null;
                }

                @Override
                public ResourceLocation texture(LivingEntity entity) {
                    if (!on(entity)) {
                        return null;
                    }
                    return entity.getType() == EntityType.MULE ? tex("horse/mule_baby") : entity.getType() == EntityType.DONKEY ? tex("horse/donkey_baby") : null;
                }

                @Override
                public boolean skipScale(LivingEntity entity) {
                    return on(entity) && (entity.getType() == EntityType.MULE || entity.getType() == EntityType.DONKEY);
                }
            };
        } else if (type == LlamaRenderer.class) {
            // Llama and trader llama share LlamaRenderer; native bakes llama_baby and trader_llama_baby from the same mesh.
            BabyLlamaModel llama = new BabyLlamaModel(context.bakeLayer(LLAMA));
            BabyLlamaModel trader = new BabyLlamaModel(context.bakeLayer(TRADER_LLAMA));
            return new BabyRendering.Kit() {
                @Override
                public EntityModel<?> select(LivingEntity entity, EntityModel<?> current, float partialTick) {
                    return on(entity) ? (entity.getType() == EntityType.TRADER_LLAMA ? trader : llama) : null;
                }

                @Override
                public ResourceLocation texture(LivingEntity entity) {
                    return on(entity) ? tex("llama/llama_" + ((Llama) entity).getVariant().getSerializedName() + "_baby") : null;
                }
            };
        } else if (type == FoxRenderer.class) {
            return baby(new BabyFoxModel(context.bakeLayer(FOX)), e -> {
                Fox fox = (Fox) e;
                String variant = fox.getVariant() == Fox.Type.SNOW ? "fox_snow" : "fox";
                return tex("fox/" + variant + (fox.isSleeping() ? "_sleep" : "") + "_baby");
            }, false);
        } else if (type == AxolotlRenderer.class) {
            return baby(new BabyAxolotlModel(context.bakeLayer(AXOLOTL)),
                e -> tex("axolotl/axolotl_" + ((Axolotl) e).getVariant().getName() + "_baby"), false);
        } else if (type == SnifferRenderer.class) {
            return baby(new SniffletModel(context.bakeLayer(SNIFFER)), e -> tex("sniffer/snifflet"), false);
        }
        return null;
    }

    private static String horseVariant(Horse horse) {
        return switch (horse.getVariant()) {
            case WHITE -> "white";
            case CREAMY -> "creamy";
            case CHESTNUT -> "chestnut";
            case BROWN -> "brown";
            case BLACK -> "black";
            case GRAY -> "gray";
            case DARK_BROWN -> "darkbrown";
        };
    }

    /** Native HorseMarkingLayer baby texture for a 1.21.1 markings texture, or null for a texture native has no baby for. */
    @Nullable
    public static ResourceLocation babyMarkings(ResourceLocation adult) {
        String path = adult.getPath();
        if (!adult.getNamespace().equals("minecraft") || !path.startsWith("textures/entity/horse/horse_markings_") || !path.endsWith(".png")) {
            return null;
        }
        return ResourceLocation.withDefaultNamespace(path.substring(0, path.length() - 4) + "_baby.png");
    }
}
