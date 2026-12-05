package com.coolfreeze23.vbparity.fcmd.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.server.commands.DifficultyCommand;
import net.minecraft.world.Difficulty;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/** FIN-SERVER-09 (3): "already that difficulty" names the translated difficulty, not its id. */
@Mixin(DifficultyCommand.class)
public abstract class DifficultyCommandMixin {
    @ModifyArg(method = "setDifficulty", at = @At(value = "INVOKE",
        target = "Lcom/mojang/brigadier/exceptions/DynamicCommandExceptionType;create(Ljava/lang/Object;)Lcom/mojang/brigadier/exceptions/CommandSyntaxException;"))
    private static Object vbp$displayName(Object key) {
        if (ParityConfig.on(ParityConfig.NATIVE_COMMAND_MESSAGES) && key instanceof String id) {
            Difficulty difficulty = Difficulty.byName(id);
            if (difficulty != null) {
                return difficulty.getDisplayName();
            }
        }
        return key;
    }
}
