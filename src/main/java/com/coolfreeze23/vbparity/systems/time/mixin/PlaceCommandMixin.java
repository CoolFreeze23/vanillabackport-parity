package com.coolfreeze23.vbparity.systems.time.mixin;

import com.coolfreeze23.vbparity.systems.time.NativeBlockPlacement;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.tree.CommandNode;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.ResourceLocationArgument;
import net.minecraft.commands.arguments.TemplateMirrorArgument;
import net.minecraft.commands.arguments.TemplateRotationArgument;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.server.commands.PlaceCommand;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.ServerLevelAccessor;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructurePlaceSettings;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplate;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * SYS-23 for {@code /place template}: the native {@code strict} literal after the seed (known shape, flags 816), and the
 * native placement without removal effects (native template placement never sets the neighbour flag).
 */
@Mixin(PlaceCommand.class)
public abstract class PlaceCommandMixin {
    @Unique
    private static final ThreadLocal<Boolean> vbp$STRICT = ThreadLocal.withInitial(() -> false);

    @Inject(method = "register", at = @At("TAIL"))
    private static void vbp$addStrict(CommandDispatcher<CommandSourceStack> dispatcher, CallbackInfo ci) {
        if (!NativeBlockPlacement.enabled()) {
            return;
        }
        CommandNode<CommandSourceStack> node = dispatcher.getRoot().getChild("place");
        for (String name : new String[]{"template", "template", "pos", "rotation", "mirror", "integrity", "seed"}) {
            node = node == null ? null : node.getChild(name);
        }
        if (node == null) {
            return;
        }
        node.addChild(Commands.literal("strict").executes(c -> {
            vbp$STRICT.set(true);
            try {
                return PlaceCommand.placeTemplate(c.getSource(), ResourceLocationArgument.getId(c, "template"),
                        BlockPosArgument.getLoadedBlockPos(c, "pos"), TemplateRotationArgument.getRotation(c, "rotation"),
                        TemplateMirrorArgument.getMirror(c, "mirror"), FloatArgumentType.getFloat(c, "integrity"),
                        IntegerArgumentType.getInteger(c, "seed"));
            } finally {
                vbp$STRICT.set(false);
            }
        }).build());
    }

    @WrapOperation(method = "placeTemplate", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/world/level/levelgen/structure/templatesystem/StructureTemplate;placeInWorld(Lnet/minecraft/world/level/ServerLevelAccessor;Lnet/minecraft/core/BlockPos;Lnet/minecraft/core/BlockPos;Lnet/minecraft/world/level/levelgen/structure/templatesystem/StructurePlaceSettings;Lnet/minecraft/util/RandomSource;I)Z"))
    private static boolean vbp$nativePlacement(StructureTemplate template, ServerLevelAccessor level, BlockPos offset, BlockPos pos,
                                               StructurePlaceSettings settings, RandomSource random, int flags, Operation<Boolean> original) {
        if (!NativeBlockPlacement.enabled()) {
            return original.call(template, level, offset, pos, settings, random, flags);
        }
        boolean strict = vbp$STRICT.get();
        settings.setKnownShape(strict);
        int nativeFlags = strict ? NativeBlockPlacement.STRICT_FLAGS : flags;
        return NativeBlockPlacement.callActive(strict, () -> original.call(template, level, offset, pos, settings, random, nativeFlags));
    }
}
