package com.coolfreeze23.vbparity.fnet.mixin.client;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.multiplayer.prediction.BlockStatePredictionHandler;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(ClientLevel.class)
public interface ClientLevelPredictionAccessor {
    @Invoker("getBlockStatePredictionHandler")
    BlockStatePredictionHandler vbp$predictionHandler();
}
