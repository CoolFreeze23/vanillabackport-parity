package com.coolfreeze23.vbparity.vbabies.humanoid;

import com.coolfreeze23.vbparity.vbabies.humanoid.mixin.PartDefinitionAccessor;
import java.util.ArrayList;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.PartDefinition;

/** Native 26.2 PartDefinition helpers that 1.21.1 lacks (clearChild, clearRecursively, retainPartsAndChildren, retainExactParts). */
public final class MeshOps {
    private MeshOps() {
    }

    private static Map<String, PartDefinition> children(PartDefinition part) {
        return ((PartDefinitionAccessor) part).vbp$children();
    }

    /** Native PartDefinition.clearChild: the child loses its cubes, keeps its pose and children. */
    public static PartDefinition clearChild(PartDefinition parent, String name) {
        PartDefinition child = children(parent).get(name);
        if (child == null) {
            throw new IllegalArgumentException("No child with name: " + name);
        }
        return parent.addOrReplaceChild(name, CubeListBuilder.create(), ((PartDefinitionAccessor) child).vbp$partPose());
    }

    /** Native PartDefinition.clearRecursively: every descendant loses its cubes (this part keeps its own). */
    public static PartDefinition clearRecursively(PartDefinition part) {
        for (String name : new ArrayList<>(children(part).keySet())) {
            clearRecursively(clearChild(part, name));
        }
        return part;
    }

    public static void retainPartsAndChildren(PartDefinition part, Set<String> parts) {
        for (String name : new ArrayList<>(children(part).keySet())) {
            if (!parts.contains(name)) {
                retainPartsAndChildren(clearChild(part, name), parts);
            }
        }
    }

    public static void retainExactParts(PartDefinition part, Set<String> parts) {
        for (String name : new ArrayList<>(children(part).keySet())) {
            PartDefinition child = children(part).get(name);
            if (parts.contains(name)) {
                clearRecursively(child);
            } else {
                retainExactParts(clearChild(part, name), parts);
            }
        }
    }
}
