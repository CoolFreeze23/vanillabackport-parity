package com.coolfreeze23.vbparity.rem.mixin;

import com.coolfreeze23.vbparity.rem.command.NativeResourceOrId;
import com.mojang.brigadier.StringReader;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.minecraft.commands.arguments.ResourceOrIdArgument;
import net.minecraft.core.Holder;
import net.minecraft.core.HolderLookup;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** FIN-SERVER-09 (6): an id-or-inline argument reads an id first and rejects an unknown id at parse time (native). */
@Mixin(ResourceOrIdArgument.class)
public abstract class ResourceOrIdArgumentMixin {
    @Shadow @Final private HolderLookup.Provider registryLookup;
    @Shadow @Final private boolean hasRegistry;

    @SuppressWarnings({"unchecked", "rawtypes"})
    @Inject(method = "parse(Lcom/mojang/brigadier/StringReader;)Lnet/minecraft/core/Holder;", at = @At("HEAD"), cancellable = true)
    private void vbp$nativeIdFirst(StringReader reader, CallbackInfoReturnable<Holder> cir) throws CommandSyntaxException {
        Object result = NativeResourceOrId.parseId(this, this.registryLookup, this.hasRegistry, reader);
        if (result != NativeResourceOrId.NOT_HANDLED) {
            cir.setReturnValue((Holder) result);
        }
    }
}
