package com.coolfreeze23.vbparity.systems.component.mixin;

import com.coolfreeze23.vbparity.systems.component.NativeEntityPredicates;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.mojang.serialization.Codec;
import net.minecraft.advancements.critereon.ContextAwarePredicate;
import net.minecraft.advancements.critereon.EntityPredicate;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** The current game's entity predicate format (NativeEntityPredicates) on the 1.21.1 codecs, and its extra checks. */
@Mixin(EntityPredicate.class)
public abstract class EntityPredicateMixin {
    @Shadow
    @Final
    @Mutable
    public static Codec<EntityPredicate> CODEC;

    @Shadow
    @Final
    @Mutable
    public static Codec<ContextAwarePredicate> ADVANCEMENT_CODEC;

    @Inject(method = "<clinit>", at = @At("TAIL"))
    private static void vbp$nativeFormat(CallbackInfo ci) {
        CODEC = NativeEntityPredicates.wrap(CODEC);
        ADVANCEMENT_CODEC = Codec.withAlternative(ContextAwarePredicate.CODEC, CODEC, EntityPredicate::wrap);
    }

    @ModifyReturnValue(method = "matches(Lnet/minecraft/server/level/ServerLevel;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/entity/Entity;)Z",
        at = @At("RETURN"))
    private boolean vbp$nativeExtras(boolean original, ServerLevel level, Vec3 position, Entity entity) {
        return original && NativeEntityPredicates.testExtras((EntityPredicate) (Object) this, entity);
    }
}
