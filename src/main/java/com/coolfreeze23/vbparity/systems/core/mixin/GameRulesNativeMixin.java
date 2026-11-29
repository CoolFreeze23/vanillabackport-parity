package com.coolfreeze23.vbparity.systems.core.mixin;

import com.coolfreeze23.vbparity.VBParity;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.systems.core.GameRuleIds;
import com.coolfreeze23.vbparity.systems.core.NativeRules;
import com.mojang.serialization.DynamicLike;
import com.mojang.serialization.OptionalDynamic;
import java.util.Map;
import java.util.Optional;
import net.minecraft.world.level.GameRules;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Game rule registration yields to another mod's later registration of one of our native rules (no duplicate crash),
 * and saved rules stored under the current game's ids ({@code keep_inventory}, {@code minecraft:raids}, ...) load into
 * the matching 1.21.1 rule (SYS-16).
 */
@Mixin(GameRules.class)
public abstract class GameRulesNativeMixin {
    @Shadow
    @Final
    private Map<GameRules.Key<?>, GameRules.Value<?>> rules;

    @Inject(method = "register", at = @At("HEAD"), cancellable = true)
    private static <T extends GameRules.Value<T>> void vbp$yieldNativeRule(String name, GameRules.Category category, GameRules.Type<T> type,
                                                                           CallbackInfoReturnable<GameRules.Key<T>> cir) {
        if (NativeRules.registeredByUs(name)) {
            GameRules.Key<T> key = new GameRules.Key<>(name, category);
            GameRulesTypesAccessor.vbp$types().remove(key);
            GameRulesTypesAccessor.vbp$types().put(key, type);
            NativeRules.yieldToOtherMod(name);
            VBParity.LOG.info("Another mod registered game rule {}; using its registration", name);
            cir.setReturnValue(key);
        }
    }

    @Inject(method = "loadFromTag", at = @At("TAIL"))
    private void vbp$loadNativeIds(DynamicLike<?> dynamic, CallbackInfo ci) {
        if (!com.coolfreeze23.vbparity.systems.core.Sw.on(ParityConfig.NATIVE_GAMERULE_IDS)) {
            return;
        }
        this.rules.forEach((key, value) -> {
            GameRuleIds.Rename rename = GameRuleIds.byLegacy(key.getId());
            if (rename == null) {
                return;
            }
            Optional<String> text = vbp$read(dynamic, rename.nativeId());
            if (text.isEmpty()) {
                text = vbp$read(dynamic, "minecraft:" + rename.nativeId());
            }
            text.ifPresent(s -> {
                String v = rename.inverted() ? Boolean.toString(!Boolean.parseBoolean(s)) : s;
                ((GameRuleValueInvoker) value).vbp$deserialize(v);
            });
        });
    }

    @Unique
    private static Optional<String> vbp$read(DynamicLike<?> dynamic, String id) {
        OptionalDynamic<?> field = dynamic.get(id);
        Optional<String> asString = field.asString().result();
        if (asString.isPresent()) {
            return asString;
        }
        // A typed save (booleans as bytes, integers as ints).
        return field.asNumber().result().map(n -> n instanceof Byte b && (b == 0 || b == 1) ? Boolean.toString(b == 1) : Integer.toString(n.intValue()));
    }
}
