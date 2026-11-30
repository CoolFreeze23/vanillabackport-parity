package com.coolfreeze23.vbparity.vui;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.commands.CommandSource;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestAssertException;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec2;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.state.properties.BedPart;
import com.blackgear.vanillabackport.common.level.blocks.StrawBedBlock;
import com.blackgear.vanillabackport.common.registries.blocks.ModBlocks;
import com.coolfreeze23.vbparity.sweep.env.EnvAttributeMap;
import com.coolfreeze23.vbparity.sweep.env.EnvAttributes;
import com.coolfreeze23.vbparity.sweep.env.EnvRuntime;
import com.coolfreeze23.vbparity.sweep.env.StrawBedRule;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder("vbparity")
@PrefixGameTestTemplate(false)
public class VuiGameTests {
    private static final String T = "misc_platform";

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new GameTestAssertException(message);
        }
    }

    private static CommandSourceStack recordingSource(GameTestHelper helper, List<Component> messages) {
        CommandSource sink = new CommandSource() {
            @Override
            public void sendSystemMessage(Component component) {
                messages.add(component);
            }

            @Override
            public boolean acceptsSuccess() {
                return true;
            }

            @Override
            public boolean acceptsFailure() {
                return true;
            }

            @Override
            public boolean shouldInformAdmins() {
                return false;
            }
        };
        Vec3 pos = helper.absoluteVec(new Vec3(1.5, 2, 1.5));
        return new CommandSourceStack(sink, pos, Vec2.ZERO, helper.getLevel(), 4, "vbp-test", Component.literal("vbp-test"),
            helper.getLevel().getServer(), null);
    }

    /** The "copy_text" part of a fetchprofile result: [head text, click value]. */
    private static String[] copyText(Component message) {
        if (message.getContents() instanceof TranslatableContents outer) {
            for (Object arg : outer.getArgs()) {
                if (arg instanceof Component c) {
                    String[] found = findCopyText(c);
                    if (found != null) {
                        return found;
                    }
                }
            }
        }
        return null;
    }

    private static String[] findCopyText(Component c) {
        if (c.getContents() instanceof TranslatableContents t && t.getKey().equals("commands.fetchprofile.copy_text")) {
            ClickEvent click = c.getStyle().getClickEvent();
            Object head = t.getArgs()[0];
            return new String[] {head instanceof Component h ? h.getString() : String.valueOf(head), click == null ? null : click.getValue()};
        }
        for (Component sibling : c.getSiblings()) {
            String[] found = findCopyText(sibling);
            if (found != null) {
                return found;
            }
        }
        if (c.getContents() instanceof TranslatableContents t) {
            for (Object arg : t.getArgs()) {
                if (arg instanceof Component a) {
                    String[] found = findCopyText(a);
                    if (found != null) {
                        return found;
                    }
                }
            }
        }
        return null;
    }

    private static String[] fetch(GameTestHelper helper, ServerPlayer player) {
        List<Component> messages = new ArrayList<>();
        try {
            helper.getLevel().getServer().getCommands().getDispatcher().execute("fetchprofile entity " + player.getStringUUID(),
                recordingSource(helper, messages));
        } catch (Exception e) {
            throw new GameTestAssertException("fetchprofile failed: " + e);
        }
        for (Component m : messages) {
            String[] found = copyText(m);
            if (found != null) {
                return found;
            }
        }
        throw new GameTestAssertException("no copy_text in " + messages);
    }

    /**
     * Native /fetchprofile shows a player-sprite object component; where it can't be drawn (here: a source that is not
     * a client with the add-on) native prints PlayerSprite.defaultFallback "[name head]", and "Copy text" copies the
     * encoded object component {player:{...}}.
     */
    @GameTest(template = T)
    public static void vui_fetchprofile_head_fallback(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        try {
            String name = player.getGameProfile().getName();
            String[] text = fetch(helper, player);
            check(("[" + name + " head]").equals(text[0]), "head text is native's fallback, got " + text[0]);
            check(text[1] != null && text[1].startsWith("{player:{") && text[1].contains(name), "copied text is the object component, got " + text[1]);
        } finally {
            player.discard();
        }
        helper.succeed();
    }

    @GameTest(template = T)
    public static void vui_fetchprofile_head_switch_off(GameTestHelper helper) {
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        ParityConfig.NATIVE_PROFILE_HEAD.set(false);
        try {
            String name = player.getGameProfile().getName();
            String[] text = fetch(helper, player);
            check(name.equals(text[0]), "with the switch off the head is the name, got " + text[0]);
        } finally {
            ParityConfig.NATIVE_PROFILE_HEAD.set(true);
            player.discard();
        }
        helper.succeed();
    }

    /** Native LeavesBlock.skipRendering: with cutout leaves off, faces between leaves are culled (and only then). */
    @GameTest(template = T)
    public static void vui_fast_leaves_cull_between_leaves(GameTestHelper helper) {
        BlockState leaves = Blocks.OAK_LEAVES.defaultBlockState();
        BlockState birch = Blocks.BIRCH_LEAVES.defaultBlockState();
        boolean before = LeavesCutout.cutout;
        try {
            LeavesCutout.cutout = true;
            check(!leaves.skipRendering(birch, Direction.UP), "cutout leaves draw faces between leaves");
            LeavesCutout.cutout = false;
            check(leaves.skipRendering(birch, Direction.UP), "non-cutout leaves skip faces between leaves");
            check(!leaves.skipRendering(Blocks.STONE.defaultBlockState(), Direction.UP), "a leaf face against stone stays");
        } finally {
            LeavesCutout.cutout = before;
        }
        helper.succeed();
    }

    private static BlockPos[] strawBed(GameTestHelper helper) {
        BlockPos foot = new BlockPos(1, 2, 1);
        BlockPos head = foot.south();
        helper.setBlock(foot.below(), Blocks.STONE);
        helper.setBlock(head.below(), Blocks.STONE);
        BlockState bed = ModBlocks.STRAW_BED.get().defaultBlockState().setValue(StrawBedBlock.FACING, Direction.SOUTH);
        helper.setBlock(foot, bed.setValue(StrawBedBlock.PART, BedPart.FOOT));
        helper.setBlock(head, bed.setValue(StrawBedBlock.PART, BedPart.HEAD));
        return new BlockPos[] {helper.absolutePos(foot), helper.absolutePos(head)};
    }

    /** 26.3: gameplay/straw_bed_rule destroy_on_use breaks the straw bed when used (VB: only where beds don't work). */
    @GameTest(template = T)
    public static void vui_straw_bed_destroy_on_use_by_rule(GameTestHelper helper) {
        BlockPos[] bed = strawBed(helper);
        ServerPlayer player = helper.makeMockServerPlayerInLevel();
        EnvRuntime.override(helper.getLevel(), EnvAttributeMap.builder().set(EnvAttributes.STRAW_BED_RULE, StrawBedRule.DESTROY_ON_USE).build());
        try {
            BlockHitResult hit = new BlockHitResult(Vec3.atCenterOf(bed[1]), Direction.UP, bed[1], false);
            helper.getLevel().getBlockState(bed[1]).useWithoutItem(helper.getLevel(), player, hit);
            check(helper.getLevel().getBlockState(bed[1]).isAir(), "the straw bed was not destroyed on use");
            check(!player.isSleeping(), "slept in a destroy_on_use straw bed");
        } finally {
            EnvRuntime.clearOverride(helper.getLevel());
            player.discard();
        }
        helper.succeed();
    }

    /** 26.3: the straw bed is removed on leaving only where the rule says destroy_on_leave (VB: always). */
    @GameTest(template = T)
    public static void vui_straw_bed_destroy_on_leave_by_rule(GameTestHelper helper) {
        BlockPos[] bed = strawBed(helper);
        StrawBedBlock block = (StrawBedBlock) ModBlocks.STRAW_BED.get();
        EnvRuntime.override(helper.getLevel(), EnvAttributeMap.builder().set(EnvAttributes.STRAW_BED_RULE, StrawBedRule.CAN_SLEEP_WHEN_DARK).build());
        try {
            block.onStopSleeping(helper.getLevel(), bed[1]);
            check(helper.getLevel().getBlockState(bed[1]).is(block), "a straw bed without destroy_on_leave was removed on leaving");
        } finally {
            EnvRuntime.clearOverride(helper.getLevel());
        }
        block.onStopSleeping(helper.getLevel(), bed[1]);
        check(helper.getLevel().getBlockState(bed[1]).isAir(), "the overworld default (destroy_on_leave) keeps the straw bed");
        helper.succeed();
    }
}
