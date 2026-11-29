package com.coolfreeze23.vbparity.systems.entity.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import java.io.File;
import net.minecraft.world.level.storage.DimensionDataStorage;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * SYS-32 (saved data): the current game keeps some saved data under namespaced paths ({@code data/minecraft/random_sequences.dat},
 * {@code data/<ns>/command_storage.dat}, {@code data/minecraft/maps/last_id.dat}) with the same content as the 1.21.1 files
 * ({@code random_sequences.dat}, {@code command_storage_<ns>.dat}, {@code idcounts.dat}). When the 1.21.1 file is missing and the
 * native one exists, the native one is read. Saving still writes the 1.21.1 file, so the world stays readable without the add-on.
 */
@Mixin(DimensionDataStorage.class)
public abstract class SavedDataNativePathMixin {
    @Shadow
    @Final
    private File dataFolder;

    @ModifyVariable(method = "readSavedData", at = @At("HEAD"), argsOnly = true)
    private String vbp$nativePath(String filename) {
        if (!ParityConfig.NATIVE_NBT_KEYS.get() || new File(this.dataFolder, filename + ".dat").exists()) {
            return filename;
        }
        String nativeName = null;
        if (filename.equals("random_sequences")) {
            nativeName = "minecraft/random_sequences";
        } else if (filename.equals("idcounts")) {
            nativeName = "minecraft/maps/last_id";
        } else if (filename.startsWith("command_storage_")) {
            nativeName = filename.substring("command_storage_".length()) + "/command_storage";
        }
        return nativeName != null && new File(this.dataFolder, nativeName + ".dat").exists() ? nativeName : filename;
    }
}
