package com.coolfreeze23.vbparity.sweep.sys.mixin;

import com.coolfreeze23.vbparity.sweep.sys.TrialSpawnerConfigs;
import com.coolfreeze23.vbparity.vblocks.mixin.TrialSpawnerAccessors;
import java.util.Optional;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.entity.TrialSpawnerBlockEntity;
import net.minecraft.world.level.block.entity.trialspawner.TrialSpawner;
import net.minecraft.world.level.block.entity.trialspawner.TrialSpawnerConfig;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * SYS-32 trial-spawner registry configs on the block entity (26.2 {@code TrialSpawner.FullConfig}: {@code normal_config}
 * and {@code ominous_config} are {@code Holder<TrialSpawnerConfig>}s, a registry id or an inline config).
 * <p>
 * On load, a side given by id (or a vanilla chamber config, through the native data-fix table, or ids the add-on saved)
 * takes the registry entry as it is, without 1.21.1's merge of the normal config under the ominous one (native has no
 * such merge, and it gave reloaded ominous breeze spawners one simultaneous mob instead of two). An id with no registry
 * entry fails the whole config, which falls back to the defaults, as natively. The 1.21.1 inline configs are still
 * written, and the ids beside them, so a world opened without the add-on keeps its spawners.
 */
@Mixin(TrialSpawnerBlockEntity.class)
public abstract class TrialSpawnerConfigRefMixin {
    @Shadow
    private TrialSpawner trialSpawner;

    @Unique
    @Nullable
    private ResourceLocation[] vbp$ids;
    @Unique
    @Nullable
    private TrialSpawnerConfig[] vbp$resolved;

    @ModifyVariable(method = "loadAdditional", at = @At("HEAD"), argsOnly = true)
    private CompoundTag vbp$resolveIds(CompoundTag tag, CompoundTag same, HolderLookup.Provider registries) {
        this.vbp$ids = null;
        this.vbp$resolved = null;
        if (!TrialSpawnerConfigs.on()) {
            return tag;
        }
        ResourceLocation[] ids = TrialSpawnerConfigs.idsIn(tag);
        if (ids == null) {
            return tag;
        }
        CompoundTag copy = tag.copy();
        copy.remove(TrialSpawnerConfigs.IDS_KEY);
        TrialSpawnerConfig[] resolved = new TrialSpawnerConfig[2];
        String[] keys = {"normal_config", "ominous_config"};
        boolean failed = false;
        for (int i = 0; i < 2; i++) {
            if (ids[i] == null && copy.get(keys[i]) instanceof CompoundTag) {
                continue;
            }
            Optional<TrialSpawnerConfig> config = TrialSpawnerConfigs.lookup(registries, ids[i]);
            if (config.isEmpty()) {
                failed = true;
            } else {
                resolved[i] = config.get();
            }
            copy.remove(keys[i]);
        }
        if (failed) {
            // native: the FullConfig does not decode, so both configs are the defaults
            copy.remove("normal_config");
            copy.remove("ominous_config");
            resolved[0] = TrialSpawnerConfig.DEFAULT;
            resolved[1] = TrialSpawnerConfig.DEFAULT;
            ids = null;
        } else if (copy.contains("normal_config")) {
            // the other side is inline: keep 1.21.1 out of the merge by giving it nothing to merge into
            copy.remove("ominous_config");
        }
        this.vbp$ids = ids;
        this.vbp$resolved = resolved;
        return copy;
    }

    @Inject(method = "loadAdditional", at = @At("TAIL"))
    private void vbp$applyIds(CompoundTag tag, HolderLookup.Provider registries, CallbackInfo ci) {
        TrialSpawnerConfig[] resolved = this.vbp$resolved;
        if (resolved == null) {
            return;
        }
        TrialSpawnerAccessors spawner = (TrialSpawnerAccessors) (Object) this.trialSpawner;
        if (resolved[0] != null) {
            spawner.vbp$setNormalConfig(resolved[0]);
        }
        if (resolved[1] != null) {
            spawner.vbp$setOminousConfig(resolved[1]);
        }
        this.vbp$resolved = null;
    }

    @Inject(method = "saveAdditional", at = @At("TAIL"))
    private void vbp$saveIds(CompoundTag tag, HolderLookup.Provider registries, CallbackInfo ci) {
        ResourceLocation[] ids = this.vbp$ids;
        if (ids != null && ids[0] != null && ids[1] != null && TrialSpawnerConfigs.on()) {
            CompoundTag out = new CompoundTag();
            out.putString("normal", ids[0].toString());
            out.putString("ominous", ids[1].toString());
            tag.put(TrialSpawnerConfigs.IDS_KEY, out);
        }
    }
}
