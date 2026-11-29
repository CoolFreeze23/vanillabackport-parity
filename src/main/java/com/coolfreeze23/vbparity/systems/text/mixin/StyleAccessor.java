package com.coolfreeze23.vbparity.systems.text.mixin;

import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(Style.class)
public interface StyleAccessor {
    @Invoker("<init>")
    static Style vbp$new(TextColor color, Boolean bold, Boolean italic, Boolean underlined, Boolean strikethrough, Boolean obfuscated,
                         ClickEvent clickEvent, HoverEvent hoverEvent, String insertion, ResourceLocation font) {
        throw new AssertionError();
    }

    @Accessor("bold")
    Boolean vbp$bold();

    @Accessor("italic")
    Boolean vbp$italic();

    @Accessor("underlined")
    Boolean vbp$underlined();

    @Accessor("strikethrough")
    Boolean vbp$strikethrough();

    @Accessor("obfuscated")
    Boolean vbp$obfuscated();
}
