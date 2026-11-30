package com.coolfreeze23.vbparity.rdata.mixin;

import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.stream.Stream;
import net.minecraft.FileUtil;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.levelgen.structure.templatesystem.StructureTemplateManager;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;

/**
 * DATA-S05: saved structure templates live in {@code generated/<namespace>/structure/}, the native folder, so templates
 * copied from a native world are found and saves land where native looks. Templates of older worlds in the 1.21.1
 * {@code structures/} folder are still listed and loaded when the native folder has no file of that name (native moves
 * the folder once at upgrade; reading both keeps the world loading in 1.21.1 without this mod as well).
 */
@Mixin(StructureTemplateManager.class)
public abstract class GeneratedStructureDirMixin {
    @Unique
    private static final String VBP$LEGACY = "structures";

    @Shadow
    @Final
    private Path generatedDir;

    @Shadow
    private void listFolderContents(Path folder, String namespace, String extension, Consumer<ResourceLocation> output) {
        throw new AssertionError();
    }

    @ModifyConstant(method = {"createAndValidatePathToGeneratedStructure", "listGenerated"}, constant = @Constant(stringValue = "structures"))
    private String vbp$nativeFolder(String folder) {
        return ParityConfig.on(ParityConfig.NATIVE_GENERATED_STRUCTURE_DIR) ? "structure" : folder;
    }

    @WrapOperation(method = "loadFromGenerated", at = @At(value = "INVOKE",
        target = "Lnet/minecraft/world/level/levelgen/structure/templatesystem/StructureTemplateManager;createAndValidatePathToGeneratedStructure(Lnet/minecraft/resources/ResourceLocation;Ljava/lang/String;)Ljava/nio/file/Path;"))
    private Path vbp$legacyFallback(StructureTemplateManager manager, ResourceLocation id, String extension, Operation<Path> original) {
        Path path = original.call(manager, id, extension);
        if (!ParityConfig.on(ParityConfig.NATIVE_GENERATED_STRUCTURE_DIR) || Files.exists(path)) {
            return path;
        }
        try {
            Path legacy = FileUtil.createPathToResource(this.generatedDir.resolve(id.getNamespace()).resolve(VBP$LEGACY), id.getPath(), extension);
            return legacy.startsWith(this.generatedDir) && FileUtil.isPathNormalized(legacy) && Files.exists(legacy) ? legacy : path;
        } catch (InvalidPathException e) {
            return path;
        }
    }

    @ModifyReturnValue(method = "listGenerated", at = @At("RETURN"))
    private Stream<ResourceLocation> vbp$listLegacy(Stream<ResourceLocation> listed) {
        if (!ParityConfig.on(ParityConfig.NATIVE_GENERATED_STRUCTURE_DIR) || !Files.isDirectory(this.generatedDir)) {
            return listed;
        }
        List<ResourceLocation> legacy = new ArrayList<>();
        try (DirectoryStream<Path> namespaces = Files.newDirectoryStream(this.generatedDir, Files::isDirectory)) {
            for (Path namespace : namespaces) {
                Path folder = namespace.resolve(VBP$LEGACY);
                if (Files.isDirectory(folder)) {
                    this.listFolderContents(folder, namespace.getFileName().toString(), ".nbt", legacy::add);
                }
            }
        } catch (IOException e) {
            return listed;
        }
        return Stream.concat(listed, legacy.stream()).distinct();
    }
}
