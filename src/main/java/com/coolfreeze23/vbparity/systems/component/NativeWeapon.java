package com.coolfreeze23.vbparity.systems.component;

import net.minecraft.world.item.DiggerItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.MaceItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.TridentItem;

/** Helpers for the native {@code weapon} component. */
public final class NativeWeapon {
    private NativeWeapon() {
    }

    /** The 1.21.1 classes whose {@code postHurtEnemy} damages the item (WeaponDamageMixin swaps their amount). */
    public static boolean selfDamaging(Item item) {
        return item instanceof SwordItem || item instanceof DiggerItem || item instanceof TridentItem || item instanceof MaceItem;
    }
}
