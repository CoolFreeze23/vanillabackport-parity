package com.coolfreeze23.vbparity.vhand;

import com.blackgear.vanillabackport.common.level.components.SwingAnimation;
import com.blackgear.vanillabackport.common.level.components.SwingAnimationType;
import com.blackgear.vanillabackport.common.registries.items.ModDataComponents;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.Zombie;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Server-observable part of the first-person slice: the swing duration comes from swing_animation for every type. */
@GameTestHolder("vbparity")
@PrefixGameTestTemplate(false)
public class VHandGameTests {
    private static final String T = "misc_platform";

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }

    private static int swingDuration(GameTestHelper helper, ItemStack stack) {
        Zombie zombie = helper.spawnWithNoFreeWill(EntityType.ZOMBIE, 1, 2, 1);
        zombie.setItemInHand(InteractionHand.MAIN_HAND, stack);
        zombie.swingingArm = InteractionHand.MAIN_HAND;
        int duration = zombie.getCurrentSwingDuration();
        zombie.discard();
        return duration;
    }

    private static ItemStack stick(SwingAnimationType type, int duration) {
        ItemStack stack = new ItemStack(Items.STICK);
        stack.set(ModDataComponents.SWING_ANIMATION.get(), new SwingAnimation(type, duration));
        return stack;
    }

    private static int withSwitch(boolean on, java.util.function.IntSupplier body) {
        boolean old = ParityConfig.NATIVE_HAND_ANIMATION.get();
        ParityConfig.NATIVE_HAND_ANIMATION.set(on);
        try {
            return body.getAsInt();
        } finally {
            ParityConfig.NATIVE_HAND_ANIMATION.set(old);
        }
    }

    /** Native: whack and none swings last the item's swing_animation duration; no component = 6. */
    @GameTest(template = T)
    public static void vhand_swing_duration_from_component(GameTestHelper helper) {
        withSwitch(true, () -> {
            int whack = swingDuration(helper, stick(SwingAnimationType.WHACK, 20));
            int none = swingDuration(helper, stick(SwingAnimationType.NONE, 13));
            int plain = swingDuration(helper, new ItemStack(Items.STICK));
            check(whack == 20, "whack swing_animation duration 20 gave " + whack);
            check(none == 13, "none swing_animation duration 13 gave " + none);
            check(plain == 6, "plain stick swing duration " + plain);
            return 0;
        });
        helper.succeed();
    }

    /** Switch off: VanillaBackport's 6 ticks for every non-stab swing. */
    @GameTest(template = T)
    public static void vhand_swing_duration_switch_off(GameTestHelper helper) {
        withSwitch(false, () -> {
            int whack = swingDuration(helper, stick(SwingAnimationType.WHACK, 20));
            check(whack == 6, "switch off: whack duration 20 should stay 6, gave " + whack);
            return 0;
        });
        helper.succeed();
    }
}
