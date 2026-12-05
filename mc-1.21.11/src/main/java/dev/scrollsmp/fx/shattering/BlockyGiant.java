package dev.scrollsmp.fx.shattering;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.scrollsmp.fx.FxCore;
import dev.scrollsmp.fx.render.FxTex;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

final class BlockyGiant {
    static final String[] PARTS = {"hip", "chest", "head", "right_arm", "right_fore", "left_arm", "left_fore",
            "right_leg", "right_shin", "left_leg", "left_shin", "saya", "katana"};
    static final int HIP = 0, CHEST = 1, HEAD = 2, R_ARM = 3, R_FORE = 4, L_ARM = 5, L_FORE = 6, SAYA = 11, KATANA = 12;
    private static final String[] MODELS = {"hip", "chest", "head", "right_arm", "right_fore", "left_arm", "left_fore",
            null, null, null, null, "saya", "katana"};
    private static final String BASE = "/assets/scrollsfx/blocky/";

    static final class Face {
        final double[] v = new double[12];
        final float[] uv = new float[8];
        FxTex tex;
    }

    static final class Elem {
        final int part;
        final List<Face> faces = new ArrayList<>();
        double cx, cy, cz;
        boolean eye;
        double seed;

        Elem(int part) {
            this.part = part;
        }
    }

    final List<List<Elem>> models = new ArrayList<>();
    List<Elem> broken = List.of();
    List<Elem> headDark, headRoar;
    float[][] stand;
    float[][][] draw;
    float[][][] raise;
    float[][][] lookDown, roar, recoil, slump;
    final Map<String, Map<String, double[]>> points = new HashMap<>();
    double guardY = 1.44, tipY = 19.22, tipZ = 3.29, stubY = 7.49, stubZ = 0.31;
    double swordX = 0.818, swordY = 0.839, swordZ = 0.776;

    private BlockyGiant() {
    }

    static BlockyGiant load() {
        try {
            BlockyGiant g = new BlockyGiant();
            for (int i = 0; i < PARTS.length; i++) {
                g.models.add(MODELS[i] == null ? List.of() : g.model(MODELS[i], i));
            }
            g.broken = g.model("katana_broken", KATANA);
            g.headDark = g.optional("head_dark", HEAD);
            g.headRoar = g.optional("head_roar", HEAD);
            JsonObject anim = json("anim.json");
            g.stand = frame(anim.getAsJsonObject("stand"));
            g.draw = frames(anim.getAsJsonObject("moves").getAsJsonArray("draw"));
            if (anim.has("marks") && anim.getAsJsonObject("marks").has("draw_free") && g.draw.length > 1) {
                g.drawFree = anim.getAsJsonObject("marks").get("draw_free").getAsDouble() / (g.draw.length - 1);
            }
            JsonObject moves = json("giant.json");
            if (moves.has("stand")) {
                g.stand = frames(moves.getAsJsonArray("stand"))[0];
            }
            if (moves.has("draw")) {
                g.draw = frames(moves.getAsJsonArray("draw"));
                g.drawFree = 0.62;
            }
            g.raise = frames(moves.getAsJsonArray("raise"));
            g.lookDown = frames(moves.getAsJsonArray("look_down"));
            g.roar = frames(moves.getAsJsonArray("roar"));
            g.recoil = frames(moves.getAsJsonArray("recoil"));
            g.slump = frames(moves.getAsJsonArray("slump"));
            JsonObject rig = json("rig.json");
            if (rig.has("sword") && rig.has("scale")) {
                JsonArray s = rig.getAsJsonObject("sword").getAsJsonArray("scale");
                double part = rig.get("scale").getAsDouble();
                g.swordX = s.get(0).getAsDouble() / part;
                g.swordY = s.get(1).getAsDouble() / part;
                g.swordZ = s.get(2).getAsDouble() / part;
            }
            JsonObject all = json("giant_points.json");
            g.bladePoints(all);
            JsonObject pts = all.getAsJsonObject("parts");
            for (Map.Entry<String, JsonElement> part : pts.entrySet()) {
                Map<String, double[]> named = new HashMap<>();
                for (Map.Entry<String, JsonElement> p : part.getValue().getAsJsonObject().entrySet()) {
                    JsonArray a = p.getValue().getAsJsonArray();
                    named.put(p.getKey(), new double[]{a.get(0).getAsDouble(), a.get(1).getAsDouble(), a.get(2).getAsDouble()});
                }
                g.points.put(part.getKey(), named);
            }
            g.markEyes();
            return g;
        } catch (Exception broken) {
            FxCore.LOG.warn("Scrolls SMP FX: the giant's model could not be read ({}); the show runs without it",
                    broken.toString());
            return null;
        }
    }

    private void bladePoints(JsonObject all) {
        try {
            if (all.has("katana")) {
                JsonObject k = all.getAsJsonObject("katana");
                if (k.has("tip")) {
                    JsonArray tip = k.getAsJsonArray("tip");
                    tipY = tip.get(1).getAsDouble();
                    tipZ = tip.get(2).getAsDouble();
                }
                if (k.has("guard")) {
                    guardY = k.getAsJsonArray("guard").get(1).getAsDouble();
                }
            }
            if (all.has("katana_broken") && all.getAsJsonObject("katana_broken").has("stub_tip")) {
                JsonArray stub = all.getAsJsonObject("katana_broken").getAsJsonArray("stub_tip");
                stubY = stub.get(1).getAsDouble();
                stubZ = Math.max(0.31, stub.get(2).getAsDouble());
            }
        } catch (RuntimeException unexpected) {
        }
    }

    private List<Elem> optional(String name, int part) {
        try {
            return model(name, part);
        } catch (Exception missing) {
            return null;
        }
    }

    List<Elem> head(Phases p, double t) {
        if (t < p.eyes - 8 && headDark != null) {
            return headDark;
        }
        if (t >= p.strike && t < p.shatter && headRoar != null) {
            return headRoar;
        }
        return models.get(HEAD);
    }

    private void markEyes() {
        Map<String, double[]> head = points.getOrDefault("head", Map.of());
        for (String name : new String[]{"eye_right", "eye_left"}) {
            double[] p = head.get(name);
            if (p == null) {
                continue;
            }
            for (List<Elem> variant : java.util.Arrays.asList(models.get(HEAD), headDark, headRoar)) {
                if (variant == null) {
                    continue;
                }
                for (Elem e : variant) {
                    if (Math.abs(e.cx - p[0]) < 1.2 && Math.abs(e.cy - p[1]) < 1.2 && Math.abs(e.cz - p[2]) < 1.5) {
                        e.eye = true;
                    }
                }
            }
        }
    }

    float[][] pose(Phases p, double t) {
        if (t >= p.dissolve) {
            return play(slump, t - p.dissolve, 120);
        }
        if (t >= p.shatter) {
            float[][] back = play(recoil, t - p.shatter, 26);
            double k = (t - p.shatter) / 3.0;
            float[][] held = between(upright(raise[raise.length - 1]), play(roar, p.freeze - p.strike, 36), 0.35);
            return k < 1 ? between(held, back, Stage.smooth(k)) : back;
        }
        double at = Math.min(t, p.freeze);
        if (at >= p.strike) {
            float[][] roared = play(roar, at - p.strike, 36);
            return between(upright(raise[raise.length - 1]), roared, 0.35 * Stage.smooth((at - p.strike) / 5.0));
        }
        if (at < p.drawFrom) {
            if (at < p.eyes - 20) {
                return stand;
            }
            float[][] down = play(lookDown, at - (p.eyes - 20), 50);
            double back = Stage.smooth((at - (p.drawFrom - 24)) / 24.0);
            return back > 0 ? between(down, stand, back) : down;
        }
        if (at < p.drawFrom + p.draw) {
            return play(draw, at - p.drawFrom, p.draw);
        }
        if (at < p.raiseFrom) {
            return upright(raise[0]);
        }
        double share = Math.min(1.0, (at - p.raiseFrom) / p.raise);
        return upright(along(raise, Stage.easeInOut(share)));
    }

    double drawFree = 14.0 / 18.0;

    private float[][] play(float[][][] frames, double age, double ticks) {
        return upright(along(frames, Stage.easeInOut(Math.max(0, Math.min(1, age / ticks)))));
    }

    float[][] upright(float[][] pose) {
        if (pose[HIP] == null || stand[HIP] == null) {
            return pose;
        }
        float lift = stand[HIP][1] - pose[HIP][1];
        if (lift <= 0f) {
            return pose;
        }
        float[][] out = new float[pose.length][];
        for (int i = 0; i < pose.length; i++) {
            if (pose[i] != null) {
                out[i] = pose[i].clone();
                out[i][1] += lift;
            }
        }
        return out;
    }

    private static float[][] along(float[][][] frames, double share) {
        double f = Math.max(0, Math.min(1, share)) * (frames.length - 1);
        int low = (int) Math.floor(f);
        int high = Math.min(frames.length - 1, low + 1);
        return between(frames[low], frames[high], f - low);
    }

    static float[][] between(float[][] a, float[][] b, double u) {
        float[][] out = new float[a.length][];
        for (int i = 0; i < a.length; i++) {
            if (a[i] == null || b[i] == null) {
                out[i] = u < 0.5 ? a[i] : b[i];
                continue;
            }
            float[] q = slerp(a[i], b[i], u);
            out[i] = new float[]{(float) (a[i][0] + (b[i][0] - a[i][0]) * u), (float) (a[i][1] + (b[i][1] - a[i][1]) * u),
                    (float) (a[i][2] + (b[i][2] - a[i][2]) * u), q[0], q[1], q[2], q[3]};
        }
        return out;
    }

    private static float[] slerp(float[] a, float[] b, double u) {
        double ax = a[3], ay = a[4], az = a[5], aw = a[6];
        double bx = b[3], by = b[4], bz = b[5], bw = b[6];
        double dot = ax * bx + ay * by + az * bz + aw * bw;
        if (dot < 0) {
            dot = -dot;
            bx = -bx;
            by = -by;
            bz = -bz;
            bw = -bw;
        }
        double k0, k1;
        if (dot > 0.9995) {
            k0 = 1 - u;
            k1 = u;
        } else {
            double th = Math.acos(dot), sin = Math.sin(th);
            k0 = Math.sin((1 - u) * th) / sin;
            k1 = Math.sin(u * th) / sin;
        }
        double x = ax * k0 + bx * k1, y = ay * k0 + by * k1, z = az * k0 + bz * k1, w = aw * k0 + bw * k1;
        double n = Math.sqrt(x * x + y * y + z * z + w * w);
        return new float[]{(float) (x / n), (float) (y / n), (float) (z / n), (float) (w / n)};
    }

    static void rotate(double qx, double qy, double qz, double qw, double vx, double vy, double vz, double[] out) {
        double tx = 2 * (qy * vz - qz * vy), ty = 2 * (qz * vx - qx * vz), tz = 2 * (qx * vy - qy * vx);
        out[0] = vx + qw * tx + (qy * tz - qz * ty);
        out[1] = vy + qw * ty + (qz * tx - qx * tz);
        out[2] = vz + qw * tz + (qx * ty - qy * tx);
    }

    private List<Elem> model(String name, int part) throws Exception {
        JsonObject m = json("models/" + name + ".json");
        Map<String, FxTex> textures = new HashMap<>();
        for (Map.Entry<String, JsonElement> t : m.getAsJsonObject("textures").entrySet()) {
            String id = t.getValue().getAsString();
            textures.put(t.getKey(), FxTex.pixel("blocky/" + id.substring(id.lastIndexOf('/') + 1)));
        }
        List<Elem> out = new ArrayList<>();
        int n = 0;
        for (JsonElement el : m.getAsJsonArray("elements")) {
            JsonObject o = el.getAsJsonObject();
            double[] f = vec(o.getAsJsonArray("from")), t = vec(o.getAsJsonArray("to"));
            Elem e = new Elem(part);
            e.seed = Stage.hash(part * 1000L + n++);
            String[] axes = {"y"};
            double[] angles = {0};
            double[] origin = {8, 8, 8};
            if (o.has("rotation")) {
                JsonObject r = o.getAsJsonObject("rotation");
                if (r.has("origin")) {
                    origin = vec(r.getAsJsonArray("origin"));
                }
                if (r.has("angle") && r.has("axis")) {
                    axes = new String[]{r.get("axis").getAsString()};
                    angles = new double[]{Math.toRadians(r.get("angle").getAsDouble())};
                } else {
                    axes = new String[]{"x", "y", "z"};
                    angles = new double[]{Math.toRadians(r.has("x") ? r.get("x").getAsDouble() : 0),
                            Math.toRadians(r.has("y") ? r.get("y").getAsDouble() : 0),
                            Math.toRadians(r.has("z") ? r.get("z").getAsDouble() : 0)};
                }
            }
            double[] c = {(f[0] + t[0]) / 2, (f[1] + t[1]) / 2, (f[2] + t[2]) / 2};
            turnAll(c, axes, angles, origin);
            e.cx = c[0] - 8;
            e.cy = c[1] - 8;
            e.cz = c[2] - 8;
            for (Map.Entry<String, JsonElement> fe : o.getAsJsonObject("faces").entrySet()) {
                JsonObject fo = fe.getValue().getAsJsonObject();
                Face face = new Face();
                String ref = fo.has("texture") ? fo.get("texture").getAsString() : "#t";
                face.tex = textures.getOrDefault(ref.startsWith("#") ? ref.substring(1) : ref,
                        textures.values().iterator().next());
                double[][] corners = corners(fe.getKey(), f, t);
                double[] uv = fo.has("uv") ? vec(fo.getAsJsonArray("uv")) : new double[]{0, 0, 16, 16};
                float u0 = (float) (uv[0] / 16), v0 = (float) (uv[1] / 16), u1 = (float) (uv[2] / 16), v1 = (float) (uv[3] / 16);
                float[] fuv = {u0, v0, u1, v0, u1, v1, u0, v1};
                if (fo.has("rotation")) {
                    int steps = (fo.get("rotation").getAsInt() / 90) & 3;
                    for (int s = 0; s < steps; s++) {
                        float tu = fuv[6], tv = fuv[7];
                        System.arraycopy(fuv, 0, fuv, 2, 6);
                        fuv[0] = tu;
                        fuv[1] = tv;
                    }
                }
                for (int k = 0; k < 4; k++) {
                    turnAll(corners[k], axes, angles, origin);
                    face.v[k * 3] = corners[k][0] - 8;
                    face.v[k * 3 + 1] = corners[k][1] - 8;
                    face.v[k * 3 + 2] = corners[k][2] - 8;
                }
                System.arraycopy(fuv, 0, face.uv, 0, 8);
                e.faces.add(face);
            }
            out.add(e);
        }
        return out;
    }

    private static double[][] corners(String dir, double[] f, double[] t) {
        return switch (dir) {
            case "north" -> new double[][]{{t[0], t[1], f[2]}, {f[0], t[1], f[2]}, {f[0], f[1], f[2]}, {t[0], f[1], f[2]}};
            case "south" -> new double[][]{{f[0], t[1], t[2]}, {t[0], t[1], t[2]}, {t[0], f[1], t[2]}, {f[0], f[1], t[2]}};
            case "east" -> new double[][]{{t[0], t[1], t[2]}, {t[0], t[1], f[2]}, {t[0], f[1], f[2]}, {t[0], f[1], t[2]}};
            case "west" -> new double[][]{{f[0], t[1], f[2]}, {f[0], t[1], t[2]}, {f[0], f[1], t[2]}, {f[0], f[1], f[2]}};
            case "up" -> new double[][]{{f[0], t[1], f[2]}, {t[0], t[1], f[2]}, {t[0], t[1], t[2]}, {f[0], t[1], t[2]}};
            default -> new double[][]{{f[0], f[1], t[2]}, {t[0], f[1], t[2]}, {t[0], f[1], f[2]}, {f[0], f[1], f[2]}};
        };
    }

    private static void turnAll(double[] p, String[] axes, double[] angles, double[] o) {
        for (int i = 0; i < axes.length; i++) {
            turn(p, axes[i], angles[i], o);
        }
    }

    private static void turn(double[] p, String axis, double angle, double[] o) {
        if (angle == 0) {
            return;
        }
        double c = Math.cos(angle), s = Math.sin(angle);
        double x = p[0] - o[0], y = p[1] - o[1], z = p[2] - o[2];
        switch (axis) {
            case "x" -> {
                double ny = y * c - z * s, nz = y * s + z * c;
                y = ny;
                z = nz;
            }
            case "y" -> {
                double nx = x * c + z * s, nz = -x * s + z * c;
                x = nx;
                z = nz;
            }
            default -> {
                double nx = x * c - y * s, ny = x * s + y * c;
                x = nx;
                y = ny;
            }
        }
        p[0] = x + o[0];
        p[1] = y + o[1];
        p[2] = z + o[2];
    }

    private static JsonObject json(String file) throws Exception {
        try (InputStream in = BlockyGiant.class.getResourceAsStream(BASE + file)) {
            if (in == null) {
                throw new IllegalStateException(BASE + file + " missing");
            }
            return JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
        }
    }

    private static float[][][] frames(JsonArray ticks) {
        float[][][] out = new float[ticks.size()][][];
        for (int i = 0; i < out.length; i++) {
            out[i] = frame(ticks.get(i).getAsJsonObject());
        }
        return out;
    }

    private static float[][] frame(JsonObject parts) {
        float[][] frame = new float[PARTS.length][];
        for (int i = 0; i < PARTS.length; i++) {
            if (!parts.has(PARTS[i])) {
                continue;
            }
            JsonArray v = parts.getAsJsonArray(PARTS[i]);
            frame[i] = new float[7];
            for (int j = 0; j < 7; j++) {
                frame[i][j] = v.get(j).getAsFloat();
            }
        }
        return frame;
    }

    private static double[] vec(JsonArray a) {
        double[] v = new double[a.size()];
        for (int i = 0; i < v.length; i++) {
            v[i] = a.get(i).getAsDouble();
        }
        return v;
    }
}
