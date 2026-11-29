package com.coolfreeze23.vbparity.systems.command.dialog;

import com.coolfreeze23.vbparity.VBParity;
import com.mojang.brigadier.context.CommandContext;
import net.minecraft.commands.CommandBuildContext;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.arguments.ResourceOrIdArgument;
import net.minecraft.commands.synchronization.ArgumentTypeInfo;
import net.minecraft.commands.synchronization.ArgumentTypeInfos;
import net.minecraft.commands.synchronization.SingletonArgumentInfo;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.registries.RegisterEvent;

/** Native {@code ResourceOrIdArgument.dialog}: a dialog id or an inline dialog definition. */
@EventBusSubscriber(modid = VBParity.MOD_ID, bus = EventBusSubscriber.Bus.MOD)
public final class DialogArgument extends ResourceOrIdArgument<Dialog> {
    private DialogArgument(CommandBuildContext context) {
        super(context, Dialog.REGISTRY, Dialog.CODEC);
    }

    public static DialogArgument dialog(CommandBuildContext context) {
        return new DialogArgument(context);
    }

    @SuppressWarnings("unchecked")
    public static Holder<Dialog> getDialog(CommandContext<CommandSourceStack> context, String name) {
        return context.getArgument(name, Holder.class);
    }

    @SubscribeEvent
    static void onRegister(RegisterEvent event) {
        event.register(Registries.COMMAND_ARGUMENT_TYPE, helper -> {
            ArgumentTypeInfo<DialogArgument, ?> info = ArgumentTypeInfos.registerByClass(DialogArgument.class,
                SingletonArgumentInfo.contextAware(DialogArgument::new));
            helper.register(net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(VBParity.MOD_ID, "dialog"), info);
        });
    }
}
