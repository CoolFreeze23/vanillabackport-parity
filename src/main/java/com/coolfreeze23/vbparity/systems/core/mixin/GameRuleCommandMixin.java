package com.coolfreeze23.vbparity.systems.core.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.systems.core.NativeGameRuleCommand;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.builder.LiteralArgumentBuilder;
import com.mojang.brigadier.tree.LiteralCommandNode;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.server.commands.GameRuleCommand;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

/** SYS-16: the current game's game rule ids, unqualified and {@code minecraft:}-qualified, as {@code /gamerule} literals. */
@Mixin(GameRuleCommand.class)
public abstract class GameRuleCommandMixin {
    @WrapOperation(method = "register", at = @At(value = "INVOKE",
        target = "Lcom/mojang/brigadier/CommandDispatcher;register(Lcom/mojang/brigadier/builder/LiteralArgumentBuilder;)Lcom/mojang/brigadier/tree/LiteralCommandNode;"))
    private static LiteralCommandNode<CommandSourceStack> vbp$nativeIds(CommandDispatcher<CommandSourceStack> dispatcher,
                                                                       LiteralArgumentBuilder<CommandSourceStack> builder,
                                                                       Operation<LiteralCommandNode<CommandSourceStack>> original) {
        if (com.coolfreeze23.vbparity.systems.core.Sw.on(ParityConfig.NATIVE_GAMERULE_IDS)) {
            NativeGameRuleCommand.addNativeLiterals(builder);
        }
        return original.call(dispatcher, builder);
    }
}
