package com.coolfreeze23.vbparity.player.mixin;

import com.coolfreeze23.vbparity.player.PlayerTags;
import com.coolfreeze23.vbparity.shared.ParityConfig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.storage.LevelData;
import net.minecraft.world.level.saveddata.maps.MapDecoration;
import net.minecraft.world.level.saveddata.maps.MapDecorationType;
import net.minecraft.world.level.saveddata.maps.MapDecorationTypes;
import net.minecraft.world.level.saveddata.maps.MapItemSavedData;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * The current game's map markers.
 * <ul>
 *   <li>VP-UI05 (native_map_pumpkin): a player wearing anything in {@code #map_invisibility_equipment} (carved pumpkin) in a
 *   non-hand slot is removed from every other player's map.</li>
 *   <li>VP-UI18 (native_map_decorations): Nether markers spin with game time, not day time; on an unlimited-tracking
 *   (explorer) map a non-player marker outside the map is clamped to the edge instead of deleted.</li>
 * </ul>
 */
@Mixin(MapItemSavedData.class)
public abstract class MapItemSavedDataMixin {
    @Shadow
    @Final
    public byte scale;
    @Shadow
    @Final
    public int centerX;
    @Shadow
    @Final
    public int centerZ;
    @Shadow
    @Final
    public ResourceKey<Level> dimension;
    @Shadow
    @Final
    private boolean unlimitedTracking;
    @Shadow
    @Final
    private List<MapItemSavedData.HoldingPlayer> carriedBy;
    @Shadow
    @Final
    Map<String, MapDecoration> decorations;
    @Shadow
    private int trackedDecorationCount;

    @Shadow
    public abstract void removeDecoration(String identifier);

    @Shadow
    private void setDecorationsDirty() {
        throw new AssertionError();
    }

    @Inject(method = "tickCarriedBy", at = @At("TAIL"))
    private void vbp$pumpkinHides(Player ticking, ItemStack mapStack, CallbackInfo ci) {
        if (!ParityConfig.NATIVE_MAP_PUMPKIN.get()) {
            return;
        }
        for (MapItemSavedData.HoldingPlayer holder : List.copyOf(this.carriedBy)) {
            Player other = holder.player;
            if (!other.equals(ticking) && vbp$wearsInvisibility(other)) {
                this.removeDecoration(other.getName().getString());
            }
        }
    }

    @Unique
    private static boolean vbp$wearsInvisibility(Player player) {
        for (EquipmentSlot slot : EquipmentSlot.values()) {
            if (slot != EquipmentSlot.MAINHAND && slot != EquipmentSlot.OFFHAND && player.getItemBySlot(slot).is(PlayerTags.MAP_INVISIBILITY_EQUIPMENT)) {
                return true;
            }
        }
        return false;
    }

    @WrapOperation(method = "addDecoration", at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/storage/LevelData;getDayTime()J"))
    private long vbp$netherSpinGameTime(LevelData data, Operation<Long> original) {
        return ParityConfig.NATIVE_MAP_DECORATIONS.get() ? data.getGameTime() : original.call(data);
    }

    @Inject(method = "addDecoration", at = @At("HEAD"), cancellable = true)
    private void vbp$clampOffMapMarker(Holder<MapDecorationType> type, @Nullable LevelAccessor level, String id, double x, double z, double yRot,
                                       @Nullable Component name, CallbackInfo ci) {
        if (!ParityConfig.NATIVE_MAP_DECORATIONS.get() || !this.unlimitedTracking || type.is(MapDecorationTypes.PLAYER)) {
            return;
        }
        int size = 1 << this.scale;
        float fx = (float) (x - this.centerX) / size;
        float fz = (float) (z - this.centerZ) / size;
        if (fx >= -63.0F && fz >= -63.0F && fx <= 63.0F && fz <= 63.0F) {
            return;
        }
        ci.cancel();
        byte rotation;
        if (this.dimension == Level.NETHER && level != null) {
            int s = (int) (level.getLevelData().getGameTime() / 10L);
            rotation = (byte) (s * s * 34187121 + s * 121 >> 15 & 15);
        } else {
            double adjusted = yRot < 0.0 ? yRot - 8.0 : yRot + 8.0;
            rotation = (byte) (adjusted * 16.0 / 360.0);
        }
        MapDecoration decoration = new MapDecoration(type, vbp$clamp(fx), vbp$clamp(fz), rotation, Optional.ofNullable(name));
        MapDecoration previous = this.decorations.put(id, decoration);
        if (!decoration.equals(previous)) {
            if (previous != null && previous.type().value().trackCount()) {
                this.trackedDecorationCount--;
            }
            if (type.value().trackCount()) {
                this.trackedDecorationCount++;
            }
            this.setDecorationsDirty();
        }
    }

    /** Native {@code clampMapCoordinate}. */
    @Unique
    private static byte vbp$clamp(float delta) {
        if (delta <= -63.0F) {
            return -128;
        }
        return delta >= 63.0F ? 127 : (byte) (int) (delta * 2.0F + 0.5);
    }
}
