package com.coolfreeze23.vbparity.devcheck;

import java.lang.reflect.*;
import java.util.*;
import java.io.*;

public class DevLayerDump {
    static PrintWriter out;
    static Object get(Object o, String... names) throws Exception {
        for (String n : names) {
            Class<?> c = o.getClass();
            while (c != null) {
                try { Field f = c.getDeclaredField(n); f.setAccessible(true); return f.get(o); } catch (NoSuchFieldException e) { c = c.getSuperclass(); }
            }
        }
        throw new NoSuchFieldException(String.join("/", names) + " in " + o.getClass());
    }
    static String f(float v) { return String.format(Locale.ROOT, "%.4f", v + 0.0f); }
    static float fl(Object o, String n) throws Exception { return ((Number) get(o, n)).floatValue(); }
    static void walk(String path, Object part) throws Exception {
        StringBuilder sb = new StringBuilder();
        sb.append(path).append(" pose ");
        for (String n : new String[]{"x","y","z","xRot","yRot","zRot"}) sb.append(f(fl(part, n))).append(' ');
        try { for (String n : new String[]{"xScale","yScale","zScale"}) sb.append(f(fl(part, n))).append(' '); } catch (NoSuchFieldException e) { sb.append("1.0000 1.0000 1.0000 "); }
        out.println(sb);
        List<?> cubes = (List<?>) get(part, "cubes");
        int i = 0;
        for (Object cube : cubes) {
            StringBuilder cs = new StringBuilder(path + " cube" + (i++) + " ");
            for (String n : new String[]{"minX","minY","minZ","maxX","maxY","maxZ"}) cs.append(f(fl(cube, n))).append(' ');
            Object polys = get(cube, "polygons");
            List<String> ps = new ArrayList<>();
            for (int p = 0; p < Array.getLength(polys); p++) {
                Object poly = Array.get(polys, p);
                Object verts = get(poly, "vertices");
                StringBuilder vs = new StringBuilder("[");
                for (int v = 0; v < Array.getLength(verts); v++) {
                    Object vert = Array.get(verts, v);
                    float u, vv; float px, py, pz;
                    try { u = fl(vert, "u"); vv = fl(vert, "v"); } catch (NoSuchFieldException e) { u = fl(vert, "u"); vv = fl(vert,"v"); }
                    Object pos;
                    try { pos = get(vert, "pos"); px = fl(pos, "x"); py = fl(pos, "y"); pz = fl(pos, "z"); }
                    catch (NoSuchFieldException e) { px = fl(vert, "x"); py = fl(vert, "y"); pz = fl(vert, "z"); }
                    vs.append(f(px)).append(',').append(f(py)).append(',').append(f(pz)).append('/').append(f(u)).append(',').append(f(vv)).append(' ');
                }
                ps.add(vs.append(']').toString());
            }
            Collections.sort(ps);
            cs.append(String.join(" ", ps));
            out.println(cs);
        }
        Map<?, ?> children = (Map<?, ?>) get(part, "children");
        List<String> keys = new ArrayList<>();
        for (Object k : children.keySet()) keys.add((String) k);
        Collections.sort(keys);
        for (String k : keys) walk(path + "/" + k, children.get(k));
    }
    /** Dumps every baked model layer of the running client (vanilla, VB and the add-on) in LayerDump's format. */
    public static void dumpClient(File file) throws Exception {
        Object set = net.minecraft.client.Minecraft.getInstance().getEntityModels();
        Map<?, ?> roots = (Map<?, ?>) get(set, "roots");
        out = new PrintWriter(new FileWriter(file));
        List<String> names = new ArrayList<>();
        Map<String, Object> byName = new HashMap<>();
        for (Map.Entry<?, ?> e : roots.entrySet()) { String n = e.getKey().toString(); names.add(n); byName.put(n, e.getValue()); }
        Collections.sort(names);
        for (String n : names) {
            Object def = byName.get(n);
            Object tex = get(def, "material");
            out.println("LAYER " + n + " tex " + get(tex, "xTexSize") + "x" + get(tex, "yTexSize"));
            walk("", def.getClass().getMethod("bakeRoot").invoke(def));
        }
        out.close();
    }
}
