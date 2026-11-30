package com.coolfreeze23.vbparity.vui.mixin.client.access;

import net.minecraft.client.gui.screens.inventory.BookEditScreen;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(BookEditScreen.class)
public interface BookEditScreenAccessor {
    @Accessor("owner")
    Player vbp$owner();

    @Accessor("book")
    ItemStack vbp$book();

    @Accessor("hand")
    InteractionHand vbp$hand();
}
