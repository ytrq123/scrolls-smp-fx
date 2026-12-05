package dev.scrollsmp.fx.shattering;

import dev.scrollsmp.fx.render.FxBlend;
import dev.scrollsmp.fx.render.FxDepth;
import dev.scrollsmp.fx.render.FxDraw;
import dev.scrollsmp.fx.render.FxStyle;
import dev.scrollsmp.fx.render.FxTex;
import java.util.Arrays;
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

    double shatter(Stage s, GiantPart giant) {
        Phases p = s.p;
        double age = (s.t - p.shatter) / 20.0;
        if (age < 0 || age > 7 || !giant.hasBreak) {
            return 0;
        }
        double[] at = giant.breakAt;
        double far = s.fromCam(at[0], at[1], at[2]);
        double burst = Math.exp(-age * 2.0);
        FxStyle st = FxStyle.GLOW.layer(-52);
        if (age < 3) {
            double size = far * (0.16 + 0.5 * Stage.smooth(age / 0.22));
            s.d.billboard(FxTex.GLOW_CORE, at[0], at[1], at[2], (float) size, (float) size, 0,
                    Stage.argb(0xFFF6DC, burst), st.intensity(2.4f));
            s.d.billboard(FxTex.GLOW_SOFT, at[0], at[1], at[2], (float) size * 3.2f, (float) size * 3.2f, 0,
                    Stage.argb(JADE, 0.85 * burst), st);
            s.d.billboard(FLARE, at[0], at[1], at[2], (float) (far * 3.4), (float) (far * 0.06), 0,
                    Stage.argb(PALE, 0.95 * burst), st.intensity(1.6f));
            s.d.billboard(FLARE, at[0], at[1], at[2], (float) (far * 0.05), (float) (far * 1.4), 0,
                    Stage.argb(PALE, 0.45 * burst), st);
            double star = Math.exp(-age * 1.6);
            s.d.billboardMirrored(STAR, at[0], at[1], at[2], (float) (far * (0.5 + 0.5 * Stage.smooth(age / 0.4))),
                    (float) (far * (0.5 + 0.5 * Stage.smooth(age / 0.4))), (float) (age * 0.15),
                    Stage.argb(0xFFFFFF, star), st.intensity(1.5f), false);
            s.d.glowPoint(at[0], at[1], at[2], 14f, Stage.argb(WHITE, burst));
        }
        double share = waveShare(age);
        if (share > 0 && share < 0.985) {
            double half = far * Math.tan(Math.asin(share));
            double level = (1 - Math.pow(share, 6)) * Math.min(1, age * 10) * s.master;
            s.d.billboardMirrored(SHOCK, at[0], at[1], at[2], (float) half, (float) half, (float) (age * 0.2),
                    Stage.argb(PALE, 0.95 * level), st.intensity(1.3f), true);
            s.d.billboardMirrored(SHOCK, at[0], at[1], at[2], (float) half * 1.04f, (float) half * 1.04f, (float) (-age * 0.15),
                    Stage.argb(JADE, 0.5 * level), st, true);
        }
        shards(s, giant, age);
        return burst;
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

    private static final FxTex NOISE = new FxTex("show/ghost_noise", true);
    private static final FxStyle TRAIL_FIRE = new FxStyle(FxBlend.FIRE, FxDepth.TEST, 8, true, 1, 1, 1, 1);
    private static final FxStyle TRAIL_SMOKE = new FxStyle(FxBlend.SMOKE, FxDepth.TEST, 6, false, 1, 1, 1, 1);
    private static final int FIRE_SLOTS = 520, SMOKE_SLOTS = 420, SPARK_SLOTS = 1100;
    private static final double FIRE_LEN = 0.09, SMOKE_LEN = 0.2, SPARK_LEN = 0.1;
    private final FireQuads fire = new FireQuads(), smoke = new FireQuads();
    private final double[] t0 = new double[3], t1 = new double[3], tan = new double[3], n1 = new double[3], n2 = new double[3];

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
        fire.n = 0;
        smoke.n = 0;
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
            double trailLevel = Math.min(1, u / 0.015 + 0.3) * Math.max(0, 1 - Math.max(0, u - 1) / 0.25);
            cometLevel[k] = level;
            System.arraycopy(a, 0, cometAt[k], 0, 3);
            double dist = s.fromCam(a[0], a[1], a[2]);
            double head = Math.max(5.0, dist * 0.07);
            double flick = 0.82 + 0.1 * Math.sin(sec * 37 + k) + 0.08 * Math.sin(sec * 23.7 + 2 * k);
            trail(s, giant, k, bearings[k], e, Math.max(0, u - 1) * p.comet / 20.0, sec, trailLevel, p);
            if (level <= 0.002) {
                continue;
            }
            cometPath(s, giant, k, bearings[k], Math.max(0, e - 0.004), b);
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
        if (smoke.n > 0) {
            s.d.quads(NOISE, smoke.xyz, smoke.uv, smoke.col, smoke.n, TRAIL_SMOKE);
        }
        if (fire.n > 0) {
            s.d.quads(NOISE, fire.xyz, fire.uv, fire.col, fire.n, TRAIL_FIRE);
        }
    }

    private void trail(Stage s, GiantPart giant, int k, float bearing, double e, double extra, double sec, double level, Phases p) {
        if (level <= 0.002) {
            return;
        }
        double secs = p.comet / 20.0;
        int from = (int) Math.floor(Math.max(0, e - SMOKE_LEN) * SMOKE_SLOTS), to = (int) Math.floor(e * SMOKE_SLOTS);
        for (int m = from; m <= to; m++) {
            double um = m / (double) SMOKE_SLOTS;
            double age = (e - um) * secs * 1.6 + extra;
            double life = 2.6 + 1.4 * Stage.hash(k * 7000 + m);
            if (age < 0 || age > life) {
                continue;
            }
            particle(s, giant, k, bearing, um, m, age, false);
            double share = age / life;
            double h = Stage.hash(k * 9000 + m);
            double size = Math.max(3.0, s.fromCam(t1[0], t1[1], t1[2]) * 0.05) * (1 + 2.6 * Math.sqrt(share)) * (0.8 + 0.4 * h);
            double alpha = level * Stage.smooth(age / 0.25) * Math.pow(1 - share, 1.5) * 0.5;
            int rgb = Stage.mix(0x2E5E4E, 0x0C1A15, Stage.clamp01(share * 1.3));
            billboardQuad(s, smoke, t1, size, size, sec * 0.2 + h * 6, 0, (int) Math.min(14, 2 + share * 12), Stage.argb(rgb, alpha));
        }
        from = (int) Math.floor(Math.max(0, e - FIRE_LEN) * FIRE_SLOTS);
        to = (int) Math.floor(e * FIRE_SLOTS);
        for (int m = from; m <= to; m++) {
            double um = m / (double) FIRE_SLOTS;
            double age = (e - um) * secs * 1.6 + extra;
            double life = 0.7 + 0.6 * Stage.hash(k * 5000 + m);
            if (age < 0 || age > life) {
                continue;
            }
            particle(s, giant, k, bearing, um, m, age, true);
            double share = age / life;
            double h = Stage.hash(k * 6000 + m);
            double d = s.fromCam(t1[0], t1[1], t1[2]);
            double w = Math.max(2.5, d * 0.035) * (0.9 + 1.6 * share) * (0.7 + 0.6 * h);
            double flick = 0.75 + 0.25 * Math.sin(sec * 31 + m * 1.7);
            double alpha = level * Stage.smooth(age / 0.06) * (1 - Stage.smooth((share - 0.35) / 0.65)) * flick;
            int rgb = share < 0.1 ? Stage.mix(PALE, 0x7DFFC8, share / 0.1)
                    : share < 0.45 ? Stage.mix(0x7DFFC8, 0x22C47E, (share - 0.1) / 0.35) : Stage.mix(0x22C47E, 0x0A5A38, (share - 0.45) / 0.55);
            flameQuad(s, t1, tan, w, w * (1.8 + 1.4 * (1 - share)), (int) Math.min(15, 2 + share * 13), Stage.argb(rgb, Math.min(1, 0.34 * alpha)));
        }
        from = (int) Math.floor(Math.max(0, e - SPARK_LEN) * SPARK_SLOTS);
        to = (int) Math.floor(e * SPARK_SLOTS);
        FxStyle st = FxStyle.GLOW.layer(11);
        for (int m = from; m <= to; m++) {
            double um = m / (double) SPARK_SLOTS;
            double age = (e - um) * secs * 1.6 + extra;
            double life = 0.5 + 0.9 * Stage.hash(k * 3000 + m);
            if (age < 0 || age > life) {
                continue;
            }
            cometPath(s, giant, k, bearing, um, t0);
            double h1 = Stage.hash(k * 3100 + m), h2 = Stage.hash(k * 3200 + m), h3 = Stage.hash(k * 3300 + m);
            double d = s.fromCam(t0[0], t0[1], t0[2]);
            double speed = Math.max(4, d * 0.06) * (0.5 + h3);
            double x = t0[0] + (h1 - 0.5) * 2 * speed * age, y = t0[1] + (h2 - 0.3) * speed * age - 9.8 * age * age,
                    z = t0[2] + (h3 - 0.5) * 2 * speed * age;
            double f = (1 - age / life) * level * (0.6 + 0.4 * Math.sin(s.at * 2.3 + m));
            double size = Math.max(0.6, d * 0.008) * (0.6 + h2);
            s.d.billboard(FxTex.GLOW_CORE, x, y, z, (float) size, (float) size, 0, Stage.argb(h1 > 0.65 ? WHITE : JADE, f), st);
        }
    }

    private void particle(Stage s, GiantPart giant, int k, float bearing, double um, int m, double age, boolean flame) {
        cometPath(s, giant, k, bearing, um, t1);
        cometPath(s, giant, k, bearing, Math.max(0, um - 0.003), t0);
        tan[0] = t1[0] - t0[0];
        tan[1] = t1[1] - t0[1];
        tan[2] = t1[2] - t0[2];
        double tl = Math.sqrt(tan[0] * tan[0] + tan[1] * tan[1] + tan[2] * tan[2]) + 1e-9;
        tan[0] /= tl;
        tan[1] /= tl;
        tan[2] /= tl;
        n1[0] = -tan[2];
        n1[1] = 0;
        n1[2] = tan[0];
        double nl = Math.hypot(n1[0], n1[2]) + 1e-9;
        n1[0] /= nl;
        n1[2] /= nl;
        n2[0] = tan[1] * n1[2] - tan[2] * n1[1];
        n2[1] = tan[2] * n1[0] - tan[0] * n1[2];
        n2[2] = tan[0] * n1[1] - tan[1] * n1[0];
        double d = s.fromCam(t1[0], t1[1], t1[2]);
        double base = Math.max(2.0, d * 0.03);
        double spread = base * (flame ? 2.2 : 2.6) * Math.pow(age, 0.7);
        double ang = m * 2.39996 + age * (flame ? 7 : 2.5) * (k % 2 == 0 ? 1 : -1);
        double r = spread * (0.5 + 0.5 * Stage.hash(k * 777 + m));
        t1[0] += (Math.cos(ang) * n1[0] + Math.sin(ang) * n2[0]) * r;
        t1[1] += (Math.cos(ang) * n1[1] + Math.sin(ang) * n2[1]) * r + (flame ? 2.0 : 3.5) * age;
        t1[2] += (Math.cos(ang) * n1[2] + Math.sin(ang) * n2[2]) * r;
    }

    private void billboardQuad(Stage s, FireQuads q, double[] at, double w, double h, double rot, int kind, int erosion, int argb) {
        double ex = at[0] - s.camX, ey = at[1] - s.camY, ez = at[2] - s.camZ;
        double rl = Math.sqrt(ex * ex + ez * ez) + 1e-9;
        double rx = -ez / rl, rz = ex / rl;
        double el = Math.sqrt(ex * ex + ey * ey + ez * ez) + 1e-9;
        double ux = (ey * rz) / el, uy = (ez * rx - ex * rz) / el, uz = (-ey * rx) / el;
        double c = Math.cos(rot), sn = Math.sin(rot);
        double ax = rx * c + ux * sn, ay = uy * sn, az = rz * c + uz * sn;
        double bx = -rx * sn + ux * c, by = uy * c, bz = -rz * sn + uz * c;
        q.quad(at[0], at[1], at[2], ax * w, ay * w, az * w, bx * h, by * h, bz * h, kind, erosion, argb);
    }

    private void flameQuad(Stage s, double[] at, double[] dir, double w, double len, int erosion, int argb) {
        double dx = -dir[0], dy = -dir[1] + 0.35, dz = -dir[2];
        double dl = Math.sqrt(dx * dx + dy * dy + dz * dz) + 1e-9;
        dx /= dl;
        dy /= dl;
        dz /= dl;
        double ex = at[0] - s.camX, ey = at[1] - s.camY, ez = at[2] - s.camZ;
        double sx = dy * ez - dz * ey, sy = dz * ex - dx * ez, sz = dx * ey - dy * ex;
        double sl = Math.sqrt(sx * sx + sy * sy + sz * sz);
        if (sl < 1e-6) {
            return;
        }
        fire.quad(at[0] + dx * len * 0.5, at[1] + dy * len * 0.5, at[2] + dz * len * 0.5, sx * w / sl, sy * w / sl, sz * w / sl,
                dx * len * 0.5, dy * len * 0.5, dz * len * 0.5, 0, erosion, argb);
    }

    static final class FireQuads {
        double[] xyz = new double[512 * 12];
        float[] uv = new float[512 * 8];
        int[] col = new int[512 * 4];
        int n;

        void quad(double x, double y, double z, double sx, double sy, double sz, double dx, double dy, double dz, int kind,
                  int erosion, int argb) {
            if (col.length < (n + 1) * 4) {
                int m = col.length * 2;
                xyz = Arrays.copyOf(xyz, m * 3);
                uv = Arrays.copyOf(uv, m * 2);
                col = Arrays.copyOf(col, m);
            }
            int o = n * 12;
            xyz[o] = x - sx - dx;
            xyz[o + 1] = y - sy - dy;
            xyz[o + 2] = z - sz - dz;
            xyz[o + 3] = x + sx - dx;
            xyz[o + 4] = y + sy - dy;
            xyz[o + 5] = z + sz - dz;
            xyz[o + 6] = x + sx + dx;
            xyz[o + 7] = y + sy + dy;
            xyz[o + 8] = z + sz + dz;
            xyz[o + 9] = x - sx + dx;
            xyz[o + 10] = y - sy + dy;
            xyz[o + 11] = z - sz + dz;
            float u0 = kind + 0.02f, u1 = kind + 0.98f, v0 = erosion + 0.02f, v1 = erosion + 0.98f;
            int u = n * 8;
            uv[u] = u0;
            uv[u + 1] = v0;
            uv[u + 2] = u1;
            uv[u + 3] = v0;
            uv[u + 4] = u1;
            uv[u + 5] = v1;
            uv[u + 6] = u0;
            uv[u + 7] = v1;
            int c = n * 4;
            col[c] = col[c + 1] = col[c + 2] = col[c + 3] = argb;
            n++;
        }
    }
}
