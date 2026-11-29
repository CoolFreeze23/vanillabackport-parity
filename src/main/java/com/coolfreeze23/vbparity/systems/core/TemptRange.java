package com.coolfreeze23.vbparity.systems.core;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import net.minecraft.core.Holder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;

/** SYS-19: native tempt goals and the tempting sensor read the {@code tempt_range} attribute. */
public final class TemptRange {
    private TemptRange() {
    }

    /** The mob's {@code tempt_range}, or {@code fallback} when the switch is off or the mob has no such attribute. */
    public static double of(LivingEntity mob, double fallback) {
        if (!com.coolfreeze23.vbparity.systems.core.Sw.on(ParityConfig.NATIVE_ATTRIBUTES)) {
            return fallback;
        }
        Holder<Attribute> tempt = NativeAttributes.temptRange();
        AttributeInstance instance = tempt == null ? null : mob.getAttribute(tempt);
        return instance == null ? fallback : instance.getValue();
    }

    public static boolean has(LivingEntity mob) {
        Holder<Attribute> tempt = NativeAttributes.temptRange();
        return com.coolfreeze23.vbparity.systems.core.Sw.on(ParityConfig.NATIVE_ATTRIBUTES) && tempt != null && mob.getAttribute(tempt) != null;
    }
}
