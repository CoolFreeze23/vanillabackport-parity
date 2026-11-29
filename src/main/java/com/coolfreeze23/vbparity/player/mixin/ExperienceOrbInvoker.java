package com.coolfreeze23.vbparity.player.mixin;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(ExperienceOrb.class)
public interface ExperienceOrbInvoker {
    @Invoker("tryMergeToExisting")
    static boolean vbp$tryMergeToExisting(ServerLevel level, Vec3 pos, int amount) {
        throw new AssertionError();
    }
}
