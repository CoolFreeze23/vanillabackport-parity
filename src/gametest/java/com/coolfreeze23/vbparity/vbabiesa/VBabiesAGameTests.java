package com.coolfreeze23.vbparity.vbabiesa;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.variants.mixin.access.LivingEntitySoundInvoker;
import com.coolfreeze23.vbparity.variants.mixin.access.MobSoundInvoker;
import com.coolfreeze23.vbparity.vbabiesa.mixin.AbstractHorseSoundInvoker;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.entity.AgeableMob;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.horse.AbstractHorse;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.SoundType;
import net.neoforged.neoforge.common.ModConfigSpec;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.PlayLevelSoundEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** CL-11 server side: the native entity.baby_horse.* sound events and which foals play them. */
@GameTestHolder("vbparity")
@PrefixGameTestTemplate(false)
public class VBabiesAGameTests {
    private static final String T = "misc_platform";

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }

    private static void withSwitch(ModConfigSpec.BooleanValue value, boolean on, Runnable body) {
        boolean old = value.get();
        value.set(on);
        try {
            body.run();
        } finally {
            value.set(old);
        }
    }

    private static String id(SoundEvent sound) {
        return sound == null ? "null" : sound.getLocation().toString();
    }

    private static AbstractHorse spawn(GameTestHelper helper, EntityType<? extends AbstractHorse> type, boolean baby) {
        AbstractHorse horse = helper.spawnWithNoFreeWill(type, new BlockPos(1, 2, 1));
        if (baby) {
            ((AgeableMob) horse).setAge(-24000);
        }
        return horse;
    }

    /** Sounds played at a position while {@code body} runs (Entity.playSound goes through Level.playSound). */
    private static List<String> played(Runnable body) {
        List<String> ids = new ArrayList<>();
        Consumer<PlayLevelSoundEvent.AtPosition> listener = e -> {
            if (e.getSound() != null) {
                ids.add(e.getSound().value().getLocation().toString());
            }
        };
        NeoForge.EVENT_BUS.addListener(listener);
        try {
            body.run();
        } finally {
            NeoForge.EVENT_BUS.unregister(listener);
        }
        return ids;
    }

    private static List<String> landAndStep(GameTestHelper helper, AbstractHorse horse) {
        return played(() -> {
            horse.causeFallDamage(3.0F, 1.0F, helper.getLevel().damageSources().fall());
            ((AbstractHorseSoundInvoker) horse).vbp$playStepSound(horse.blockPosition(), Blocks.GRASS_BLOCK.defaultBlockState());
        });
    }

    private static List<String> gallop(AbstractHorse horse) {
        return played(() -> {
            for (int i = 0; i < 200; i++) {
                ((AbstractHorseSoundInvoker) horse).vbp$playGallopSound(SoundType.GRASS);
            }
        });
    }

    /** Every native entity.baby_horse.* event exists. */
    @GameTest(template = T)
    public static void vbabiesa_baby_horse_sounds_registered(GameTestHelper helper) {
        for (ResourceLocation id : BabyHorseSounds.IDS) {
            check(BuiltInRegistries.SOUND_EVENT.containsKey(id), "missing sound event " + id);
        }
        helper.succeed();
    }

    /** A horse foal neighs, hurts, dies, eats, rears, breathes, lands and steps with the baby_horse sounds; adults keep theirs. */
    @GameTest(template = T)
    public static void vbabiesa_foal_sounds(GameTestHelper helper) {
        withSwitch(ParityConfig.NATIVE_BABY_MODELS, true, () -> {
            AbstractHorse foal = spawn(helper, EntityType.HORSE, true);
            check(id(((MobSoundInvoker) foal).vbp$getAmbientSound()).equals("minecraft:entity.baby_horse.ambient"), "ambient " + id(((MobSoundInvoker) foal).vbp$getAmbientSound()));
            check(id(((LivingEntitySoundInvoker) foal).vbp$getHurtSound(helper.getLevel().damageSources().generic())).equals("minecraft:entity.baby_horse.hurt"), "hurt");
            check(id(((LivingEntitySoundInvoker) foal).vbp$getDeathSound()).equals("minecraft:entity.baby_horse.death"), "death");
            check(id(((AbstractHorseSoundInvoker) foal).vbp$getEatingSound()).equals("minecraft:entity.baby_horse.eat"), "eat");
            check(id(((AbstractHorseSoundInvoker) foal).vbp$getAngrySound()).equals("minecraft:entity.baby_horse.angry"), "angry");
            check(id(foal.getAmbientStandSound()).equals("minecraft:entity.baby_horse.ambient"), "stand " + id(foal.getAmbientStandSound()));
            List<String> foalMoves = landAndStep(helper, foal);
            check(foalMoves.contains("minecraft:entity.baby_horse.land") && foalMoves.contains("minecraft:entity.baby_horse.step")
                && !foalMoves.contains("minecraft:entity.horse.land") && !foalMoves.contains("minecraft:entity.horse.step"), "foal land/step " + foalMoves);
            List<String> breaths = gallop(foal);
            check(breaths.contains("minecraft:entity.baby_horse.breathe") && !breaths.contains("minecraft:entity.horse.breathe"), "foal breathe " + breaths.size());

            AbstractHorse adult = spawn(helper, EntityType.HORSE, false);
            check(id(((MobSoundInvoker) adult).vbp$getAmbientSound()).equals("minecraft:entity.horse.ambient"), "adult ambient");
            check(id(((LivingEntitySoundInvoker) adult).vbp$getHurtSound(helper.getLevel().damageSources().generic())).equals("minecraft:entity.horse.hurt"), "adult hurt");
            List<String> adultMoves = landAndStep(helper, adult);
            check(adultMoves.contains("minecraft:entity.horse.land") && adultMoves.contains("minecraft:entity.horse.step"), "adult land/step " + adultMoves);
        });
        helper.succeed();
    }

    /** Donkey, mule, skeleton and zombie horse foals keep their own voices but land and step like native foals. */
    @GameTest(template = T)
    public static void vbabiesa_other_equine_foals(GameTestHelper helper) {
        withSwitch(ParityConfig.NATIVE_BABY_MODELS, true, () -> {
            List<EntityType<? extends AbstractHorse>> types = List.of(EntityType.DONKEY, EntityType.MULE, EntityType.SKELETON_HORSE, EntityType.ZOMBIE_HORSE);
            for (EntityType<? extends AbstractHorse> type : types) {
                AbstractHorse foal = spawn(helper, type, true);
                String ambient = id(((MobSoundInvoker) foal).vbp$getAmbientSound());
                check(!ambient.startsWith("minecraft:entity.baby_horse."), type + " ambient " + ambient);
                List<String> moves = landAndStep(helper, foal);
                check(moves.contains("minecraft:entity.baby_horse.land") && moves.contains("minecraft:entity.baby_horse.step"), type + " land/step " + moves);
            }
        });
        helper.succeed();
    }

    /** Switch off: 1.21.1 behaviour, foals use the adult horse sounds. */
    @GameTest(template = T)
    public static void vbabiesa_foal_sounds_switch_off(GameTestHelper helper) {
        withSwitch(ParityConfig.NATIVE_BABY_MODELS, false, () -> {
            AbstractHorse foal = spawn(helper, EntityType.HORSE, true);
            check(id(((MobSoundInvoker) foal).vbp$getAmbientSound()).equals("minecraft:entity.horse.ambient"), "ambient " + id(((MobSoundInvoker) foal).vbp$getAmbientSound()));
            check(id(((LivingEntitySoundInvoker) foal).vbp$getHurtSound(helper.getLevel().damageSources().generic())).equals("minecraft:entity.horse.hurt"), "hurt");
            List<String> moves = landAndStep(helper, foal);
            check(moves.contains("minecraft:entity.horse.land") && moves.contains("minecraft:entity.horse.step"), "land/step " + moves);
        });
        helper.succeed();
    }
}
