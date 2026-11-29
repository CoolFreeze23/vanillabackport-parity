package com.coolfreeze23.vbparity.vengine;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.coolfreeze23.vbparity.vclient.Switch;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;

/**
 * CL-18: beds and signs drawn as block models (native: BedBlock and the sign blocks no longer have an entity render
 * shape; the 26.2 blockstates point at block/&lt;color&gt;_bed_head|foot and block/&lt;wood&gt;_sign_rot_0..3,
 * _wall_sign, _hanging_sign_rot_0..3, _hanging_sign_attached_rot_0..3 and _wall_hanging_sign, with the repacked
 * block textures). Only the 16 vanilla beds and the signs of the vanilla, pale oak and poplar woods get it: the
 * native_baked_beds_signs pack ships block models for exactly these, so other mods' beds and signs keep their
 * block-entity rendering. The block entities still draw sign text and the item forms, like native.
 */
public final class BakedBedsSigns {
    private BakedBedsSigns() {
    }

    public static final List<String> COLORS = List.of("white", "orange", "magenta", "light_blue", "yellow", "lime", "pink", "gray",
        "light_gray", "cyan", "purple", "blue", "brown", "green", "red", "black");
    public static final List<String> WOODS = List.of("oak", "spruce", "birch", "jungle", "acacia", "dark_oak", "mangrove", "cherry", "bamboo",
        "crimson", "warped", "pale_oak", "poplar");
    private static Set<Block> blocks;

    public static boolean baked(Block block) {
        if (!Switch.on(ParityConfig.NATIVE_BAKED_BEDS_SIGNS)) {
            return false;
        }
        Set<Block> set = blocks;
        if (set == null) {
            set = Collections.newSetFromMap(new IdentityHashMap<>());
            for (String color : COLORS) {
                add(set, color + "_bed");
            }
            for (String wood : WOODS) {
                for (String suffix : new String[] {"_sign", "_wall_sign", "_hanging_sign", "_wall_hanging_sign"}) {
                    add(set, wood + suffix);
                }
            }
            blocks = set;
        }
        return set.contains(block);
    }

    private static void add(Set<Block> set, String id) {
        ResourceLocation key = ResourceLocation.withDefaultNamespace(id);
        if (BuiltInRegistries.BLOCK.containsKey(key)) {
            set.add(BuiltInRegistries.BLOCK.get(key));
        }
    }
}
