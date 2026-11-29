package com.coolfreeze23.vbparity.player.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.Holder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.item.component.SuspiciousStewEffects;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.FlowerBlock;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * VP-ME01: the current game's suspicious stew lengths for the seven flowers that changed (ticks = seconds x 20):
 * allium 60, azure bluet 220, the four tulips 140, oxeye daisy 140, cornflower 100, wither rose 140, lily of the valley 220.
 * Crafted stews, brown mooshroom stews and the creative tab all read this getter.
 */
@Mixin(FlowerBlock.class)
public abstract class FlowerBlockStewMixin {
    @Unique
    private static Map<Block, SuspiciousStewEffects> vbp$native;

    @Unique
    private static SuspiciousStewEffects vbp$effect(Holder<MobEffect> effect, float seconds) {
        return new SuspiciousStewEffects(List.of(new SuspiciousStewEffects.Entry(effect, net.minecraft.util.Mth.floor(seconds * 20.0F))));
    }

    @Unique
    private static Map<Block, SuspiciousStewEffects> vbp$table() {
        if (vbp$native == null) {
            Map<Block, SuspiciousStewEffects> m = new IdentityHashMap<>();
            m.put(Blocks.ALLIUM, vbp$effect(MobEffects.FIRE_RESISTANCE, 3.0F));
            m.put(Blocks.AZURE_BLUET, vbp$effect(MobEffects.BLINDNESS, 11.0F));
            m.put(Blocks.RED_TULIP, vbp$effect(MobEffects.WEAKNESS, 7.0F));
            m.put(Blocks.ORANGE_TULIP, vbp$effect(MobEffects.WEAKNESS, 7.0F));
            m.put(Blocks.WHITE_TULIP, vbp$effect(MobEffects.WEAKNESS, 7.0F));
            m.put(Blocks.PINK_TULIP, vbp$effect(MobEffects.WEAKNESS, 7.0F));
            m.put(Blocks.OXEYE_DAISY, vbp$effect(MobEffects.REGENERATION, 7.0F));
            m.put(Blocks.CORNFLOWER, vbp$effect(MobEffects.JUMP, 5.0F));
            m.put(Blocks.WITHER_ROSE, vbp$effect(MobEffects.WITHER, 7.0F));
            m.put(Blocks.LILY_OF_THE_VALLEY, vbp$effect(MobEffects.POISON, 11.0F));
            vbp$native = m;
        }
        return vbp$native;
    }

    @Inject(method = "getSuspiciousEffects", at = @At("HEAD"), cancellable = true)
    private void vbp$nativeStew(CallbackInfoReturnable<SuspiciousStewEffects> cir) {
        if (ParityConfig.NATIVE_STEW_DURATIONS.get()) {
            SuspiciousStewEffects effects = vbp$table().get((Block) (Object) this);
            if (effects != null) {
                cir.setReturnValue(effects);
            }
        }
    }
}
