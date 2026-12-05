package dev.scrollsmp.fx.shattering;

import dev.scrollsmp.fx.render.FxDraw;
import dev.scrollsmp.fx.render.FxStyle;
import dev.scrollsmp.fx.render.FxTex;
import java.util.Random;

final class ClimaxPart {
    static final int JADE = 0x3DFFA8, PALE = 0xCFFFEA, WHITE = 0xF4FFFA;
    static final FxTex SHARDS = FxTex.of("show/shards");
    static final FxTex FLARE = FxTex.of("show/flare");
    static final FxTex RING = FxTex.of("show/ring");
    static final int[] STROKES = {0, 26, 48, 66, 80, 92, 102};
    static final int ALL_AT = 112;
    private static final double[] FROM_AZ = {-36, 50, -68, 22, 76, -52, 40}, FROM_EL = {47, 38, 30, 60, 27, 52, 33};

    private final double[] pts = new double[260 * 3];
    private final float[] widths = new float[260];
    private final int[] colors = new int[260];
    private final double[] a = new double[3], b = new double[3], c = new double[3];
    final double[][] cometAt = new double[3][3];
    final double[] cometLevel = new double[3];
    private final Crystals crystals = new Crystals();

    double strike(Stage s, GiantPart giant) {
        Phases p = s.p;
        double level = 0;
        if (s.t >= p.chargeFrom && s.t < p.freeze) {
            double charge = Stage.clamp01((s.t - p.chargeFrom) / (p.strike - p.chargeFrom));
            int arcs = 1 + (int) (charge * 3);
            long slot = (long) Math.floor(s.at / 2.0);
            for (int i = 0; i < arcs; i++) {
                Random r = new Random(slot * 977 + i * 31);
                if (r.nextDouble() > 0.35 + 0.6 * charge) {
                    continue;
                }
                double u0 = 0.2 + 0.7 * r.nextDouble(), u1 = Math.min(1.05, u0 + 0.08 + 0.2 * r.nextDouble());
                giant.blade(s, giant.pose, u0, 1, a);
                giant.blade(s, giant.pose, u1, 1, b);
                int n = bolt(r, a, b, 12, 0.35, 0);
                ribbon(s, n, s.scale * 0.35, WHITE, 0.9 * (0.5 + 0.5 * charge), FxTex.STREAK, 1.3f, -55);
                ribbon(s, n, s.scale * 2.2, JADE, 0.35 * (0.5 + 0.5 * charge), FxTex.STREAK_SOFT, 1f, -55);
            }
        }
        if (s.t < p.strike || s.t >= p.shatter) {
            return 0;
        }
        boolean frozen = s.t >= p.freeze;
        double age = (frozen ? p.freeze - 0.01 : s.t) - p.strike;
        level = strokeLight(age);
        if (frozen) {
            level = 0.55 * (1 - Stage.smooth((s.t - p.freeze) / Math.max(1.0, (p.shatter - p.freeze) * 0.7)));
        }
        int stroke = 0;
        for (int i = 0; i < STROKES.length; i++) {
            if (age >= STROKES[i]) {
                stroke = i;
            }
        }
        boolean all = age >= ALL_AT;
        double since = all ? age - ALL_AT : age - STROKES[stroke];
        int strike = frozen ? 9 : all ? (int) (since / 1.5) : since < 3 ? 0 : since < 6 ? 1 : 2;
        double grow = giant.grow();
        double dTip = s.fromCam(giant.tip[0], giant.tip[1], giant.tip[2]);
        double width = dTip * 0.019;
        for (int k = all ? 0 : stroke; k <= stroke; k++) {
            s.sky(FROM_AZ[k], FROM_EL[k], s.far * 0.8, a);
            giant.blade(s, giant.pose, all && k % 2 == 1 ? 0.55 + 0.06 * k : 1.0, grow, b);
            double own = all ? level * (0.75 + 0.25 * Math.abs(Math.sin(since * 2.1 + k * 1.3))) : level;
            bolts.bolt(s, 9001L + k * 7919L + strike * 104729L, a, b, width * (all ? 0.85 : 1), own, all ? 5 : 8, s.rx, s.rz, -55);
            s.d.beam(FxTex.HAZE, a[0], a[1], a[2], b[0], b[1], b[2], (float) (dTip * 0.05),
                    Stage.argb(JADE, 0.13 * own), Stage.argb(JADE, 0.1 * own), 8, 0f, 0, FxStyle.GLOW.layer(-57).bloom(false));
            double de = s.fromCam(a[0], a[1], a[2]);
            s.d.billboard(FxTex.GLOW_SOFT, a[0], a[1], a[2], (float) (de * 0.15), (float) (de * 0.15), 0,
                    Stage.argb(JADE, 0.6 * own), FxStyle.GLOW.layer(-54));
            s.d.billboard(FxTex.GLOW_CORE, a[0], a[1], a[2], (float) (de * 0.04), (float) (de * 0.04), 0,
                    Stage.argb(WHITE, Math.min(1, own * 1.1)), FxStyle.GLOW.layer(-54).intensity(1.8f));
            s.d.glowPoint(a[0], a[1], a[2], 5f, Stage.argb(PALE, own));
        }
        for (int side = -1; side <= 1 && !frozen; side += 2) {
            if (!all && (stroke % 2 == 0) != (side < 0)) {
                continue;
            }
            giant.blade(s, giant.pose, 0.0, grow, b);
            s.figure(-side * (20 + 5 * Stage.hash(stroke * 13 + 5)), s.levelPx - 1.5, 2, grow, c);
            bolts.bolt(s, 4242L + stroke * 31L + side + strike * 977L, b, c, width * 0.7, level * 0.85, 3, s.rx, s.rz, -86);
            double d = s.fromCam(c[0], c[1], c[2]);
            s.d.billboard(FxTex.GLOW_SOFT, c[0], c[1], c[2], (float) (d * 0.12), (float) (d * 0.04), 0,
                    Stage.argb(PALE, 0.7 * level), FxStyle.GLOW.layer(-38));
        }
        double tipSize = s.scale * (frozen ? 3.5 : 3 + 4 * level);
        s.d.billboard(FxTex.GLOW_SOFT, giant.tip[0], giant.tip[1], giant.tip[2], (float) tipSize * 2.5f, (float) tipSize * 2.5f, 0,
                Stage.argb(JADE, 0.5 * level), FxStyle.GLOW.layer(-54));
        s.d.billboard(FxTex.GLOW_CORE, giant.tip[0], giant.tip[1], giant.tip[2], (float) tipSize, (float) tipSize, 0,
                Stage.argb(WHITE, Math.min(1, level * 1.2)), FxStyle.GLOW.layer(-54).intensity(1.6f));
        s.d.billboard(FLARE, giant.tip[0], giant.tip[1], giant.tip[2], (float) tipSize * 6f, (float) tipSize * 0.3f, 0,
                Stage.argb(PALE, 0.55 * level), FxStyle.GLOW.layer(-54));
        s.d.glowPoint(giant.tip[0], giant.tip[1], giant.tip[2], 4f, Stage.argb(PALE, level));
        return frozen ? 0 : level;
    }

    private final Bolts bolts = new Bolts();

    static double strokeLight(double age) {
        if (age < 0) {
            return 0;
        }
        if (age >= ALL_AT) {
            return 0.82 + 0.18 * Math.abs(Math.sin((age - ALL_AT) * 2.6));
        }
        int stroke = 0;
        for (int i = 0; i < STROKES.length; i++) {
            if (age >= STROKES[i]) {
                stroke = i;
            }
        }
        double since = age - STROKES[stroke];
        if (since < 2) {
            return 1;
        }
        if (since < 3) {
            return 0.3;
        }
        if (since < 5) {
            return 0.95;
        }
        if (since < 6) {
            return 0.4;
        }
        if (since < 7.5) {
            return 0.8;
        }
        return 0.7 * Math.exp(-(since - 7.5) / 5.0);
    }

    static double struck(double age) {
        int n = 0;
        for (int stroke : STROKES) {
            if (age >= stroke) {
                n++;
            }
        }
        return n / (double) STROKES.length;
    }

    private int bolt(Random r, double[] from, double[] to, int segments, double roughness, int offset) {
        int n = segments + 1;
        double len = Math.sqrt(Stage.sq(to[0] - from[0]) + Stage.sq(to[1] - from[1]) + Stage.sq(to[2] - from[2]));
        for (int i = 0; i <= segments; i++) {
            double k = (double) i / segments;
            for (int j = 0; j < 3; j++) {
                pts[(offset + i) * 3 + j] = from[j] + (to[j] - from[j]) * k;
            }
        }
        for (int step = Integer.highestOneBit(segments); step > 1; step /= 2) {
            for (int i = 0; i + step <= segments; i += step) {
                int mid = i + step / 2;
                double amp = len * roughness * step / segments;
                for (int j = 0; j < 3; j++) {
                    pts[(offset + mid) * 3 + j] = (pts[(offset + i) * 3 + j] + pts[(offset + i + step) * 3 + j]) * 0.5
                            + (r.nextDouble() - 0.5) * 2 * amp;
                }
            }
        }
        return n;
    }

    private void ribbon(Stage s, int n, double width, int rgb, double alpha, FxTex tex, float hot, int layer) {
        for (int i = 0; i < n; i++) {
            double edge = Math.min(1.0, Math.min(i, n - 1 - i) / 4.0);
            widths[i] = (float) (width * (0.45 + 0.55 * edge));
            colors[i] = Stage.argb(rgb, alpha * (0.35 + 0.65 * edge));
        }
        s.d.ribbon(tex, pts, n, widths, colors, (float) (1 / Math.max(1, width * 8)), 0, FxStyle.GLOW.layer(layer).intensity(hot));
    }

    static final FxTex STAR = FxTex.of("pack/starburst");
    static final FxTex SHOCK = FxTex.of("pack/shock_band");
    static final double WAVE_REACH = 1.15;

    static double waveShare(double ageSeconds) {
        return ageSeconds <= 0 ? 0 : Math.pow(ageSeconds / WAVE_REACH, 0.8);
    }

    private final double[] core = new double[3], from = new double[3];

    double shatter(Stage s, GiantPart giant) {
        Phases p = s.p;
        double age = (s.t - p.shatter) / 20.0;
        if (age < 0 || age > 7 || !giant.hasBreak) {
            return 0;
        }
        double grow = giant.grow();
        s.figure(0, 24, 0, grow, core);
        double[] at = core;
        double far = s.fromCam(at[0], at[1], at[2]);
        double burst = Math.exp(-age * 2.0);
        double snap = Math.exp(-age * 4.5);
        FxStyle st = FxStyle.GLOW.layer(-52);
        if (age < 3) {
            double size = far * (0.14 + 0.36 * Stage.smooth(age / 0.12));
            s.d.billboard(FxTex.GLOW_CORE, at[0], at[1], at[2], (float) size, (float) size, 0,
                    Stage.argb(0xFFF6DC, snap), st.intensity(2.6f));
            s.d.billboard(FxTex.GLOW_SOFT, at[0], at[1], at[2], (float) size * 2.6f, (float) size * 2.6f, 0,
                    Stage.argb(JADE, 0.7 * Math.exp(-age * 3.0)), st);
            s.d.billboard(FLARE, at[0], at[1], at[2], (float) (far * 3.4), (float) (far * 0.05), 0,
                    Stage.argb(PALE, 0.8 * snap), st.intensity(1.6f));
            s.d.glowPoint(at[0], at[1], at[2], 14f, Stage.argb(WHITE, burst));
        }
        ring(s, at, far, age);
        flames(s, grow, age, far);
        shards(s, giant, age);
        return burst;
    }

    private final double[] ringPts = new double[65 * 3];
    private final float[] ringW = new float[65];
    private final int[] ringC = new int[65];

    private void ring(Stage s, double[] at, double far, double age) {
        double life = 2.4;
        if (age <= 0 || age >= life) {
            return;
        }
        double vx = at[0] - s.camX, vy = at[1] - s.camY, vz = at[2] - s.camZ;
        double vl = Math.sqrt(vx * vx + vy * vy + vz * vz) + 1e-9;
        vx /= vl;
        vy /= vl;
        vz /= vl;
        double ux = -vz, uz = vx, ul = Math.hypot(ux, uz) + 1e-9;
        ux /= ul;
        uz /= ul;
        double wx = vy * uz, wy = vz * ux - vx * uz, wz = -vy * ux;
        double grow = 1 - Math.pow(1 - age / life, 2.6);
        double radius = far * (0.08 + 1.9 * grow);
        double level = Stage.smooth(age / 0.06) * Math.pow(1 - age / life, 1.3) * s.master;
        int rgb = Stage.mix(WHITE, PALE, Stage.clamp01(age / 0.5));
        for (int pass = 0; pass < 2; pass++) {
            double thick = radius * (pass == 0 ? 0.035 : 0.2) * (1 - 0.4 * grow);
            for (int j = 0; j <= 64; j++) {
                double th = Math.PI * 2 * j / 64;
                double c = Math.cos(th), sn = Math.sin(th);
                double wob = 1 + 0.025 * Math.sin(th * 5 + age * 3);
                ringPts[j * 3] = at[0] + (ux * c + wx * sn) * radius * wob;
                ringPts[j * 3 + 1] = at[1] + wy * sn * radius * wob;
                ringPts[j * 3 + 2] = at[2] + (uz * c + wz * sn) * radius * wob;
                ringW[j] = (float) thick;
                ringC[j] = pass == 0 ? Stage.argb(rgb, 0.85 * level) : Stage.argb(JADE, 0.45 * level);
            }
            s.d.ribbon(FxTex.STREAK_SOFT, ringPts, 65, ringW, ringC, (float) (1 / (radius * 0.6)), 0,
                    pass == 0 ? FxStyle.GLOW.layer(-52).intensity(1.6f) : FxStyle.GLOW.layer(-53).bloom(false));
        }
    }

    private void flames(Stage s, double grow, double age, double far) {
        int n = s.count(70);
        FxStyle st = FxStyle.GLOW.layer(-51);
        for (int i = 0; i < n; i++) {
            double h1 = Stage.hash(i * 17 + 3), h2 = Stage.hash(i * 17 + 4), h3 = Stage.hash(i * 17 + 5), h4 = Stage.hash(i * 17 + 6);
            double life = 1.8 + 1.6 * h4;
            if (age > life) {
                continue;
            }
            double ox = (h1 - 0.5) * 30, oy = 4 + 44 * h2, oz = (h3 - 0.5) * 10;
            s.figure(ox, oy, oz, grow, from);
            double dx = from[0] - core[0], dy = from[1] - core[1] + s.scale * 4, dz = from[2] - core[2];
            double dl = Math.sqrt(dx * dx + dy * dy + dz * dz) + 1e-9;
            double travel = s.scale * (14 + 30 * h4) * (1 - Math.exp(-age * 2.0));
            double x = from[0] + dx / dl * travel, y = from[1] + dy / dl * travel + s.scale * 6 * age, z = from[2] + dz / dl * travel;
            double size = s.scale * (7 + 7 * h1) * (1 + 0.9 * age);
            double alpha = Stage.smooth(age / 0.06) * Math.pow(1 - age / life, 1.4) * s.master;
            int rgb = age < 0.3 ? Stage.mix(WHITE, PALE, age / 0.3)
                    : Stage.mix(Stage.mix(PALE, JADE, Stage.clamp01((age - 0.3) / 0.8)), 0x1C8A58, Stage.clamp01((age - 1.1) / 1.6));
            s.d.billboard(FxTex.SMOKE, x, y, z, (float) size, (float) size, (float) (h2 * 6 + age * (h3 - 0.5) * 2),
                    Stage.argb(rgb, 0.7 * alpha), st.intensity(1.4f));
            double hot = Math.exp(-age * 1.6);
            if (hot > 0.04) {
                s.d.billboard(FxTex.GLOW_SOFT, x, y, z, (float) (size * 0.6), (float) (size * 0.6), 0,
                        Stage.argb(PALE, 0.5 * alpha * hot), st);
            }
        }
    }

    private final double[] sp = new double[3], sp2 = new double[3];

    private void shards(Stage s, GiantPart giant, double age) {
        int far = s.count(56), mid = s.count(30), near = s.count(12);
        int count = far + mid + near;
        FxStyle glint = FxStyle.GLOW.layer(-49);
        crystals.lx = s.fx * -0.4;
        crystals.ly = 0.8;
        crystals.lz = s.fz * -0.4;
        crystals.key = 0.8;
        crystals.flash = 0.6 * Math.exp(-age * 2.5);
        for (int i = 0; i < count; i++) {
            int layer = i < far ? 0 : i < far + mid ? 1 : 2;
            double h1 = Stage.hash(i * 11 + 1), h2 = Stage.hash(i * 11 + 2), h3 = Stage.hash(i * 11 + 3), h4 = Stage.hash(i * 11 + 4);
            double delay = layer == 2 ? 0.25 + 0.5 * h4 : 0;
            double a = age - delay;
            double life = layer == 0 ? 2.6 + 2.2 * h4 : layer == 1 ? 2.4 + 1.2 * h4 : 1.5 + 0.5 * h3;
            if (a < 0 || a > life) {
                continue;
            }
            double fade = Math.min(1, (life - a) / 0.7) * s.master;
            shardAt(s, giant, layer, h1, h2, h3, h4, a, sp);
            double size = layer == 0 ? s.scale * (i % 6 == 0 ? 1.6 + 1.2 * h4 : 0.4 + 0.8 * h4)
                    : layer == 1 ? 1.4 + 2.6 * h2 : 0.5 + 0.9 * h2;
            double x = sp[0], y = sp[1], z = sp[2];
            double ang = a * (2 + 6 * h3) + h1 * 6;
            double ax = Math.cos(h2 * 9), ay = Math.sin(h3 * 7), az = Math.sin(h1 * 5);
            double al = Math.sqrt(ax * ax + ay * ay + az * az);
            double[][] basis = basis(ax / al, ay / al, az / al, ang);
            double hl = size * 1.6, hw = size * 0.32, hd = size * 0.16;
            crystals.add(s, x, y, z, basis[1][0], basis[1][1], basis[1][2], hl * 2.4, hw * 1.25, ang * 0.3 + h4 * 6, h1 + i,
                    layer == 2 ? 0.9 : 0.65, fade);
            double vx = s.camX - x, vy = s.camY - y, vz = s.camZ - z;
            double vl = Math.sqrt(vx * vx + vy * vy + vz * vz);
            double face = Math.abs((basis[2][0] * vx + basis[2][1] * vy + basis[2][2] * vz) / vl);
            double g = Math.pow(face, 24) * fade;
            if (g > 0.02) {
                s.d.billboard(FxTex.GLOW_CORE, x, y, z, (float) (hl * 1.5), (float) (hl * 1.5), 0,
                        Stage.argb(WHITE, g), glint.intensity(1.6f));
            }
            if (layer > 0 && a > 0.05) {
                shardAt(s, giant, layer, h1, h2, h3, h4, Math.max(0, a - (layer == 2 ? 0.07 : 0.16)), sp2);
                double[] line = {sp2[0], sp2[1], sp2[2], x, y, z};
                float[] w = {(float) (hw * 0.6), (float) (hw * (layer == 2 ? 2.2 : 3.0))};
                int[] c = {Stage.argb(JADE, 0), Stage.argb(PALE, 0.55 * fade)};
                s.d.ribbon(FxTex.STREAK_SOFT, line, 2, w, c, 0.01f, 0, glint);
            }
        }
        crystals.flush(s, -50);
    }

    private void shardAt(Stage s, GiantPart giant, int layer, double h1, double h2, double h3, double h4, double a, double[] out) {
        double[] at = giant.breakAt;
        if (layer == 0) {
            double th = h1 * Math.PI * 2, el = (h2 - 0.4) * Math.PI;
            double reach = s.dist * (0.15 + 0.55 * h3) * (1 - Math.exp(-a * 2.2));
            out[0] = at[0] + Math.cos(th) * Math.cos(el) * reach;
            out[1] = at[1] + Math.sin(el) * reach - 0.02 * s.dist * a * a;
            out[2] = at[2] + Math.sin(th) * Math.cos(el) * reach;
            return;
        }
        double tx, ty, tz;
        if (layer == 1) {
            double side = (h1 - 0.5) * 2, up = 0.05 + 0.55 * h2, dist = 30 + 80 * h3;
            tx = s.camX + s.rx * side * dist * 0.9 + s.fx * dist * 0.35;
            ty = s.camY + up * dist;
            tz = s.camZ + s.rz * side * dist * 0.9 + s.fz * dist * 0.35;
        } else {
            double side = (h1 > 0.5 ? 1 : -1) * (3 + 5 * h2);
            tx = s.camX + s.rx * side;
            ty = s.camY + 1 + 4 * h3;
            tz = s.camZ + s.rz * side;
        }
        double travel = layer == 1 ? 1.3 + 0.8 * h4 : 0.9 + 0.3 * h4;
        double k = a / travel;
        double e = k < 1 ? 1 - Math.pow(1 - k, 1.6) : 1 + (k - 1) * 1.6 / 1.0;
        out[0] = at[0] + (tx - at[0]) * e;
        out[1] = at[1] + (ty - at[1]) * e - (layer == 1 ? 4 * a * a : 0);
        out[2] = at[2] + (tz - at[2]) * e;
    }

    private static double[][] basis(double ax, double ay, double az, double ang) {
        double[][] out = new double[3][3];
        double[][] unit = {{1, 0, 0}, {0, 1, 0}, {0, 0, 1}};
        double c = Math.cos(ang), s = Math.sin(ang);
        for (int i = 0; i < 3; i++) {
            double[] v = unit[i];
            double dot = ax * v[0] + ay * v[1] + az * v[2];
            double cx = ay * v[2] - az * v[1], cy = az * v[0] - ax * v[2], cz = ax * v[1] - ay * v[0];
            out[i][0] = v[0] * c + cx * s + ax * dot * (1 - c);
            out[i][1] = v[1] * c + cy * s + ay * dot * (1 - c);
            out[i][2] = v[2] * c + cz * s + az * dot * (1 - c);
        }
        return out;
    }

    void landing(Stage s, float bearing, double[] out) {
        double dist = Math.min(s.far * 0.66, 720);
        Stage.compass(bearing, -0.6, out);
        out[0] = s.ax + out[0] * dist;
        out[1] = s.ay + out[1] * dist;
        out[2] = s.az + out[2] * dist;
    }

    private void cometPath(Stage s, GiantPart giant, int k, float bearing, double u, double[] out) {
        landing(s, bearing, c);
        double[] st = giant.breakAt;
        double ox = s.camX + s.rx * (k - 1) * 34, oy = s.camY + 30 + 9 * Math.abs(k - 1) + (k == 2 ? 6 : 0),
                oz = s.camZ + s.rz * (k - 1) * 34;
        double lx = c[0] - s.camX, lz = c[2] - s.camZ, ll = Math.hypot(lx, lz) + 1e-9;
        double behind = Stage.smooth(0.5 - 0.5 * (lx * s.fx + lz * s.fz) / ll);
        double mx = (st[0] + c[0]) / 2, mz = (st[2] + c[2]) / 2;
        double my = Math.max(st[1], c[1]) + 0.25 * Math.hypot(st[0] - c[0], st[2] - c[2]);
        ox = mx + (ox - mx) * behind;
        oy = my + (oy - my) * behind;
        oz = mz + (oz - mz) * behind;
        double cx = 2 * ox - (st[0] + c[0]) / 2, cy = 2 * oy - (st[1] + c[1]) / 2, cz = 2 * oz - (st[2] + c[2]) / 2;
        double a0 = (1 - u) * (1 - u), b0 = 2 * u * (1 - u), c0 = u * u;
        double wob = Math.sin(u * Math.PI) * (6 + 3 * k);
        double side = Math.sin(u * Math.PI * 2.0 + k * 1.7) * wob;
        out[0] = st[0] * a0 + cx * b0 + c[0] * c0 + s.rx * side;
        out[1] = st[1] * a0 + cy * b0 + c[1] * c0 + Math.sin(u * Math.PI * 3.0 + k) * wob * 0.35;
        out[2] = st[2] * a0 + cz * b0 + c[2] * c0 + s.rz * side;
    }

    private static double ease(double u) {
        return u < 0.5 ? 0.5 * (1 - Math.pow(1 - 2 * u, 1.6)) : 0.5 + 0.5 * Math.pow(2 * u - 1, 1.25);
    }

    private static final int TRAIL = 48;
    private final double[] tp = new double[TRAIL * 3], side = new double[TRAIL * 3], arc = new double[TRAIL];
    private final double[] profW = new double[TRAIL], profA = new double[TRAIL];
    private final double[] lp = new double[3], t0 = new double[3];
    private final double[] qXyz = new double[TRAIL * 12];
    private final float[] qUv = new float[TRAIL * 8];
    private final int[] qCol = new int[TRAIL * 4];

    void comets(Stage s, GiantPart giant, float[] bearings) {
        Phases p = s.p;
        for (int k = 0; k < 3; k++) {
            cometLevel[k] = 0;
        }
        if (bearings.length == 0 || !giant.hasBreak) {
            return;
        }
        if (s.t > p.giantGone + 150) {
            s.d.flow(s.camX, s.camY, s.camZ, 0.25, s.at / 20.0);
        }
        FxStyle st = FxStyle.GLOW.layer(10);
        double sec = s.at / 20.0;
        for (int k = 0; k < Math.min(3, bearings.length); k++) {
            double launch = p.launch(k);
            double u = (s.t - launch) / p.comet;
            if (u < 0 || u > 1.25) {
                continue;
            }
            double live = Math.min(1, u);
            double e = ease(live);
            cometPath(s, giant, k, bearings[k], e, a);
            double level = u > 1.02 ? 0 : Math.min(1, (1.02 - u) / 0.06) * Math.min(1, u / 0.015 + 0.3);
            double after = Math.max(0, u - 1) * p.comet / 20.0;
            double hold = p.impactDelay / 20.0;
            double trailLevel = Math.min(1, u / 0.015 + 0.3) * (1 - Stage.smooth((after - hold) / 0.8)) * s.master;
            cometLevel[k] = level;
            System.arraycopy(a, 0, cometAt[k], 0, 3);
            double dist = s.fromCam(a[0], a[1], a[2]);
            double head = Math.max(5.0, dist * 0.07);
            double flick = 0.82 + 0.1 * Math.sin(sec * 37 + k) + 0.08 * Math.sin(sec * 23.7 + 2 * k);
            trail(s, giant, k, bearings[k], e, u, sec, trailLevel);
            if (level <= 0.002) {
                continue;
            }
            crystals.lx = s.fx * -0.5;
            crystals.ly = 0.7;
            crystals.lz = s.fz * -0.5;
            crystals.key = 0.9;
            crystals.flash = 0;
            double spin = sec * (3.1 + 0.7 * k);
            for (int piece = 0; piece < 4; piece++) {
                double h1 = Stage.hash(k * 40 + piece), h2 = Stage.hash(k * 40 + piece + 9);
                double ax = Math.sin(spin * (0.6 + 0.3 * piece) + h1 * 6), ay = Math.cos(spin * (0.8 + 0.2 * piece) + h2 * 6),
                        az = Math.sin(spin * 0.5 + piece);
                double off = piece == 0 ? 0 : head * 0.35;
                double ox = Math.cos(h1 * 6.3 + spin * 0.4) * off, oy = Math.sin(h2 * 6.3 + spin * 0.3) * off,
                        oz = Math.sin(h1 * 4.1 + spin * 0.5) * off;
                double size = head * (piece == 0 ? 1.0 : 0.45 + 0.2 * h2);
                crystals.add(s, a[0] + ox, a[1] + oy, a[2] + oz, ax, ay, az, size * 1.4, size * 0.5, spin + piece,
                        0.3 + k * 0.17 + piece * 0.11, 0.55, level);
            }
            crystals.flush(s, 9);
            s.d.billboard(FxTex.GLOW_SOFT, a[0], a[1], a[2], (float) head * 5.5f, (float) head * 5.5f, 0,
                    Stage.argb(JADE, 0.42 * level * flick), st.bloom(false));
            s.d.billboard(FxTex.GLOW_SOFT, a[0], a[1], a[2], (float) head * 2.4f, (float) head * 2.4f, 0,
                    Stage.argb(PALE, 0.7 * level * flick), st);
            s.d.billboard(FxTex.GLOW_CORE, a[0], a[1], a[2], (float) head * 0.9f, (float) head * 0.9f, (float) (sec * 2),
                    Stage.argb(0xFFF8E0, 0.85 * level * flick), st.intensity(2.2f));
            s.d.billboard(FLARE, a[0], a[1], a[2], (float) head * 8, (float) head * 0.45f, 0,
                    Stage.argb(PALE, 0.5 * level * flick), st);
            s.d.glowPoint(a[0], a[1], a[2], 6f, Stage.argb(JADE, level));
        }
    }

    private void trail(Stage s, GiantPart giant, int k, float bearing, double e, double u, double sec, double level) {
        if (level <= 0.002) {
            return;
        }
        landing(s, bearing, lp);
        double dist = s.fromCam(a[0], a[1], a[2]);
        double straight = Stage.smooth((u - 0.86) / 0.14);
        double flying = Math.max(40, dist * 0.9);
        double pillar = s.fromCam(lp[0], lp[1], lp[2]) * 1.5;
        double len = flying + (pillar - flying) * straight * straight;
        cometPath(s, giant, k, bearing, Math.max(0, e - 0.002), t0);
        double step = Math.sqrt(Stage.sq(a[0] - t0[0]) + Stage.sq(a[1] - t0[1]) + Stage.sq(a[2] - t0[2])) / 0.002 + 1e-6;
        double reach = Math.min(1, e * step / flying);
        for (int i = 0; i < TRAIL; i++) {
            double x = i / (TRAIL - 1.0);
            double back = len * x;
            double ei = Math.max(0, e - flying * reach * x / step);
            cometPath(s, giant, k, bearing, ei, t0);
            double pull = straight * Stage.smooth(Math.min(1, x / 0.15 + straight));
            tp[i * 3] = t0[0] + (a[0] - t0[0]) * pull;
            tp[i * 3 + 1] = t0[1] + (a[1] + back - t0[1]) * pull;
            tp[i * 3 + 2] = t0[2] + (a[2] - t0[2]) * pull;
            double taper = Math.pow(1 - x, 0.7);
            profW[i] = taper + (1 - taper) * straight;
            double fall = Math.pow(1 - x, 1.6);
            profA[i] = (fall + ((1 - x) - fall) * straight) * Math.min(1, x * 40 + 0.4);
        }
        sides(s);
        double w = dist * (0.05 + 0.03 * (1 - straight)) * (0.86 + 0.1 * Math.sin(sec * 3.1 + k) + 0.16 * (ImpactPart.jitter(s.at, k + 5, 1) - 0.5));
        double flicker = 0.68 + 0.32 * ImpactPart.jitter(s.at, k + 5, 0);
        double jit2 = ImpactPart.jitter(s.at, k + 5, 1);
        double pulse = ImpactPart.pulse(sec, k + 5) * flicker;
        FxStyle st = FxStyle.GLOW.layer(8);
        strip(s, FxTex.HAZE, w * 5.0, JADE, JADE, 0.42 * level * (0.75 + 0.25 * pulse), 1 / (dist * 0.4), -sec * 0.05, st.bloom(false));
        strip(s, FxTex.HAZE, w * 2.3, JADE, JADE, 0.9 * level * pulse, 1 / (dist * 0.5), 0, st.intensity(1.4f));
        for (int c = 0; c < ImpactPart.CORE.length; c++) {
            double weight = ImpactPart.look(s.at, k + 5, c);
            if (weight <= 0.01) {
                continue;
            }
            strip(s, ImpactPart.CORE[c], w * ImpactPart.CORE_W[c] * (0.9 + 0.2 * jit2), PALE, JADE,
                    ImpactPart.CORE_A[c] * weight * level * pulse, 1 / (dist * ImpactPart.CORE_REP[c]),
                    -sec * ImpactPart.CORE_SPEED[c] * 3 + k + c, st.intensity(1.3f));
        }
        strip(s, FxTex.HAZE, w * (0.9 + 0.35 * ImpactPart.jitter(s.at, k + 5, 0)), WHITE, PALE, 0.95 * level * flicker,
                1 / (dist * 0.25), 0, st.intensity(2.0f));
        FxStyle sp = FxStyle.GLOW.layer(9);
        int sparks = s.count(36);
        for (int i = 0; i < sparks; i++) {
            double h1 = Stage.hash(k * 4100 + i), h2 = Stage.hash(k * 4100 + i + 500), h3 = Stage.hash(k * 4100 + i + 900);
            double ph = (sec * (0.7 + 0.9 * h1) + h2) % 1.0;
            int at = (int) Math.min(TRAIL - 1, (h3 * 0.7 + 0.3 * ph) * (TRAIL - 1));
            double ang = h1 * Math.PI * 2 + sec * (1.5 + h2) + ph * 4;
            double rad = w * (0.8 + 2.2 * ph) * (0.6 + 0.8 * h2);
            double ox = Math.cos(ang) * rad, oz = Math.sin(ang) * rad, oy = Math.sin(ang * 1.3 + h3 * 5) * rad * 0.6;
            double size = dist * (0.0035 + 0.004 * h3) * (0.7 + 0.5 * Math.sin(s.at * 1.3 + i));
            double f = level * profA[at] * Math.sin(ph * Math.PI) * (0.55 + 0.4 * Math.sin(s.at * 0.9 + i * 1.7));
            s.d.billboard(FxTex.GLOW_CORE, tp[at * 3] + ox, tp[at * 3 + 1] + oy, tp[at * 3 + 2] + oz, (float) size, (float) size, 0,
                    Stage.argb(h1 > 0.7 ? WHITE : PALE, f), sp);
        }
    }

    private void sides(Stage s) {
        arc[0] = 0;
        for (int i = 0; i < TRAIL; i++) {
            int lo = Math.max(0, i - 1), hi = Math.min(TRAIL - 1, i + 1);
            double tx = tp[hi * 3] - tp[lo * 3], ty = tp[hi * 3 + 1] - tp[lo * 3 + 1], tz = tp[hi * 3 + 2] - tp[lo * 3 + 2];
            double px = tp[i * 3] - s.camX, py = tp[i * 3 + 1] - s.camY, pz = tp[i * 3 + 2] - s.camZ;
            double sx = ty * pz - tz * py, sy = tz * px - tx * pz, sz = tx * py - ty * px;
            double l = Math.sqrt(sx * sx + sy * sy + sz * sz);
            if (l < 1e-9) {
                if (i > 0) {
                    sx = side[(i - 1) * 3];
                    sy = side[(i - 1) * 3 + 1];
                    sz = side[(i - 1) * 3 + 2];
                } else {
                    sx = s.rx;
                    sy = 0;
                    sz = s.rz;
                }
                l = Math.sqrt(sx * sx + sy * sy + sz * sz) + 1e-9;
            }
            sx /= l;
            sy /= l;
            sz /= l;
            if (i > 0 && sx * side[(i - 1) * 3] + sy * side[(i - 1) * 3 + 1] + sz * side[(i - 1) * 3 + 2] < 0) {
                sx = -sx;
                sy = -sy;
                sz = -sz;
            }
            side[i * 3] = sx;
            side[i * 3 + 1] = sy;
            side[i * 3 + 2] = sz;
            if (i > 0) {
                arc[i] = arc[i - 1] + Math.sqrt(Stage.sq(tp[i * 3] - tp[(i - 1) * 3]) + Stage.sq(tp[i * 3 + 1] - tp[(i - 1) * 3 + 1])
                        + Stage.sq(tp[i * 3 + 2] - tp[(i - 1) * 3 + 2]));
            }
        }
    }

    private void strip(Stage s, FxTex tex, double width, int rgb, int tailRgb, double alpha, double vPerBlock, double vOffset, FxStyle style) {
        if (alpha <= 0.003) {
            return;
        }
        int q = 0;
        for (int i = 0; i < TRAIL - 1; i++) {
            if (profA[i] <= 0.002 && profA[i + 1] <= 0.002) {
                continue;
            }
            for (int c = 0; c < 4; c++) {
                int j = i + (c == 1 || c == 2 ? 1 : 0);
                double sgn = c == 2 || c == 3 ? 1 : -1;
                double half = width * 0.5 * profW[j] * sgn;
                int idx = q * 4 + c;
                qXyz[idx * 3] = tp[j * 3] + side[j * 3] * half;
                qXyz[idx * 3 + 1] = tp[j * 3 + 1] + side[j * 3 + 1] * half;
                qXyz[idx * 3 + 2] = tp[j * 3 + 2] + side[j * 3 + 2] * half;
                qUv[idx * 2] = sgn > 0 ? 1f : 0f;
                qUv[idx * 2 + 1] = (float) (vOffset + arc[j] * vPerBlock);
                double x = j / (TRAIL - 1.0);
                qCol[idx] = Stage.argb(Stage.mix(rgb, tailRgb, x), Math.min(1, alpha * profA[j]));
            }
            q++;
        }
        if (q > 0) {
            s.d.quads(tex, qXyz, qUv, qCol, q, style);
        }
    }
}
