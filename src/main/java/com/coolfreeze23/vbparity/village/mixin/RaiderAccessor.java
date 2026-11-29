package com.coolfreeze23.vbparity.village.mixin;

import java.util.function.Predicate;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.raid.Raider;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** PAS-RD-02: {@code Raider.ALLOWED_ITEMS} (a live ominous banner without pickup delay). */
@Mixin(Raider.class)
public interface RaiderAccessor {
    @Accessor("ALLOWED_ITEMS")
    static Predicate<ItemEntity> vbp$allowedItems() {
        throw new AssertionError();
    }
}
