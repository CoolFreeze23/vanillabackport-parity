package com.coolfreeze23.vbparity.wild.mixin;

import com.coolfreeze23.vbparity.wild.map.NativeMaps;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.MapItem;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.StructureManager;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.minecraft.world.level.saveddata.maps.MapDecorationType;
import net.minecraft.world.level.saveddata.maps.MapId;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.functions.ExplorationMapFunction;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * WILD-12 / WILD-13: native 26.3 ExplorationMapFunction#run for the native map items (1.21.1 only turns minecraft:map into
 * a new filled_map). The stack itself gets the new map data, so it stays an abandoned_camp_map etc. With
 * skip_existing_chunks the structure of the destination set that contains the loot position is claimed first (one
 * reference added), so a map never leads back to the structure it was found in. An unresolved map is returned unchanged,
 * without map data, for the loot table's filter to drop. filled_map and every other item keep the 1.21.1 path.
 */
@Mixin(ExplorationMapFunction.class)
public abstract class ExplorationMapFunctionMixin {
    @Shadow
    @Final
    private TagKey<Structure> destination;
    @Shadow
    @Final
    private Holder<MapDecorationType> mapDecoration;
    @Shadow
    @Final
    private byte zoom;
    @Shadow
    @Final
    private int searchRadius;
    @Shadow
    @Final
    private boolean skipKnownStructures;

    @Inject(method = "run", at = @At("HEAD"), cancellable = true)
    private void vbp$nativeMapItem(ItemStack stack, LootContext context, CallbackInfoReturnable<ItemStack> cir) {
        if (!NativeMaps.isNativeMap(stack)) {
            return;
        }
        cir.setReturnValue(stack);
        Vec3 lootPos = context.getParamOrNull(LootContextParams.ORIGIN);
        if (lootPos == null) {
            return;
        }
        ServerLevel level = context.getLevel();
        BlockPos lootBlockPos = BlockPos.containing(lootPos);
        if (this.skipKnownStructures) {
            this.vbp$claimStructureAt(level, lootBlockPos);
        }
        BlockPos target = level.findNearestMapStructure(this.destination, lootBlockPos, this.searchRadius, this.skipKnownStructures);
        if (target == null) {
            return;
        }
        // Native MapItem.applyNewSavedData: the same steps as 1.21.1 MapItem.create, on this stack.
        MapItemSavedData data = MapItemSavedData.createFresh(target.getX(), target.getZ(), this.zoom, true, true, level.dimension());
        MapId id = level.getFreeMapId();
        level.setMapData(id, data);
        stack.set(DataComponents.MAP_ID, id);
        MapItem.renderBiomePreviewMap(level, stack);
        MapItemSavedData.addTargetDecoration(stack, target, "+", this.mapDecoration);
    }

    /** Native StructureManager#getStructureAt(pos, destination) + addReference when it can still be referenced. */
    private void vbp$claimStructureAt(ServerLevel level, BlockPos pos) {
        StructureManager structures = level.structureManager();
        Registry<Structure> registry = level.registryAccess().registryOrThrow(Registries.STRUCTURE);
        for (StructureStart start : structures.startsForStructure(new ChunkPos(pos), s -> registry.wrapAsHolder(s).is(this.destination))) {
            if (start.getBoundingBox().isInside(pos)) {
                if (start.isValid() && start.canBeReferenced()) {
                    structures.addReference(start);
                }
                return;
            }
        }
    }
}
