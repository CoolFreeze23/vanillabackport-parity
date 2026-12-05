package com.coolfreeze23.vbparity.lclient.client;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Vec3i;
import net.minecraft.world.level.block.entity.StructureBlockEntity;

/** Native 26.2 StructureBlockEntity.getRenderableBox: the outline box after mirror and rotation, local to the block. */
public final class NativeStructureBox {
    /** Native corner-edge tint: 0.9 grey (229) multiplied by 0x77 per channel, integer ARGB.multiply, = 106. */
    public static final float CORNER = 106.0F / 255.0F;

    private NativeStructureBox() {
    }

    /** Returns {x, y, z, sizeX, sizeY, sizeZ}: the minimum corner relative to the block and the box size. */
    public static int[] box(StructureBlockEntity be) {
        BlockPos pos = be.getStructurePos();
        Vec3i size = be.getStructureSize();
        int xOrigin = pos.getX();
        int zOrigin = pos.getZ();
        int y0 = pos.getY();
        int y1 = y0 + size.getY();
        int xDiff;
        int zDiff;
        switch (be.getMirror()) {
            case LEFT_RIGHT -> {
                xDiff = size.getX();
                zDiff = -size.getZ();
            }
            case FRONT_BACK -> {
                xDiff = -size.getX();
                zDiff = size.getZ();
            }
            default -> {
                xDiff = size.getX();
                zDiff = size.getZ();
            }
        }
        int x0;
        int z0;
        int x1;
        int z1;
        switch (be.getRotation()) {
            case CLOCKWISE_90 -> {
                x0 = zDiff < 0 ? xOrigin : xOrigin + 1;
                z0 = xDiff < 0 ? zOrigin + 1 : zOrigin;
                x1 = x0 - zDiff;
                z1 = z0 + xDiff;
            }
            case CLOCKWISE_180 -> {
                x0 = xDiff < 0 ? xOrigin : xOrigin + 1;
                z0 = zDiff < 0 ? zOrigin : zOrigin + 1;
                x1 = x0 - xDiff;
                z1 = z0 - zDiff;
            }
            case COUNTERCLOCKWISE_90 -> {
                x0 = zDiff < 0 ? xOrigin + 1 : xOrigin;
                z0 = xDiff < 0 ? zOrigin : zOrigin + 1;
                x1 = x0 + zDiff;
                z1 = z0 - xDiff;
            }
            default -> {
                x0 = xDiff < 0 ? xOrigin + 1 : xOrigin;
                z0 = zDiff < 0 ? zOrigin + 1 : zOrigin;
                x1 = x0 + xDiff;
                z1 = z0 + zDiff;
            }
        }
        int x = Math.min(x0, x1);
        int y = Math.min(y0, y1);
        int z = Math.min(z0, z1);
        return new int[] {x, y, z, Math.max(x0, x1) - x, Math.max(y0, y1) - y, Math.max(z0, z1) - z};
    }
}
