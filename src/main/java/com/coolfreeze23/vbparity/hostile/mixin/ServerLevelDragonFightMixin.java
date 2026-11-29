package com.coolfreeze23.vbparity.hostile.mixin;

import com.coolfreeze23.vbparity.hostile.DragonFightDimensions;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.dimension.end.EndDragonFight;
import net.minecraft.world.level.storage.WorldData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * HOS-B13: a level runs a dragon fight when its dimension type says {@code has_ender_dragon_fight}, as in the current
 * game. Without the field the 1.21.1 rule (the End with the End type) stays. Only the End's fight goes to
 * {@code level.dat}; another dimension's fight is saved in its own data folder.
 */
@Mixin(ServerLevel.class)
public abstract class ServerLevelDragonFightMixin {
    @Shadow
    private EndDragonFight dragonFight;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void vbp$fightByDimensionType(CallbackInfo ci) {
        if (!ParityConfig.on(ParityConfig.NATIVE_DRAGON_FIGHT_DIMENSIONS)) {
            return;
        }
        ServerLevel self = (ServerLevel) (Object) this;
        boolean wanted = DragonFightDimensions.hasFight(self.dimension(), self.dimensionTypeRegistration());
        if (!wanted) {
            this.dragonFight = null;
        } else if (this.dragonFight == null) {
            long seed = self.getServer().getWorldData().worldGenOptions().seed();
            DragonFightDimensions.Data data = DragonFightDimensions.Data.get(self);
            this.dragonFight = new EndDragonFight(self, seed, data.loaded());
            data.attach(this.dragonFight);
        }
    }

    @WrapWithCondition(method = "saveLevelData", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/storage/WorldData;setEndDragonFightData(Lnet/minecraft/world/level/dimension/end/EndDragonFight$Data;)V"))
    private boolean vbp$onlyTheEndInLevelDat(WorldData worldData, EndDragonFight.Data data) {
        return ((ServerLevel) (Object) this).dimension() == Level.END;
    }
}
