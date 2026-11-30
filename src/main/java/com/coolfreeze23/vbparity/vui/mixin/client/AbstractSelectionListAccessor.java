package com.coolfreeze23.vbparity.vui.mixin.client;

import net.minecraft.client.gui.components.AbstractSelectionList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(AbstractSelectionList.class)
public interface AbstractSelectionListAccessor<E extends AbstractSelectionList.Entry<E>> {
    @Invoker("addEntry")
    int vbp$addEntry(E entry);

    @Invoker("replaceEntries")
    void vbp$replaceEntries(java.util.Collection<E> entries);
}
