package com.coolfreeze23.vbparity.systems.command.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.DynamicCommandExceptionType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.commands.LootCommand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.loot.BuiltInLootTables;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Coerce;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * SYS-33: native {@code /loot ... kill} reports {@code commands.drop.no_loot_table.entity}, and {@code /loot ... mine}
 * on a block without a loot table fails with {@code commands.drop.no_loot_table.block} (1.21.1 drops nothing).
 */
@Mixin(LootCommand.class)
public abstract class LootMessagesMixin {
    @Unique
    private static final DynamicCommandExceptionType VBP_NO_ENTITY_LOOT_TABLE = new DynamicCommandExceptionType(
        e -> Component.translatableEscape("commands.drop.no_loot_table.entity", e));
    @Unique
    private static final DynamicCommandExceptionType VBP_NO_BLOCK_LOOT_TABLE = new DynamicCommandExceptionType(
        b -> Component.translatableEscape("commands.drop.no_loot_table.block", b));

    @WrapOperation(method = "dropKillLoot", at = @At(value = "INVOKE",
        target = "Lcom/mojang/brigadier/exceptions/DynamicCommandExceptionType;create(Ljava/lang/Object;)Lcom/mojang/brigadier/exceptions/CommandSyntaxException;"))
    private static CommandSyntaxException vbp$entityKey(DynamicCommandExceptionType type, Object arg, Operation<CommandSyntaxException> original) {
        return ParityConfig.NATIVE_COMMAND_MESSAGES.get() ? VBP_NO_ENTITY_LOOT_TABLE.create(arg) : original.call(type, arg);
    }

    @Inject(method = "dropBlockLoot", at = @At("HEAD"))
    private static void vbp$noBlockLootTable(CommandContext<CommandSourceStack> context, BlockPos pos, ItemStack tool,
                                             @Coerce Object consumer, CallbackInfoReturnable<Integer> cir) throws CommandSyntaxException {
        if (ParityConfig.NATIVE_COMMAND_MESSAGES.get()) {
            BlockState state = context.getSource().getLevel().getBlockState(pos);
            if (state.getBlock().getLootTable() == BuiltInLootTables.EMPTY) {
                throw VBP_NO_BLOCK_LOOT_TABLE.create(state.getBlock().getName());
            }
        }
    }
}
