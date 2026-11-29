package com.coolfreeze23.vbparity.animals.mount.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import java.util.function.Function;
import java.util.function.Predicate;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.goat.Goat;
import net.minecraft.world.entity.animal.goat.GoatAi;
import net.minecraft.world.level.GameRules;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * PAS-BE-07: goats ram armour stands only while mobGriefing is on.
 * PAS-BE-13: every goat breaks its horn with the normal horn-break sound (the screaming one no longer exists).
 */
@Mixin(GoatAi.class)
public abstract class GoatAiNativeMixin {
    @ModifyArg(method = "<clinit>", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/ai/targeting/TargetingConditions;selector(Ljava/util/function/Predicate;)Lnet/minecraft/world/entity/ai/targeting/TargetingConditions;"))
    private static Predicate<LivingEntity> vbp$armorStandGriefing(Predicate<LivingEntity> selector) {
        return target -> selector.test(target) && (!ParityConfig.NATIVE_GOAT_RAM_GRIEFING.get()
            || target.getType() != EntityType.ARMOR_STAND || target.level().getGameRules().getBoolean(GameRules.RULE_MOBGRIEFING));
    }

    @ModifyArg(method = "initRamActivity", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/ai/behavior/RamTarget;<init>(Ljava/util/function/Function;Lnet/minecraft/world/entity/ai/targeting/TargetingConditions;FLjava/util/function/ToDoubleFunction;Ljava/util/function/Function;Ljava/util/function/Function;)V"), index = 5)
    private static Function<Goat, SoundEvent> vbp$hornBreakSound(Function<Goat, SoundEvent> sound) {
        return goat -> ParityConfig.NATIVE_GOAT_HORNS.get() ? SoundEvents.GOAT_HORN_BREAK : sound.apply(goat);
    }
}
