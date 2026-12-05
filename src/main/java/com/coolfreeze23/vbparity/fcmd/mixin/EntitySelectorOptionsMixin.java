package com.coolfreeze23.vbparity.fcmd.mixin;

import com.coolfreeze23.vbparity.fcmd.NativeSelectorOptions;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import java.util.function.Predicate;
import net.minecraft.commands.arguments.selector.EntitySelectorParser;
import net.minecraft.commands.arguments.selector.options.EntitySelectorOptions;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;

/** FIN-SERVER-01/02: the "team" and "type" options are registered wrapped in their native versions (switch checked per parse). */
@Mixin(EntitySelectorOptions.class)
public abstract class EntitySelectorOptionsMixin {
    @WrapMethod(method = "register")
    private static void vbp$nativeOptions(String id, EntitySelectorOptions.Modifier handler, Predicate<EntitySelectorParser> predicate,
                                          Component tooltip, Operation<Void> original) {
        original.call(id, NativeSelectorOptions.wrapModifier(id, handler), NativeSelectorOptions.wrapPredicate(id, predicate), tooltip);
    }
}
