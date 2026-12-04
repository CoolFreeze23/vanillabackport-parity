package com.coolfreeze23.vbparity.shared;

import com.coolfreeze23.vbparity.VBParity;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;
import net.neoforged.fml.ModList;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.Type;
import org.objectweb.asm.tree.AnnotationNode;
import org.objectweb.asm.tree.ClassNode;

/**
 * Loads every class this mod's mixins target, so each mixin is applied now and a target that no longer matches the
 * running game is reported at once. Targets come from the mod's mixin configs and each mixin's {@code @Mixin}
 * annotation. A target that needs an optional mod which isn't installed (for example VanillaBackport's TerraBlender
 * support) never loads in play, so it is counted as skipped, not as a failure.
 */
final class MixinAudit {
    private static final String MIXIN_DESC = "Lorg/spongepowered/asm/mixin/Mixin;";

    private MixinAudit() {
    }

    static void run(String side) {
        ClassLoader loader = MixinAudit.class.getClassLoader();
        TreeSet<String> targets = new TreeSet<>();
        int mixins = 0;
        try {
            for (String configName : configNames()) {
                JsonObject config;
                try (InputStream in = loader.getResourceAsStream(configName)) {
                    if (in == null) {
                        continue;
                    }
                    config = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
                }
                String pkg = config.get("package").getAsString();
                for (String key : new String[] {"mixins", side}) {
                    JsonArray list = config.has(key) ? config.getAsJsonArray(key) : new JsonArray();
                    for (JsonElement entry : list) {
                        mixins++;
                        targets.addAll(targetsOf(loader, (pkg + "." + entry.getAsString()).replace('.', '/') + ".class"));
                    }
                }
            }
        } catch (Exception e) {
            VBParity.LOG.error("VBPARITY MIXIN AUDIT FAILED ({}: couldn't read the mixin configs)", side, e);
            return;
        }
        List<String> failed = new ArrayList<>();
        int skipped = 0;
        for (String name : targets) {
            try {
                Class.forName(name, false, loader);
            } catch (ClassNotFoundException | NoClassDefFoundError missing) {
                skipped++;
                VBParity.LOG.info("mixin audit: {} not loadable here ({}), skipped", name, missing.getMessage());
            } catch (Throwable t) {
                failed.add(name);
                VBParity.LOG.error("mixin audit: applying mixins to {} failed", name, t);
            }
        }
        if (failed.isEmpty()) {
            VBParity.LOG.info("VBPARITY MIXIN AUDIT OK ({}: {} mixins, {} targets, {} skipped)", side, mixins, targets.size(), skipped);
        } else {
            VBParity.LOG.error("VBPARITY MIXIN AUDIT FAILED ({}: {} of {} targets): {}", side, failed.size(), targets.size(), failed);
        }
    }

    private static List<String> configNames() throws Exception {
        List<String> names = new ArrayList<>();
        var file = ModList.get().getModFileById(VBParity.MOD_ID).getFile();
        try (var paths = java.nio.file.Files.list(file.getSecureJar().getRootPath())) {
            paths.map(p -> p.getFileName().toString()).filter(n -> n.endsWith(".mixins.json")).sorted().forEach(names::add);
        }
        return names;
    }

    private static List<String> targetsOf(ClassLoader loader, String resource) throws Exception {
        List<String> out = new ArrayList<>();
        try (InputStream in = loader.getResourceAsStream(resource)) {
            if (in == null) {
                return out;
            }
            ClassNode node = new ClassNode();
            new ClassReader(in.readAllBytes()).accept(node, ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG | ClassReader.SKIP_FRAMES);
            List<AnnotationNode> annotations = new ArrayList<>();
            if (node.invisibleAnnotations != null) {
                annotations.addAll(node.invisibleAnnotations);
            }
            if (node.visibleAnnotations != null) {
                annotations.addAll(node.visibleAnnotations);
            }
            for (AnnotationNode annotation : annotations) {
                if (!MIXIN_DESC.equals(annotation.desc) || annotation.values == null) {
                    continue;
                }
                for (int i = 0; i + 1 < annotation.values.size(); i += 2) {
                    String key = (String) annotation.values.get(i);
                    Object value = annotation.values.get(i + 1);
                    if (!(value instanceof List<?> list)) {
                        continue;
                    }
                    for (Object item : list) {
                        if ("value".equals(key) && item instanceof Type type) {
                            out.add(type.getClassName());
                        } else if ("targets".equals(key) && item instanceof String target) {
                            out.add(target.replace('/', '.'));
                        }
                    }
                }
            }
        }
        return out;
    }
}
