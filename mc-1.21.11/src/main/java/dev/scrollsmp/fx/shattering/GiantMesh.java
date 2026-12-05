package dev.scrollsmp.fx.shattering;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.scrollsmp.fx.FxCore;
import dev.scrollsmp.fx.render.FxTex;
import java.io.BufferedReader;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

final class GiantMesh {
    private static final String BASE = "/assets/scrollsfx/models/giant/";

    static final class Part {
        float[] pos, nrm, uv;
        int[] tri;
        boolean[] emissive, eye;
        float[] centre, seed;
        FxTex base, glow;
        int vertices, triangles;
        boolean closed;
    }

    final Part[] parts = new Part[BlockyGiant.PARTS.length];
    Part mask, maskRoar;
    Part katanaGhost;
    int totalTriangles;

    private GiantMesh() {
    }

    static boolean present() {
        return GiantMesh.class.getResource(BASE + "hip.obj") != null || GiantMesh.class.getResource(BASE + "giant.json") != null
                || GiantMesh.class.getResource(BASE + "head.obj") != null;
    }

    static GiantMesh load(BlockyGiant blocky) {
        if (!present()) {
            return null;
        }
        try {
            JsonObject manifest = new JsonObject();
            try (InputStream in = GiantMesh.class.getResourceAsStream(BASE + "giant.json")) {
                if (in != null) {
                    manifest = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
                }
            }
            Options o = new Options(manifest);
            GiantMesh m = new GiantMesh();
            for (int i = 0; i < BlockyGiant.PARTS.length; i++) {
                String part = BlockyGiant.PARTS[i];
                String file = o.file(part);
                if (GiantMesh.class.getResource(BASE + file) == null) {
                    continue;
                }
                m.parts[i] = read(file, o);
            }
            if (m.parts[BlockyGiant.HEAD] == null || m.parts[BlockyGiant.CHEST] == null) {
                throw new IllegalStateException("head or chest mesh missing");
            }
            m.mask = optional(o.file("mask"), o);
            m.maskRoar = optional(o.file("mask_roar"), o);
            m.katanaGhost = optional(o.file("katana_ghost"), o);
            if (m.mask != null && m.maskRoar != null && m.mask.vertices != m.maskRoar.vertices) {
                m.maskRoar = null;
            }
            if (blocky != null) {
                m.markEyes(blocky);
            }
            for (Part p : m.parts) {
                m.totalTriangles += p == null ? 0 : p.triangles;
            }
            FxCore.LOG.info("Scrolls SMP FX: the giant's mesh is loaded ({} triangles)", m.totalTriangles);
            return m;
        } catch (Exception broken) {
            FxCore.LOG.warn("Scrolls SMP FX: the giant's mesh could not be read ({}); the show runs without him",
                    broken.toString());
            return null;
        }
    }

    private void markEyes(BlockyGiant blocky) {
        Map<String, double[]> head = blocky.points.getOrDefault("head", Map.of());
        for (Part p : new Part[]{parts[BlockyGiant.HEAD]}) {
            if (p == null) {
                continue;
            }
            for (String name : new String[]{"eye_right", "eye_left"}) {
                double[] e = head.get(name);
                if (e == null) {
                    continue;
                }
                for (int t = 0; t < p.triangles; t++) {
                    double dx = p.centre[t * 3] - e[0], dy = p.centre[t * 3 + 1] - e[1], dz = p.centre[t * 3 + 2] - e[2];
                    if (Math.abs(dx) < 1.6 && Math.abs(dy) < 1.0 && Math.abs(dz) < 1.6 && p.emissive[t]) {
                        p.eye[t] = true;
                    }
                }
            }
        }
    }

    private static Part optional(String file, Options o) {
        if (GiantMesh.class.getResource(BASE + file) == null) {
            return null;
        }
        try {
            return read(file, o);
        } catch (Exception e) {
            return null;
        }
    }

    private static final class Options {
        final double ox, oy, oz, scale;
        final boolean flipV;
        final String base, emissive;
        final Map<String, String> files = new HashMap<>();

        Options(JsonObject m) {
            double[] off = {-8, -8, -8};
            if (m.has("offset")) {
                JsonArray a = m.getAsJsonArray("offset");
                for (int i = 0; i < 3; i++) {
                    off[i] = a.get(i).getAsDouble();
                }
            }
            ox = off[0];
            oy = off[1];
            oz = off[2];
            scale = m.has("scale") ? m.get("scale").getAsDouble() : 1.0;
            flipV = !m.has("flip_v") || m.get("flip_v").getAsBoolean();
            base = m.has("base") ? strip(m.get("base").getAsString()) : null;
            emissive = m.has("emissive") ? strip(m.get("emissive").getAsString()) : null;
            if (m.has("parts")) {
                for (Map.Entry<String, JsonElement> e : m.getAsJsonObject("parts").entrySet()) {
                    files.put(e.getKey(), e.getValue().getAsString());
                }
            }
        }

        String file(String part) {
            return files.getOrDefault(part, part + ".obj");
        }

        static String strip(String name) {
            String n = name.substring(name.lastIndexOf('/') + 1);
            return n.endsWith(".png") ? n.substring(0, n.length() - 4) : n;
        }
    }

    private static Part read(String file, Options o) throws Exception {
        List<float[]> v = new ArrayList<>(), vt = new ArrayList<>(), vn = new ArrayList<>();
        List<int[]> corners = new ArrayList<>();
        String mtl = null;
        try (InputStream in = GiantMesh.class.getResourceAsStream(BASE + file)) {
            if (in == null) {
                throw new IllegalStateException(file + " missing");
            }
            BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8), 1 << 16);
            String line;
            while ((line = r.readLine()) != null) {
                if (line.isEmpty() || line.charAt(0) == '#') {
                    continue;
                }
                String[] t = line.trim().split("\\s+");
                switch (t[0]) {
                    case "v" -> v.add(new float[]{(float) ((Float.parseFloat(t[1]) * o.scale) + o.ox),
                            (float) ((Float.parseFloat(t[2]) * o.scale) + o.oy), (float) ((Float.parseFloat(t[3]) * o.scale) + o.oz)});
                    case "vt" -> vt.add(new float[]{Float.parseFloat(t[1]),
                            o.flipV ? 1f - Float.parseFloat(t[2]) : Float.parseFloat(t[2])});
                    case "vn" -> vn.add(new float[]{Float.parseFloat(t[1]), Float.parseFloat(t[2]), Float.parseFloat(t[3])});
                    case "f" -> {
                        int[][] poly = new int[t.length - 1][];
                        for (int i = 1; i < t.length; i++) {
                            String[] idx = t[i].split("/");
                            int pi = index(idx[0], v.size());
                            int ti = idx.length > 1 && !idx[1].isEmpty() ? index(idx[1], vt.size()) : -1;
                            int ni = idx.length > 2 && !idx[2].isEmpty() ? index(idx[2], vn.size()) : -1;
                            poly[i - 1] = new int[]{pi, ti, ni};
                        }
                        for (int i = 1; i + 1 < poly.length; i++) {
                            corners.add(poly[0]);
                            corners.add(poly[i]);
                            corners.add(poly[i + 1]);
                        }
                    }
                    case "mtllib" -> mtl = t.length > 1 ? line.trim().substring(7).trim() : null;
                    default -> {
                    }
                }
            }
        }
        Map<Long, Integer> unique = new HashMap<>();
        List<int[]> verts = new ArrayList<>();
        int[] tri = new int[corners.size()];
        for (int i = 0; i < corners.size(); i++) {
            int[] c = corners.get(i);
            long key = ((long) c[0] << 42) ^ ((long) (c[1] + 1) << 21) ^ (c[2] + 1);
            Integer at = unique.get(key);
            if (at == null) {
                at = verts.size();
                unique.put(key, at);
                verts.add(c);
            }
            tri[i] = at;
        }
        Part p = new Part();
        p.vertices = verts.size();
        p.triangles = tri.length / 3;
        p.tri = tri;
        p.pos = new float[p.vertices * 3];
        p.nrm = new float[p.vertices * 3];
        p.uv = new float[p.vertices * 2];
        boolean normals = true;
        for (int i = 0; i < p.vertices; i++) {
            int[] c = verts.get(i);
            float[] pv = v.get(c[0]);
            System.arraycopy(pv, 0, p.pos, i * 3, 3);
            if (c[1] >= 0) {
                System.arraycopy(vt.get(c[1]), 0, p.uv, i * 2, 2);
            }
            if (c[2] >= 0) {
                System.arraycopy(vn.get(c[2]), 0, p.nrm, i * 3, 3);
            } else {
                normals = false;
            }
        }
        double volume = 0;
        for (int t = 0; t < p.triangles; t++) {
            int a = tri[t * 3] * 3, b = tri[t * 3 + 1] * 3, c = tri[t * 3 + 2] * 3;
            float[] q = p.pos;
            volume += q[a] * (q[b + 1] * q[c + 2] - q[b + 2] * q[c + 1]) - q[a + 1] * (q[b] * q[c + 2] - q[b + 2] * q[c])
                    + q[a + 2] * (q[b] * q[c + 1] - q[b + 1] * q[c]);
        }
        if (volume < 0) {
            for (int t = 0; t < p.triangles; t++) {
                int keep = tri[t * 3 + 1];
                tri[t * 3 + 1] = tri[t * 3 + 2];
                tri[t * 3 + 2] = keep;
            }
        }
        if (!normals) {
            smoothNormals(p);
        }
        p.closed = closed(p);
        p.centre = new float[p.triangles * 3];
        p.seed = new float[p.triangles];
        p.eye = new boolean[p.triangles];
        for (int t = 0; t < p.triangles; t++) {
            for (int k = 0; k < 3; k++) {
                p.centre[t * 3 + k] = (p.pos[tri[t * 3] * 3 + k] + p.pos[tri[t * 3 + 1] * 3 + k] + p.pos[tri[t * 3 + 2] * 3 + k]) / 3f;
            }
            p.seed[t] = (float) Stage.hash(file.hashCode() * 7919L + t);
        }
        String[] tex = textures(mtl, o, file.endsWith(".obj") ? file.substring(0, file.length() - 4) : file);
        p.base = new FxTex("giant/" + tex[0], false);
        p.glow = new FxTex("giant/" + tex[1], false);
        p.emissive = emissiveTriangles(p, tex[1]);
        return p;
    }

    private static boolean closed(Part p) {
        Map<Long, Integer> edges = new HashMap<>();
        long[] place = new long[p.vertices];
        Map<Long, Integer> ids = new HashMap<>();
        for (int i = 0; i < p.vertices; i++) {
            long key = ((long) Float.floatToIntBits(p.pos[i * 3]) * 31 + Float.floatToIntBits(p.pos[i * 3 + 1])) * 31
                    + Float.floatToIntBits(p.pos[i * 3 + 2]);
            Integer id = ids.get(key);
            if (id == null) {
                id = ids.size();
                ids.put(key, id);
            }
            place[i] = id;
        }
        for (int t = 0; t < p.triangles; t++) {
            for (int k = 0; k < 3; k++) {
                long a = place[p.tri[t * 3 + k]], b = place[p.tri[t * 3 + (k + 1) % 3]];
                long e = Math.min(a, b) << 32 | Math.max(a, b);
                edges.merge(e, 1, Integer::sum);
            }
        }
        int open = 0;
        for (int count : edges.values()) {
            if (count == 1) {
                open++;
            }
        }
        return edges.isEmpty() || open <= edges.size() * 0.06;
    }

    private static int index(String s, int size) {
        int i = Integer.parseInt(s);
        return i < 0 ? size + i : i - 1;
    }

    private static void smoothNormals(Part p) {
        Map<Long, double[]> byPlace = new HashMap<>();
        long[] place = new long[p.vertices];
        for (int i = 0; i < p.vertices; i++) {
            place[i] = ((long) Float.floatToIntBits(p.pos[i * 3]) * 31 + Float.floatToIntBits(p.pos[i * 3 + 1])) * 31
                    + Float.floatToIntBits(p.pos[i * 3 + 2]);
            byPlace.computeIfAbsent(place[i], k -> new double[3]);
        }
        for (int t = 0; t < p.triangles; t++) {
            int a = p.tri[t * 3], b = p.tri[t * 3 + 1], c = p.tri[t * 3 + 2];
            double e1x = p.pos[b * 3] - p.pos[a * 3], e1y = p.pos[b * 3 + 1] - p.pos[a * 3 + 1], e1z = p.pos[b * 3 + 2] - p.pos[a * 3 + 2];
            double e2x = p.pos[c * 3] - p.pos[a * 3], e2y = p.pos[c * 3 + 1] - p.pos[a * 3 + 1], e2z = p.pos[c * 3 + 2] - p.pos[a * 3 + 2];
            double nx = e1y * e2z - e1z * e2y, ny = e1z * e2x - e1x * e2z, nz = e1x * e2y - e1y * e2x;
            for (int k : new int[]{a, b, c}) {
                double[] n = byPlace.get(place[k]);
                n[0] += nx;
                n[1] += ny;
                n[2] += nz;
            }
        }
        for (int i = 0; i < p.vertices; i++) {
            double[] n = byPlace.get(place[i]);
            double l = Math.sqrt(n[0] * n[0] + n[1] * n[1] + n[2] * n[2]) + 1e-12;
            p.nrm[i * 3] = (float) (n[0] / l);
            p.nrm[i * 3 + 1] = (float) (n[1] / l);
            p.nrm[i * 3 + 2] = (float) (n[2] / l);
        }
    }

    private static String[] textures(String mtl, Options o, String stem) {
        String base = o.base, glow = o.emissive;
        if ((base == null || glow == null) && mtl != null) {
            try (InputStream in = GiantMesh.class.getResourceAsStream(BASE + mtl)) {
                if (in != null) {
                    BufferedReader r = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8));
                    String line;
                    while ((line = r.readLine()) != null) {
                        String l = line.trim();
                        if (base == null && l.startsWith("map_Kd ")) {
                            base = Options.strip(l.substring(7).trim());
                        } else if (glow == null && (l.startsWith("map_Ke ") || l.startsWith("map_emissive "))) {
                            glow = Options.strip(l.substring(l.indexOf(' ') + 1).trim());
                        }
                    }
                }
            } catch (Exception ignored) {
            }
        }
        String tex = "/assets/scrollsfx/textures/giant/";
        if (base == null) {
            base = GiantMesh.class.getResource(tex + stem + ".png") != null ? stem : "base";
        }
        if (glow == null) {
            glow = GiantMesh.class.getResource(tex + stem + "_emissive.png") != null ? stem + "_emissive" : "emissive";
        }
        return new String[]{base, glow};
    }

    private static boolean[] emissiveTriangles(Part p, String name) {
        boolean[] out = new boolean[p.triangles];
        Png img = null;
        try (InputStream in = GiantMesh.class.getResourceAsStream("/assets/scrollsfx/textures/giant/" + name + ".png")) {
            if (in != null) {
                img = Png.read(in);
            }
        } catch (Exception unreadable) {
            img = null;
        }
        if (img == null) {
            java.util.Arrays.fill(out, true);
            return out;
        }
        int w = img.width, h = img.height;
        double[][] bary = {{1, 0, 0}, {0, 1, 0}, {0, 0, 1}, {1 / 3.0, 1 / 3.0, 1 / 3.0}, {0.6, 0.2, 0.2}, {0.2, 0.6, 0.2},
                {0.2, 0.2, 0.6}, {0.5, 0.5, 0}, {0, 0.5, 0.5}, {0.5, 0, 0.5}};
        for (int t = 0; t < p.triangles; t++) {
            int a = p.tri[t * 3], b = p.tri[t * 3 + 1], c = p.tri[t * 3 + 2];
            for (double[] k : bary) {
                double u = p.uv[a * 2] * k[0] + p.uv[b * 2] * k[1] + p.uv[c * 2] * k[2];
                double v = p.uv[a * 2 + 1] * k[0] + p.uv[b * 2 + 1] * k[1] + p.uv[c * 2 + 1] * k[2];
                int x = (int) Math.floor(((u % 1) + 1) % 1 * w), y = (int) Math.floor(((v % 1) + 1) % 1 * h);
                int argb = img.argb[Math.min(h - 1, y) * w + Math.min(w - 1, x)];
                int alpha = argb >>> 24, m = Math.max((argb >> 16) & 0xFF, Math.max((argb >> 8) & 0xFF, argb & 0xFF));
                if (alpha > 8 && m > 20) {
                    out[t] = true;
                    break;
                }
            }
        }
        return out;
    }
}
