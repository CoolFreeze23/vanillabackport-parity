package com.coolfreeze23.vbparity.player;

import net.minecraft.network.protocol.game.ServerboundInteractPacket;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.phys.Vec3;

/** Tells whether a {@link ServerboundInteractPacket} is an attack (as opposed to an interaction). */
public final class AttackPacketCheck implements ServerboundInteractPacket.Handler {
    private boolean attack;

    private AttackPacketCheck() {
    }

    public static boolean isAttack(ServerboundInteractPacket packet) {
        AttackPacketCheck check = new AttackPacketCheck();
        packet.dispatch(check);
        return check.attack;
    }

    @Override
    public void onInteraction(InteractionHand hand) {
    }

    @Override
    public void onInteraction(InteractionHand hand, Vec3 pos) {
    }

    @Override
    public void onAttack() {
        this.attack = true;
    }
}
