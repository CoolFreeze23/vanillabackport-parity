package com.coolfreeze23.vbparity.vbabies.humanoid;

import java.util.Set;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/**
 * CL-11 humanoid babies: the native 26.2 baby meshes (BabyZombieModel, BabyDrownedModel, BabyZombieVillagerModel,
 * BabyPiglinModel, BabyZombifiedPiglinModel, BabyVillagerModel) and the native baby armour meshes
 * (HumanoidModel.createBabyArmorMesh, per slot as in HumanoidModel.createArmorMeshSet; piglins via
 * AbstractPiglinModel.createBabyArmorMeshSet), copied exactly. Layer names match native ({@code vbparity:<native name>}).
 */
@EventBusSubscriber(modid = "vbparity", bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class HumanoidBabyLayers {
    private HumanoidBabyLayers() {
    }

    /** LayerDefinitions.BABY_OUTER/INNER_ARMOR_DEFORMATION and the piglin ones. */
    static final CubeDeformation BABY_OUTER_ARMOR_DEFORMATION = new CubeDeformation(-0.1F, 0.5F, 0.3F);
    static final CubeDeformation BABY_INNER_ARMOR_DEFORMATION = new CubeDeformation(-0.1F, 0.3F, 0.3F);
    static final CubeDeformation BABY_PIGLIN_INNER_ARMOR_DEFORMATION = new CubeDeformation(0.7F);
    static final CubeDeformation BABY_PIGLIN_OUTER_ARMOR_DEFORMATION = new CubeDeformation(0.7F);

    public static final ModelLayerLocation ZOMBIE = layer("zombie_baby", "main");
    public static final ModelLayerLocation HUSK = layer("husk_baby", "main");
    public static final ModelLayerLocation DROWNED = layer("drowned_baby", "main");
    public static final ModelLayerLocation DROWNED_OUTER = layer("drowned_baby", "outer");
    public static final ModelLayerLocation ZOMBIE_VILLAGER = layer("zombie_villager_baby", "main");
    public static final ModelLayerLocation ZOMBIE_VILLAGER_NO_HAT = layer("zombie_villager_baby_no_hat", "main");
    public static final ModelLayerLocation PIGLIN = layer("piglin_baby", "main");
    public static final ModelLayerLocation ZOMBIFIED_PIGLIN = layer("zombified_piglin_baby", "main");
    public static final ModelLayerLocation VILLAGER = layer("villager_baby", "main");
    public static final ModelLayerLocation VILLAGER_NO_HAT = layer("villager_baby_no_hat", "main");
    public static final ArmorLayers ZOMBIE_ARMOR = armor("zombie_baby");
    public static final ArmorLayers HUSK_ARMOR = armor("husk_baby");
    public static final ArmorLayers DROWNED_ARMOR = armor("drowned_baby");
    public static final ArmorLayers ZOMBIE_VILLAGER_ARMOR = armor("zombie_villager_baby");
    public static final ArmorLayers PIGLIN_ARMOR = armor("piglin_baby");
    public static final ArmorLayers ZOMBIFIED_PIGLIN_ARMOR = armor("zombified_piglin_baby");

    /** Native ArmorModelSet of layer locations (helmet, chestplate, leggings, boots). */
    public record ArmorLayers(ModelLayerLocation head, ModelLayerLocation chest, ModelLayerLocation legs, ModelLayerLocation feet) {
        public ModelLayerLocation get(EquipmentSlot slot) {
            return switch (slot) {
                case HEAD -> this.head;
                case CHEST -> this.chest;
                case LEGS -> this.legs;
                case FEET -> this.feet;
                default -> throw new IllegalStateException("No model for slot: " + slot);
            };
        }
    }

    private static ModelLayerLocation layer(String name, String layer) {
        return new ModelLayerLocation(ResourceLocation.fromNamespaceAndPath("vbparity", name), layer);
    }

    private static ArmorLayers armor(String name) {
        return new ArmorLayers(layer(name, "helmet"), layer(name, "chestplate"), layer(name, "leggings"), layer(name, "boots"));
    }

    @SubscribeEvent
    public static void registerLayers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        event.registerLayerDefinition(ZOMBIE, () -> zombieBody(CubeDeformation.NONE));
        event.registerLayerDefinition(HUSK, () -> zombieBody(CubeDeformation.NONE));
        event.registerLayerDefinition(DROWNED, () -> zombieBody(CubeDeformation.NONE));
        event.registerLayerDefinition(DROWNED_OUTER, () -> zombieBody(new CubeDeformation(0.25F)));
        event.registerLayerDefinition(ZOMBIE_VILLAGER, () -> LayerDefinition.create(zombieVillagerMesh(), 64, 64));
        event.registerLayerDefinition(ZOMBIE_VILLAGER_NO_HAT, () -> noHat(zombieVillagerMesh()));
        event.registerLayerDefinition(PIGLIN, HumanoidBabyLayers::piglinBody);
        event.registerLayerDefinition(ZOMBIFIED_PIGLIN, HumanoidBabyLayers::piglinBody);
        event.registerLayerDefinition(VILLAGER, () -> LayerDefinition.create(villagerMesh(), 64, 64));
        event.registerLayerDefinition(VILLAGER_NO_HAT, () -> noHat(villagerMesh()));
        for (ArmorLayers set : new ArmorLayers[]{ZOMBIE_ARMOR, HUSK_ARMOR, DROWNED_ARMOR, ZOMBIE_VILLAGER_ARMOR}) {
            registerArmor(event, set, BABY_INNER_ARMOR_DEFORMATION, BABY_OUTER_ARMOR_DEFORMATION, 0.0F, 0.0F, 0.0F, false);
        }
        for (ArmorLayers set : new ArmorLayers[]{PIGLIN_ARMOR, ZOMBIFIED_PIGLIN_ARMOR}) {
            registerArmor(event, set, BABY_PIGLIN_INNER_ARMOR_DEFORMATION, BABY_PIGLIN_OUTER_ARMOR_DEFORMATION, 0.5F, -0.5F, 0.0F, true);
        }
    }

    /** Native HumanoidModel.createArmorMeshSet with BABY_ARMOR_PARTS_PER_SLOT; piglins' removeEars runs after, as native's map(). */
    private static void registerArmor(EntityRenderersEvent.RegisterLayerDefinitions event, ArmorLayers set, CubeDeformation inner,
                                      CubeDeformation outer, float armX, float armY, float armZ, boolean removeEars) {
        event.registerLayerDefinition(set.head(), () -> {
            MeshDefinition mesh = babyArmorMesh(outer, armX, armY, armZ);
            MeshOps.retainPartsAndChildren(mesh.getRoot(), Set.of("head"));
            return LayerDefinition.create(ears(mesh, removeEars), 64, 64);
        });
        event.registerLayerDefinition(set.chest(), () -> {
            MeshDefinition mesh = babyArmorMesh(outer, armX, armY, armZ);
            MeshOps.retainExactParts(mesh.getRoot(), Set.of("body", "left_arm", "right_arm"));
            return LayerDefinition.create(ears(mesh, removeEars), 64, 64);
        });
        event.registerLayerDefinition(set.legs(), () -> {
            MeshDefinition mesh = babyArmorMesh(inner, armX, armY, armZ);
            MeshOps.retainExactParts(mesh.getRoot(), Set.of("left_leg", "right_leg", "waist"));
            return LayerDefinition.create(ears(mesh, removeEars), 64, 64);
        });
        event.registerLayerDefinition(set.feet(), () -> {
            MeshDefinition mesh = babyArmorMesh(outer, armX, armY, armZ);
            MeshOps.retainExactParts(mesh.getRoot(), Set.of("left_foot", "right_foot"));
            return LayerDefinition.create(ears(mesh, removeEars), 64, 64);
        });
    }

    /** AbstractPiglinModel.removeEars. */
    private static MeshDefinition ears(MeshDefinition mesh, boolean removeEars) {
        if (removeEars) {
            PartDefinition head = mesh.getRoot().getChild("head");
            head.addOrReplaceChild("left_ear", CubeListBuilder.create(), PartPose.ZERO);
            head.addOrReplaceChild("right_ear", CubeListBuilder.create(), PartPose.ZERO);
        }
        return mesh;
    }

    /** Native BabyVillagerModel/BabyZombieVillagerModel no-hat layers: the head and everything under it lose their cubes. */
    private static LayerDefinition noHat(MeshDefinition mesh) {
        MeshOps.clearRecursively(MeshOps.clearChild(mesh.getRoot(), "head"));
        return LayerDefinition.create(mesh, 64, 64);
    }

    /** Native BabyZombieModel.createBodyLayer (also BabyDrownedModel and the husk). */
    public static LayerDefinition zombieBody(CubeDeformation g) {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild(
            "body", CubeListBuilder.create().texOffs(16, 16).addBox(-2.0F, -2.5F, -1.0F, 4.0F, 5.0F, 2.0F, g), PartPose.offset(0.0F, 17.5F, 0.0F)
        );
        PartDefinition head = root.addOrReplaceChild(
            "head",
            CubeListBuilder.create()
                .texOffs(3, 3)
                .addBox(-3.0F, -6.25F, -3.0F, 6.0F, 6.0F, 6.0F, new CubeDeformation(0.0F))
                .texOffs(35, 3)
                .addBox(-3.0F, -6.15F, -3.0F, 6.0F, 6.0F, 6.0F, new CubeDeformation(0.25F)),
            PartPose.offset(0.0F, 15.25F, 0.0F)
        );
        head.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
        root.addOrReplaceChild(
            "right_arm", CubeListBuilder.create().texOffs(36, 16).addBox(-1.0F, -0.5F, -1.0F, 2.0F, 5.0F, 2.0F, g), PartPose.offset(-3.0F, 15.5F, 0.0F)
        );
        root.addOrReplaceChild(
            "left_arm", CubeListBuilder.create().texOffs(28, 16).addBox(-1.0F, -0.5F, -1.0F, 2.0F, 5.0F, 2.0F, g), PartPose.offset(3.0F, 15.5F, 0.0F)
        );
        root.addOrReplaceChild(
            "right_leg", CubeListBuilder.create().texOffs(8, 16).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 4.0F, 2.0F, g), PartPose.offset(-1.0F, 20.0F, 0.0F)
        );
        root.addOrReplaceChild(
            "left_leg", CubeListBuilder.create().texOffs(0, 16).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 4.0F, 2.0F, g), PartPose.offset(1.0F, 20.0F, 0.0F)
        );
        return LayerDefinition.create(mesh, 64, 64);
    }

    /** Native BabyZombieVillagerModel.createBodyLayer mesh. */
    private static MeshDefinition zombieVillagerMesh() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild(
            "body",
            CubeListBuilder.create()
                .texOffs(0, 15)
                .addBox(-2.0F, -2.75F, -1.5F, 4.0F, 5.0F, 3.0F)
                .texOffs(16, 22)
                .addBox(-2.0F, -2.75F, -1.5F, 4.0F, 6.0F, 3.0F, new CubeDeformation(0.1F)),
            PartPose.offset(0.0F, 18.75F, 0.0F)
        );
        PartDefinition head = root.addOrReplaceChild(
            "head", CubeListBuilder.create().texOffs(0, 0).addBox(-4.0F, -8.0F, -3.5F, 8.0F, 8.0F, 7.0F), PartPose.offset(0.0F, 16.0F, 0.0F)
        );
        head.addOrReplaceChild(
            "hat",
            CubeListBuilder.create().texOffs(0, 31).addBox(-4.0F, -4.0F, -3.5F, 8.0F, 8.0F, 7.0F, new CubeDeformation(0.3F)),
            PartPose.offset(0.0F, -4.0F, 0.0F)
        );
        head.addOrReplaceChild(
            "hat_rim", CubeListBuilder.create().texOffs(0, 46).addBox(-7.0F, -0.5F, -6.0F, 14.0F, 1.0F, 12.0F), PartPose.offset(0.0F, -4.5F, 0.0F)
        );
        head.addOrReplaceChild("nose", CubeListBuilder.create().texOffs(23, 0).addBox(-1.0F, -1.0F, -0.5F, 2.0F, 2.0F, 1.0F), PartPose.offset(0.0F, -1.0F, -4.0F));
        root.addOrReplaceChild(
            "right_arm",
            CubeListBuilder.create().texOffs(24, 15).addBox(-1.0F, -0.5F, -1.0F, 2.0F, 5.0F, 2.0F, new CubeDeformation(0.0F)),
            PartPose.offset(-3.0F, 15.5F, 0.0F)
        );
        root.addOrReplaceChild(
            "left_arm",
            CubeListBuilder.create().texOffs(16, 15).addBox(-1.0F, -0.5F, -1.0F, 2.0F, 5.0F, 2.0F, new CubeDeformation(0.0F)),
            PartPose.offset(3.0F, 15.5F, 0.0F)
        );
        root.addOrReplaceChild(
            "right_leg", CubeListBuilder.create().texOffs(8, 23).addBox(-1.0F, -0.5F, -1.0F, 2.0F, 3.0F, 2.0F), PartPose.offset(-1.0F, 21.5F, 0.0F)
        );
        root.addOrReplaceChild(
            "left_leg", CubeListBuilder.create().texOffs(0, 23).addBox(-1.0F, -0.5F, -1.0F, 2.0F, 3.0F, 2.0F), PartPose.offset(1.0F, 21.5F, 0.0F)
        );
        return mesh;
    }

    /** Native BabyPiglinModel.createBodyLayer (also BabyZombifiedPiglinModel). */
    public static LayerDefinition piglinBody() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        root.addOrReplaceChild("body", CubeListBuilder.create().texOffs(0, 13).addBox(-3.0F, -3.0F, -1.0F, 6.0F, 5.0F, 3.0F), PartPose.offset(0.0F, 18.0F, -0.5F));
        PartDefinition head = root.addOrReplaceChild(
            "head",
            CubeListBuilder.create().texOffs(21, 30).addBox(-1.5F, -3.0F, -4.5F, 3.0F, 3.0F, 1.0F).texOffs(0, 0).addBox(-4.5F, -6.0F, -3.5F, 9.0F, 6.0F, 7.0F),
            PartPose.offset(0.0F, 15.0F, 0.0F)
        );
        head.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 0.0F));
        PartDefinition leftEar = head.addOrReplaceChild("left_ear", CubeListBuilder.create(), PartPose.offset(4.2F, -4.0F, 0.0F));
        leftEar.addOrReplaceChild(
            "left_ear_r1",
            CubeListBuilder.create().texOffs(0, 21).addBox(-0.5F, -3.0F, -2.0F, 1.0F, 6.0F, 4.0F),
            PartPose.offsetAndRotation(1.0F, 1.75F, 0.0F, 0.0F, 0.0F, -0.6109F)
        );
        PartDefinition rightEar = head.addOrReplaceChild("right_ear", CubeListBuilder.create(), PartPose.offset(-4.2F, -4.0F, 0.0F));
        rightEar.addOrReplaceChild(
            "right_ear_r1",
            CubeListBuilder.create().texOffs(18, 13).addBox(-0.5F, -3.0F, -2.0F, 1.0F, 6.0F, 4.0F),
            PartPose.offsetAndRotation(-1.0F, 1.75F, 0.0F, 0.0F, 0.0F, 0.6109F)
        );
        root.addOrReplaceChild(
            "left_arm", CubeListBuilder.create().texOffs(28, 13).addBox(-1.0F, 0.0F, -1.5F, 2.0F, 5.0F, 3.0F), PartPose.offset(4.0F, 15.0F, 0.0F)
        );
        root.addOrReplaceChild(
            "right_arm", CubeListBuilder.create().texOffs(10, 30).addBox(-1.0F, 0.0F, -1.5F, 2.0F, 5.0F, 3.0F), PartPose.offset(-4.0F, 15.0F, 0.0F)
        );
        root.addOrReplaceChild(
            "right_leg", CubeListBuilder.create().texOffs(22, 23).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 4.0F, 3.0F), PartPose.offset(-1.5F, 20.0F, 0.0F)
        );
        root.addOrReplaceChild(
            "left_leg", CubeListBuilder.create().texOffs(10, 23).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 4.0F, 3.0F), PartPose.offset(1.5F, 20.0F, 0.0F)
        );
        return LayerDefinition.create(mesh, 64, 64);
    }

    /** Native BabyVillagerModel.createBodyModel. */
    private static MeshDefinition villagerMesh() {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition arms = root.addOrReplaceChild("arms", CubeListBuilder.create(), PartPose.offset(0.0F, 17.5F, 0.0F));
        arms.addOrReplaceChild(
            "right_hand",
            CubeListBuilder.create()
                .texOffs(36, 15)
                .addBox(-1.0F, -2.4925F, -1.8401F, 2.0F, 4.0F, 2.0F)
                .texOffs(16, 15)
                .addBox(5.0F, -2.4925F, -1.8401F, 2.0F, 4.0F, 2.0F),
            PartPose.offsetAndRotation(-3.0F, 1.4025F, -0.9599F, -1.0472F, 0.0F, 0.0F)
        );
        arms.addOrReplaceChild(
            "middlearm_r1",
            CubeListBuilder.create().texOffs(24, 17).addBox(-2.0F, -0.9924F, -0.9825F, 4.0F, 2.0F, 2.0F),
            PartPose.offsetAndRotation(0.0F, 0.9024F, -1.8175F, -1.0472F, 0.0F, 0.0F)
        );
        root.addOrReplaceChild(
            "right_leg", CubeListBuilder.create().texOffs(8, 23).addBox(-1.0F, -0.5F, -1.0F, 2.0F, 3.0F, 2.0F), PartPose.offset(-1.0F, 21.5F, 0.0F)
        );
        root.addOrReplaceChild(
            "left_leg", CubeListBuilder.create().texOffs(0, 23).addBox(-1.0F, -0.5F, -1.0F, 2.0F, 3.0F, 2.0F), PartPose.offset(1.0F, 21.5F, 0.0F)
        );
        PartDefinition head = root.addOrReplaceChild(
            "head", CubeListBuilder.create().texOffs(0, 0).addBox(-4.0F, -8.0F, -3.5F, 8.0F, 8.0F, 7.0F), PartPose.offset(0.0F, 16.0F, 0.0F)
        );
        head.addOrReplaceChild(
            "hat",
            CubeListBuilder.create().texOffs(0, 30).addBox(-4.0F, -4.0F, -3.5F, 8.0F, 8.0F, 7.0F, new CubeDeformation(0.3F)),
            PartPose.offset(0.0F, -4.0F, 0.0F)
        );
        head.addOrReplaceChild(
            "hat_rim", CubeListBuilder.create().texOffs(0, 45).addBox(-7.0F, -0.5F, -6.0F, 14.0F, 1.0F, 12.0F), PartPose.offset(0.0F, -4.5F, 0.0F)
        );
        head.addOrReplaceChild("nose", CubeListBuilder.create().texOffs(23, 0).addBox(-1.0F, 0.0F, -0.5F, 2.0F, 2.0F, 1.0F), PartPose.offset(0.0F, -2.0F, -4.0F));
        root.addOrReplaceChild(
            "body", CubeListBuilder.create().texOffs(0, 15).addBox(-2.0F, -2.75F, -1.5F, 4.0F, 5.0F, 3.0F), PartPose.offset(0.0F, 18.75F, 0.0F)
        );
        root.addOrReplaceChild(
            "bb_main",
            CubeListBuilder.create().texOffs(16, 21).addBox(-2.5F, -8.0F, -1.5F, 4.0F, 6.0F, 3.0F, new CubeDeformation(0.2F)),
            PartPose.offset(0.5F, 24.0F, 0.0F)
        );
        return mesh;
    }

    /** Native HumanoidModel.createBabyArmorMesh. */
    private static MeshDefinition babyArmorMesh(CubeDeformation g, float armX, float armY, float armZ) {
        MeshDefinition mesh = new MeshDefinition();
        PartDefinition root = mesh.getRoot();
        PartDefinition head = root.addOrReplaceChild(
            "head", CubeListBuilder.create().texOffs(0, 0).addBox(-4.5F, -7.0F, -4.5F, 9.0F, 8.0F, 8.0F, g), PartPose.offset(0.0F, 15.0F, 0.0F)
        );
        root.addOrReplaceChild(
            "body", CubeListBuilder.create().texOffs(0, 17).addBox(-3.0F, -3.0F, -1.5F, 6.0F, 5.0F, 3.0F, g), PartPose.offset(0.0F, 18.0F, 0.0F)
        );
        root.addOrReplaceChild(
            "waist", CubeListBuilder.create().texOffs(0, 36).addBox(-3.0F, -1.2F, -1.49F, 5.9F, 2.0F, 2.9F, g.extend(-0.1F)), PartPose.offset(0.0F, 19.0F, 0.0F)
        );
        root.addOrReplaceChild(
            "right_arm",
            CubeListBuilder.create().texOffs(30, 25).addBox(-1.0F, 0.0F, -1.53F, 2.0F, 5.0F, 3.0F, g),
            PartPose.offset(-3.5F - armX, 15.5F + armY, 0.0F + armZ)
        );
        root.addOrReplaceChild(
            "left_arm",
            CubeListBuilder.create().texOffs(30, 17).addBox(-1.0F, 0.0F, -1.53F, 2.0F, 5.0F, 3.0F, g),
            PartPose.offset(3.5F + armX, 15.5F + armY, 0.0F + armZ)
        );
        root.addOrReplaceChild(
            "inner_body", CubeListBuilder.create().texOffs(0, 17).addBox(-3.0F, -3.0F, -1.5F, 6.0F, 5.0F, 3.0F, g), PartPose.offset(0.0F, 18.0F, 0.0F)
        );
        PartDefinition leftLeg = root.addOrReplaceChild(
            "left_leg",
            CubeListBuilder.create().texOffs(18, 24).addBox(-2.0F, -0.2F, -2.0F, 3.0F, 4.0F, 3.0F, g.extend(-0.1F)),
            PartPose.offset(1.5F, 20.0F, 0.5F)
        );
        PartDefinition rightLeg = root.addOrReplaceChild(
            "right_leg",
            CubeListBuilder.create().texOffs(18, 17).addBox(-1.0F, -0.2F, -2.0F, 3.0F, 4.0F, 3.0F, g.extend(-0.1F)),
            PartPose.offset(-1.5F, 20.0F, 0.5F)
        );
        // As native: "right_foot" hangs under left_leg and "left_foot" under right_leg.
        leftLeg.addOrReplaceChild(
            "right_foot", CubeListBuilder.create().texOffs(0, 25).addBox(-2.0F, 2.9F, -2.0F, 3.0F, 1.0F, 3.0F, g), PartPose.offset(0.0F, 0.0F, 0.0F)
        );
        rightLeg.addOrReplaceChild(
            "left_foot",
            CubeListBuilder.create().texOffs(0, 29).mirror().addBox(-1.0F, 2.9F, -2.0F, 3.0F, 1.0F, 3.0F, g).mirror(false),
            PartPose.offset(0.0F, 0.0F, 0.0F)
        );
        head.addOrReplaceChild("hat", CubeListBuilder.create(), PartPose.ZERO);
        return mesh;
    }
}
