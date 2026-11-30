package com.coolfreeze23.vbparity.devcheck;

import java.lang.reflect.*;
import java.util.*;
import java.io.*;
import org.joml.*;

/** World-space quad dump of a posed model (shared by the 1.21.1 devcheck client and the 26.2 offline tool). */
public class DevPoseWalk {
    static Field field(Class<?> c, String n) {
        while (c != null) {
            try { Field f = c.getDeclaredField(n); f.setAccessible(true); return f; } catch (NoSuchFieldException e) { c = c.getSuperclass(); }
        }
        return null;
    }
    static Object get(Object o, String n) {
        try { Field f = field(o.getClass(), n); return f == null ? null : f.get(o); } catch (IllegalAccessException e) { throw new RuntimeException(e); }
    }
    static float fl(Object o, String n, float def) { Object v = get(o, n); return v == null ? def : ((Number) v).floatValue(); }
    static String f(float v) { return String.format(Locale.ROOT, "%.3f", v + 0.0f); }

    public static void walk(Object part, Matrix4f parent, String path, List<String> out) {
        Object vis = get(part, "visible");
        if (vis != null && !(Boolean) vis) return;
        Matrix4f m = new Matrix4f(parent);
        m.translate(fl(part, "x", 0) / 16f, fl(part, "y", 0) / 16f, fl(part, "z", 0) / 16f);
        float xr = fl(part, "xRot", 0), yr = fl(part, "yRot", 0), zr = fl(part, "zRot", 0);
        if (xr != 0 || yr != 0 || zr != 0) m.rotate(new Quaternionf().rotationZYX(zr, yr, xr));
        float xs = fl(part, "xScale", 1), ys = fl(part, "yScale", 1), zs = fl(part, "zScale", 1);
        if (xs != 1 || ys != 1 || zs != 1) m.scale(xs, ys, zs);
        Object skip = get(part, "skipDraw");
        if (skip == null || !(Boolean) skip) {
            for (Object cube : (List<?>) get(part, "cubes")) {
                Object polys = get(cube, "polygons");
                for (int p = 0; p < Array.getLength(polys); p++) {
                    Object verts = get(Array.get(polys, p), "vertices");
                    List<String> vs = new ArrayList<>();
                    for (int v = 0; v < Array.getLength(verts); v++) {
                        Object vert = Array.get(verts, v);
                        float px, py, pz;
                        Object pos = get(vert, "pos");
                        if (pos != null) { px = fl(pos, "x", 0); py = fl(pos, "y", 0); pz = fl(pos, "z", 0); }
                        else { px = fl(vert, "x", 0); py = fl(vert, "y", 0); pz = fl(vert, "z", 0); }
                        Vector3f w = m.transformPosition(new Vector3f(px / 16f, py / 16f, pz / 16f));
                        vs.add(f(w.x * 16) + "," + f(w.y * 16) + "," + f(w.z * 16) + "/" + f(fl(vert, "u", 0)) + "," + f(fl(vert, "v", 0)));
                    }
                    Collections.sort(vs);
                    out.add(String.join(" ", vs) + " @" + path);
                }
            }
        }
        Map<?, ?> children = (Map<?, ?>) get(part, "children");
        for (Map.Entry<?, ?> e : children.entrySet()) walk(e.getValue(), m, path + "/" + e.getKey(), out);
    }
}
