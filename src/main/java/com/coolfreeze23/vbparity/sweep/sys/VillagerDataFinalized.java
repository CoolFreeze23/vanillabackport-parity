package com.coolfreeze23.vbparity.sweep.sys;

/**
 * Native {@code VillagerDataHolder.getVillagerDataFinalized / setVillagerDataFinalized}, on villagers (this package's
 * mixin) and zombie villagers (the undead package's {@code ZombieVillagerTypeMixin}).
 */
public interface VillagerDataFinalized {
    boolean vbp$villagerDataFinalized();

    void vbp$setVillagerDataFinalized(boolean finalized);
}
