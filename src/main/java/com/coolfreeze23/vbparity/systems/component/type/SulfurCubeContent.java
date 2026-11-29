package com.coolfreeze23.vbparity.systems.component.type;

import com.mojang.serialization.Codec;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;

/** Native 26.2 {@code minecraft:sulfur_cube_content}: the block item a bucketed sulfur cube holds. */
public record SulfurCubeContent(ItemStack absorbedBlockItemStack) {
    public static final Codec<SulfurCubeContent> CODEC = ItemStack.CODEC.xmap(SulfurCubeContent::new, SulfurCubeContent::absorbedBlockItemStack);
    public static final StreamCodec<RegistryFriendlyByteBuf, SulfurCubeContent> STREAM_CODEC =
        ItemStack.STREAM_CODEC.map(SulfurCubeContent::new, SulfurCubeContent::absorbedBlockItemStack);

    public static SulfurCubeContent ofNonEmpty(ItemStack stack) {
        return new SulfurCubeContent(stack.copy());
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof SulfurCubeContent other && ItemStack.matches(this.absorbedBlockItemStack, other.absorbedBlockItemStack);
    }

    @Override
    public int hashCode() {
        return ItemStack.hashItemAndComponents(this.absorbedBlockItemStack) * 31 + this.absorbedBlockItemStack.getCount();
    }
}
