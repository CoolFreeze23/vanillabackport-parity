package com.coolfreeze23.vbparity.systems.core;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.EntityType;
import org.jetbrains.annotations.Nullable;

/**
 * SYS-06: the current game's bee (0.55 x 0.5, eye 0.3) and rabbit (0.49 x 0.6, eye 0.59; baby 0.24 x 0.4, eye 0.39) boxes.
 */
public final class MobDimensions {
    public static final EntityDimensions BEE = EntityDimensions.scalable(0.55F, 0.5F).withEyeHeight(0.3F);
    public static final EntityDimensions RABBIT = EntityDimensions.scalable(0.49F, 0.6F).withEyeHeight(0.59F);
    public static final EntityDimensions BABY_RABBIT = EntityDimensions.scalable(0.24F, 0.4F).withEyeHeight(0.39F);

    private MobDimensions() {
    }

    /** The native dimensions of the type, or null to keep 1.21.1's. */
    @Nullable
    public static EntityDimensions forType(EntityType<?> type) {
        if (type != EntityType.BEE && type != EntityType.RABBIT || !Sw.on(ParityConfig.NATIVE_MOB_DIMENSIONS)) {
            return null;
        }
        return type == EntityType.BEE ? BEE : RABBIT;
    }
}
