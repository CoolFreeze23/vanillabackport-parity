package com.coolfreeze23.vbparity.fnet.mixin.client;

import com.coolfreeze23.vbparity.fnet.client.ClientCodeOfConduct;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.nbt.CompoundTag;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** FIN-CLIENTUI-12: native {@code ServerData.acceptedCodeOfConduct} (hash of the accepted text, saved in servers.dat). */
@Mixin(ServerData.class)
public abstract class ServerDataCodeOfConductMixin implements ClientCodeOfConduct.Accepted {
    @Unique
    private int vbp$acceptedCodeOfConduct;

    @Override
    public int vbp$acceptedCodeOfConduct() {
        return this.vbp$acceptedCodeOfConduct;
    }

    @Override
    public void vbp$setAcceptedCodeOfConduct(int hash) {
        this.vbp$acceptedCodeOfConduct = hash;
    }

    @ModifyReturnValue(method = "write", at = @At("RETURN"))
    private CompoundTag vbp$writeAccepted(CompoundTag tag) {
        if (this.vbp$acceptedCodeOfConduct != 0) {
            tag.putInt("acceptedCodeOfConduct", this.vbp$acceptedCodeOfConduct);
        }
        return tag;
    }

    @Inject(method = "read", at = @At("RETURN"))
    private static void vbp$readAccepted(CompoundTag tag, CallbackInfoReturnable<ServerData> cir) {
        ((ClientCodeOfConduct.Accepted) cir.getReturnValue()).vbp$setAcceptedCodeOfConduct(tag.getInt("acceptedCodeOfConduct"));
    }
}
