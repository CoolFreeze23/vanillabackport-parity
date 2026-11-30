package com.coolfreeze23.vbparity.devcheck;

import com.mojang.blaze3d.vertex.PoseStack;
import java.io.File;
import java.io.FileWriter;
import java.io.PrintWriter;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.LivingEntityRenderer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import org.joml.Matrix4f;

/** Adult model check: world-space quads of every living renderer's model at two states (pose121.txt), then adult shots. */
public class SceneAdult implements DevScene {
    static final boolean ROTATIONS = true;

    static float partialOf(float age) {
        return age - (int) age;
    }

    @Override
    public void stage(ServerPlayer player) {
        net.minecraft.server.level.ServerLevel level = player.serverLevel();
        level.setDayTime(6000);
        net.minecraft.core.BlockPos o = player.blockPosition();
        for (int dx = -8; dx <= 8; dx++) {
            for (int dz = -2; dz <= 12; dz++) {
                level.setBlock(o.offset(dx, -1, dz), net.minecraft.world.level.block.Blocks.GRASS_BLOCK.defaultBlockState(), 2);
                for (int dy = 0; dy < 8; dy++) {
                    level.setBlock(o.offset(dx, dy, dz), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState(), 2);
                }
            }
        }
        // The development jar spaces the blaze rods 1 radian apart (the 1.21.1 game: pi/2), so blaze quads from this
        // scene do not show the real game; the parrot's sitting legs are set absolutely and are right in both.
        String[] ids = {"blaze", "wolf", "zombified_piglin", "axolotl", "parrot", "turtle", "parched", "witch", "pufferfish", "bee", "piglin", "guardian"};
        for (int i = 0; i < ids.length; i++) {
            EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.get(net.minecraft.resources.ResourceLocation.withDefaultNamespace(ids[i]));
            Entity e = type.spawn(level, o.offset(-5 + (i % 6) * 2, 0, 5 + (i / 6) * 3), net.minecraft.world.entity.MobSpawnType.COMMAND);
            if (e instanceof net.minecraft.world.entity.Mob mob) {
                mob.setNoAi(true);
                mob.setYRot(180F);
                mob.setYBodyRot(180F);
                mob.setYHeadRot(180F);
            }
            if (e instanceof net.minecraft.world.entity.animal.Parrot parrot) {
                parrot.setOrderedToSit(true);
                parrot.setInSittingPose(true);
            }
            if (e instanceof net.minecraft.world.entity.animal.Pufferfish puffer) {
                puffer.setPuffState(1);
            }
        }
        player.teleportTo(level, o.getX() + 0.5, o.getY() + 2.5, o.getZ() - 1.5, 0F, 20F);
    }

    static Method find(Class<?> c, String name, int params) {
        while (c != null) {
            for (Method m : c.getDeclaredMethods()) {
                if (m.getName().equals(name) && m.getParameterCount() == params) {
                    m.setAccessible(true);
                    return m;
                }
            }
            c = c.getSuperclass();
        }
        return null;
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    static void dump(Minecraft mc) throws Exception {
        PrintWriter out = new PrintWriter(new FileWriter(new File(mc.gameDirectory, "pose121.txt")));
        Map<String, Object[]> targets = new TreeMap<>();
        for (EntityType<?> type : BuiltInRegistries.ENTITY_TYPE) {
            String id = BuiltInRegistries.ENTITY_TYPE.getKey(type).toString();
            try {
                Entity e = type.create(mc.level);
                if (!(e instanceof LivingEntity)) {
                    continue;
                }
                EntityRenderer<?> r = mc.getEntityRenderDispatcher().getRenderer(e);
                targets.put(id, new Object[]{e, r});
            } catch (Throwable t) {
                DevCheck.LOG.warn("pose dump: no {} ({})", id, t.toString());
            }
        }
        for (Map.Entry<?, ?> s : ((Map<?, ?>) mc.getEntityRenderDispatcher().getSkinMap()).entrySet()) {
            String key = s.getKey().toString().toLowerCase(java.util.Locale.ROOT);
            targets.put(key.contains("slim") ? "minecraft:player_slim" : "minecraft:player", new Object[]{mc.player, s.getValue()});
        }
        for (Map.Entry<String, Object[]> t : targets.entrySet()) {
            LivingEntity e = (LivingEntity) t.getValue()[0];
            Object r = t.getValue()[1];
            if (!(r instanceof LivingEntityRenderer<?, ?> lr)) {
                continue;
            }
            EntityModel model = lr.getModel();
            for (int st = 0; st < 5; st++) {
                try {
                    float pos = st >= 1 ? 1.3F : 0F, speed = st >= 1 ? 0.6F : 0F, age = st >= 1 ? 17.3F : 0F, yaw = st >= 1 ? 25F : 0F, pitch = st >= 1 ? 12F : 0F;
                    e = (LivingEntity) e.getType().create(mc.level);
                    if (t.getKey().startsWith("minecraft:player")) {
                        e = mc.player;
                    }
                    special(e, model, st);
                    model.attackTime = 0F;
                    model.riding = false;
                    model.young = false;
                    // Entity state that matches the 26.2 render state of the tool (head yaw/pitch, age, walk animation).
                    e.setYRot(0F);
                    e.yRotO = 0F;
                    e.yBodyRot = 0F;
                    e.yBodyRotO = 0F;
                    e.yHeadRot = yaw;
                    e.yHeadRotO = yaw;
                    e.setXRot(pitch);
                    e.xRotO = pitch;
                    e.tickCount = (int) age;
                    float partial = age - (int) age;
                    setF(e.walkAnimation, "position", pos);
                    setF(e.walkAnimation, "speed", speed);
                    setF(e.walkAnimation, "speedOld", speed);
                    float bob = (Float) find(lr.getClass(), "getBob", 2).invoke(lr, e, partial);
                    PoseStack ps = new PoseStack();
                    if (ROTATIONS) {
                        find(lr.getClass(), "setupRotations", 6).invoke(lr, e, ps, bob, 0F, partial, 1F);
                    }
                    ps.scale(-1F, -1F, 1F);
                    find(lr.getClass(), "scale", 3).invoke(lr, e, ps, 0F);
                    ps.translate(0F, -1.501F, 0F);
                    Matrix4f m = new Matrix4f(ps.last().pose());
                    model.prepareMobModel(e, pos, speed, partial);
                    model.setupAnim(e, pos, speed, bob, yaw, pitch);
                    String tex = "?";
                    try {
                        tex = String.valueOf(((EntityRenderer) lr).getTextureLocation(e));
                    } catch (Throwable ignored) {
                    }
                    List<String> quads = new ArrayList<>();
                    List<ModelPart> roots = new ArrayList<>();
                    if (model instanceof HierarchicalModel<?> h) {
                        roots.add(h.root());
                    } else {
                        Method hp = find(model.getClass(), "headParts", 0);
                        Method bp = find(model.getClass(), "bodyParts", 0);
                        if (hp != null && bp != null) {
                            ((Iterable<ModelPart>) hp.invoke(model)).forEach(roots::add);
                            ((Iterable<ModelPart>) bp.invoke(model)).forEach(roots::add);
                        } else {
                            Method rm = find(model.getClass(), "root", 0);
                            if (rm != null) {
                                roots.add((ModelPart) rm.invoke(model));
                            } else {
                                // Models that keep their parts in fields (and draw them in renderToBuffer).
                                for (java.lang.reflect.Field f : allFields(model.getClass())) {
                                    if (f.getType() == ModelPart.class) {
                                        f.setAccessible(true);
                                        roots.add((ModelPart) f.get(model));
                                    }
                                }
                            }
                        }
                    }
                    int i = 0;
                    for (ModelPart p : roots) {
                        DevPoseWalk.walk(p, m, "/r" + (i++), quads);
                    }
                    Collections.sort(quads);
                    out.println("MODEL " + t.getKey() + " state " + st + " " + model.getClass().getSimpleName() + " tex " + tex);
                    quads.forEach(out::println);
                } catch (Throwable ex) {
                    DevCheck.LOG.warn("pose dump fail {} {}: {}", t.getKey(), st, ex.toString());
                }
            }
        }
        out.close();
        DevCheck.LOG.info("POSE DUMP OK {}", targets.size());
    }

    /** States 2-4: on ground + aggressive; sitting/crouching/in water; dancing/playing dead/party/egg. */
    static void special(LivingEntity e, EntityModel<?> model, int st) throws Exception {
        if (model instanceof net.minecraft.client.model.HumanoidModel<?> h) {
            h.crouching = st == 3;
        }
        if (st < 2) {
            return;
        }
        if (st == 2) {
            e.setOnGround(true);
            if (e instanceof net.minecraft.world.entity.Mob mob) {
                mob.setAggressive(true);
            }
            animators(e, 2);
        } else if (st == 3) {
            if (e instanceof net.minecraft.world.entity.TamableAnimal ta) {
                ta.setInSittingPose(true);
            }
            e.setOnGround(true);
            animators(e, 1);
        } else {
            if (e instanceof net.minecraft.world.entity.monster.piglin.Piglin p) {
                p.setDancing(true);
            }
            if (e instanceof net.minecraft.world.entity.animal.axolotl.Axolotl ax) {
                ax.setPlayingDead(true);
            }
            if (e instanceof net.minecraft.world.entity.animal.Parrot parrot) {
                parrot.setRecordPlayingNearby(e.blockPosition(), true);
            }
            if (e instanceof net.minecraft.world.entity.animal.Turtle turtle) {
                java.lang.reflect.Method m = net.minecraft.world.entity.animal.Turtle.class.getDeclaredMethod("setHasEgg", boolean.class);
                m.setAccessible(true);
                m.invoke(turtle, true);
            }
            animators(e, 0);
        }
    }

    static void animators(LivingEntity e, int which) throws Exception {
        if (e instanceof com.coolfreeze23.vbparity.vadult.AxolotlAnimators.Holder h) {
            Object a = h.vbp$animators();
            for (String n : new String[]{"ticks", "ticksOld"}) {
                java.lang.reflect.Field f = a.getClass().getDeclaredField(n);
                f.setAccessible(true);
                int[] arr = (int[]) f.get(a);
                java.util.Arrays.fill(arr, 0);
                arr[which] = 10;
            }
        }
    }

    static void setF(Object o, String n, float v) throws Exception {
        java.lang.reflect.Field f = o.getClass().getDeclaredField(n);
        f.setAccessible(true);
        f.setFloat(o, v);
    }

    static List<java.lang.reflect.Field> allFields(Class<?> c) {
        List<java.lang.reflect.Field> l = new ArrayList<>();
        while (c != null && c != Object.class) {
            Collections.addAll(l, c.getDeclaredFields());
            c = c.getSuperclass();
        }
        return l;
    }

    @Override
    public boolean tick(Minecraft mc, int worldTicks) {
        if (worldTicks == 70) {
            try {
                dump(mc);
            } catch (Throwable t) {
                DevCheck.LOG.error("POSE DUMP FAILED", t);
            }
        }
        if (worldTicks == 140) {
            DevCheck.shot(mc);
        }
        return worldTicks >= 150;
    }
}
