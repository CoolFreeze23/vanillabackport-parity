package com.coolfreeze23.vbparity.vui.menu.client;

import com.coolfreeze23.vbparity.vui.menu.NativeGameRules;
import com.coolfreeze23.vbparity.vui.menu.NativeMenus;
import com.coolfreeze23.vbparity.vui.menu.SmithingErrorHolder;
import com.coolfreeze23.vbparity.vui.screen.world.InWorldGameRulesScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.world.inventory.SmithingMenu;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.common.NeoForge;

/** Client side of {@link NativeMenus} and {@link NativeGameRules}. */
@EventBusSubscriber(modid = "vbparity", bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class NativeMenusClient {
    private NativeMenusClient() {
    }

    @SubscribeEvent
    public static void clientSetup(FMLClientSetupEvent event) {
        NativeMenus.clientSmithingHandler = payload -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player != null && mc.player.containerMenu instanceof SmithingMenu menu && menu.containerId == payload.containerId()) {
                ((SmithingErrorHolder) menu).vbp$setRecipeError(payload.error());
            }
        };
        NativeGameRules.clientHandler = payload -> {
            if (Minecraft.getInstance().screen instanceof InWorldGameRulesScreen screen) {
                screen.onGameRuleValuesUpdated(payload.values());
            }
        };
        NeoForge.EVENT_BUS.addListener((ClientPlayerNetworkEvent.LoggingOut e) -> NativeMenus.clientStonecutterRecipes = null);
    }
}
