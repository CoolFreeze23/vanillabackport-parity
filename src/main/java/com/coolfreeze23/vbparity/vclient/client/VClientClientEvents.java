package com.coolfreeze23.vbparity.vclient.client;

import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.BlockItemStateProperties;
import net.minecraft.world.level.block.BeehiveBlock;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;

@EventBusSubscriber(modid = "vbparity", bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class VClientClientEvents {
    private VClientClientEvents() {
    }

    /**
     * CL-17: native items/beehive.json and bee_nest.json select the honey model when the item's block_state has
     * honey_level 5. The item models of the native_block_models pack read this property.
     */
    @SubscribeEvent
    public static void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            ResourceLocation id = ResourceLocation.fromNamespaceAndPath("vbparity", "honey_level");
            for (Item item : new Item[] {Items.BEEHIVE, Items.BEE_NEST}) {
                ItemProperties.register(item, id, (stack, level, entity, seed) -> {
                    Integer honey = stack.getOrDefault(DataComponents.BLOCK_STATE, BlockItemStateProperties.EMPTY).get(BeehiveBlock.HONEY_LEVEL);
                    return honey != null && honey == 5 ? 1.0F : 0.0F;
                });
            }
            // CL-18: native picks the chunk layer from the texture's transparency; the baked hanging signs' chains and
            // the sign textures' transparent pixels need the cutout layer on 1.21.1.
            if (com.coolfreeze23.vbparity.shared.ParityConfig.NATIVE_BAKED_BEDS_SIGNS.get()) {
                for (String wood : com.coolfreeze23.vbparity.vengine.BakedBedsSigns.WOODS) {
                    for (String suffix : new String[] {"_sign", "_wall_sign", "_hanging_sign", "_wall_hanging_sign"}) {
                        ResourceLocation key = ResourceLocation.withDefaultNamespace(wood + suffix);
                        if (net.minecraft.core.registries.BuiltInRegistries.BLOCK.containsKey(key)) {
                            net.minecraft.client.renderer.ItemBlockRenderTypes.setRenderLayer(
                                net.minecraft.core.registries.BuiltInRegistries.BLOCK.get(key), net.minecraft.client.renderer.RenderType.cutout());
                        }
                    }
                }
            }
        });
    }
}
