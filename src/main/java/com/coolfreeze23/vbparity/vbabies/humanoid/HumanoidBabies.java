package com.coolfreeze23.vbparity.vbabies.humanoid;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.variants.client.BabyRendering;
import java.util.function.Function;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.DrownedRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HuskRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.client.renderer.entity.PiglinRenderer;
import net.minecraft.client.renderer.entity.VillagerRenderer;
import net.minecraft.client.renderer.entity.ZombieRenderer;
import net.minecraft.client.renderer.entity.ZombieVillagerRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import org.jetbrains.annotations.Nullable;

/**
 * CL-11 humanoid babies (native AgeableMobRenderer / HumanoidMobRenderer: dedicated baby model, baby texture, baby
 * armour set, no baby scaling): zombie, husk, drowned, zombie villager, piglin, zombified piglin, villager.
 * Piglin brutes are never babies (native PiglinRenderer gives them the piglin baby model all the same).
 */
public final class HumanoidBabies {
    private HumanoidBabies() {
    }

    public static boolean on() {
        return ParityConfig.NATIVE_BABY_MODELS.get();
    }

    private static ResourceLocation tex(String path) {
        return ResourceLocation.withDefaultNamespace("textures/entity/" + path + ".png");
    }

    private static <M extends HumanoidModel<?>> NativeBabyHumanoid.BabyArmor armor(EntityRendererProvider.Context context,
                                                                                HumanoidBabyLayers.ArmorLayers layers, Function<ModelPart, M> factory) {
        return new NativeBabyHumanoid.BabyArmor(factory.apply(context.bakeLayer(layers.head())), factory.apply(context.bakeLayer(layers.chest())),
            factory.apply(context.bakeLayer(layers.legs())), factory.apply(context.bakeLayer(layers.feet())));
    }

    private static BabyRendering.Kit kit(EntityModel<?> model, Function<LivingEntity, ResourceLocation> texture, boolean skipScale,
                                         @Nullable EntityType<?> onlyType) {
        return new BabyRendering.Kit() {
            private boolean applies(LivingEntity entity) {
                return entity.isBaby() && (onlyType == null || entity.getType() == onlyType) && on();
            }

            @Override
            public EntityModel<?> select(LivingEntity entity, EntityModel<?> current, float partialTick) {
                return this.applies(entity) ? model : null;
            }

            @Override
            public ResourceLocation texture(LivingEntity entity) {
                return this.applies(entity) ? texture.apply(entity) : null;
            }

            @Override
            public boolean skipScale(LivingEntity entity) {
                return skipScale && this.applies(entity);
            }
        };
    }

    @Nullable
    public static BabyRendering.Kit create(LivingEntityRenderer<?, ?> renderer, EntityRendererProvider.Context context) {
        Class<?> type = renderer.getClass();
        if (type == ZombieRenderer.class) {
            return kit(new BabyZombieModel(context.bakeLayer(HumanoidBabyLayers.ZOMBIE))
                    .withArmor(armor(context, HumanoidBabyLayers.ZOMBIE_ARMOR, BabyZombieModel::new)),
                e -> tex("zombie/zombie_baby"), false, null);
        } else if (type == HuskRenderer.class) {
            // Native HuskRenderer has no 1.0625 scale; the baby husk is the plain baby zombie mesh.
            return kit(new BabyZombieModel(context.bakeLayer(HumanoidBabyLayers.HUSK))
                    .withArmor(armor(context, HumanoidBabyLayers.HUSK_ARMOR, BabyZombieModel::new)),
                e -> tex("zombie/husk_baby"), true, null);
        } else if (type == DrownedRenderer.class) {
            return kit(new BabyDrownedModel(context.bakeLayer(HumanoidBabyLayers.DROWNED))
                    .withArmor(armor(context, HumanoidBabyLayers.DROWNED_ARMOR, BabyDrownedModel::new)),
                e -> tex("zombie/drowned_baby"), false, null);
        } else if (type == ZombieVillagerRenderer.class) {
            return kit(new BabyZombieVillagerModel(context.bakeLayer(HumanoidBabyLayers.ZOMBIE_VILLAGER))
                    .withArmor(armor(context, HumanoidBabyLayers.ZOMBIE_VILLAGER_ARMOR, BabyZombieVillagerModel::new)),
                e -> tex("zombie_villager/zombie_villager_baby"), false, null);
        } else if (type == PiglinRenderer.class) {
            // 1.21.1 draws piglins, brutes and zombified piglins with PiglinRenderer; one renderer instance per type.
            BabyPiglinModel piglin = new BabyPiglinModel(context.bakeLayer(HumanoidBabyLayers.PIGLIN))
                .withArmor(armor(context, HumanoidBabyLayers.PIGLIN_ARMOR, BabyPiglinModel::new));
            BabyPiglinModel zombified = new BabyPiglinModel(context.bakeLayer(HumanoidBabyLayers.ZOMBIFIED_PIGLIN))
                .withArmor(armor(context, HumanoidBabyLayers.ZOMBIFIED_PIGLIN_ARMOR, BabyPiglinModel::new));
            return new BabyRendering.Kit() {
                private boolean applies(LivingEntity entity) {
                    return entity.isBaby() && on() && (entity.getType() == EntityType.PIGLIN || entity.getType() == EntityType.ZOMBIFIED_PIGLIN
                        || entity.getType() == EntityType.PIGLIN_BRUTE);
                }

                @Override
                public EntityModel<?> select(LivingEntity entity, EntityModel<?> current, float partialTick) {
                    return this.applies(entity) ? (entity.getType() == EntityType.ZOMBIFIED_PIGLIN ? zombified : piglin) : null;
                }

                @Override
                public ResourceLocation texture(LivingEntity entity) {
                    if (!this.applies(entity)) {
                        return null;
                    }
                    return entity.getType() == EntityType.ZOMBIFIED_PIGLIN ? tex("piglin/zombified_piglin_baby")
                        : entity.getType() == EntityType.PIGLIN_BRUTE ? tex("piglin/piglin_brute") : tex("piglin/piglin_baby");
                }
            };
        } else if (type == VillagerRenderer.class) {
            // Native: no 0.9375 renderer scale for the baby (the adult's 0.9375 is baked into its mesh).
            return kit(new BabyVillagerModel(context.bakeLayer(HumanoidBabyLayers.VILLAGER)), e -> tex("villager/villager_baby"), true, null);
        }
        return null;
    }
}
