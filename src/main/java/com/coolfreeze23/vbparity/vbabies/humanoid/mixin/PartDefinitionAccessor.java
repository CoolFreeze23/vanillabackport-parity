package com.coolfreeze23.vbparity.vbabies.humanoid.mixin;

import java.util.Map;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.PartDefinition;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Read access to the parts of a mesh definition, for the native (26.2) PartDefinition helpers in {@code MeshOps}. */
@Mixin(PartDefinition.class)
public interface PartDefinitionAccessor {
    @Accessor("children")
    Map<String, PartDefinition> vbp$children();

    @Accessor("partPose")
    PartPose vbp$partPose();
}
