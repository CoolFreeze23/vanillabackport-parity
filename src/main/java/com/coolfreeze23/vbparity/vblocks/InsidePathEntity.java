package com.coolfreeze23.vbparity.vblocks;

import net.minecraft.world.phys.Vec3;

/**
 * VBLK-X01: native Entity.applyEffectsFromBlocks and its movement recording, added to every Entity by
 * EntityInsidePathMixin. Call sites follow native 26.2 (LivingEntity.aiStep after travel, ItemEntity, PrimedTnt,
 * FallingBlockEntity, ExperienceOrb, projectiles, boats, minecarts, end crystal, dragon, piston pushes).
 */
public interface InsidePathEntity {
    /** Native applyEffectsFromBlocks(): the recorded movements of this tick, then the end position. */
    void vbp$applyEffectsFromBlocks();

    /** Native applyEffectsFromBlocksForLastMovements(). */
    void vbp$applyEffectsFromBlocksForLastMovements();

    /** Native applyEffectsFromBlocks(from, to). */
    void vbp$applyEffectsFromBlocks(Vec3 from, Vec3 to);

    /** Native removeLatestMovementRecording(). */
    void vbp$removeLatestMovementRecording();

    /** Native clearMovementThisTick(). */
    void vbp$clearMovementThisTick();

    static boolean on() {
        return VBlocks.on(com.coolfreeze23.vbparity.shared.ParityConfig.NATIVE_INSIDE_BLOCK_PATH);
    }
}
