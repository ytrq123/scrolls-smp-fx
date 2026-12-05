package dev.scrollsmp.fx.shattering;

import dev.scrollsmp.fx.render.FxStyle;
import dev.scrollsmp.fx.render.FxTex;
import dev.scrollsmp.fx.render.FxWorldQuery;

final class ImpactPart {
    static final int JADE = 0x3DFFA8, PALE = 0xCFFFEA, WHITE = 0xF4FFFA;
    static final FxTex ENERGY = new FxTex("show/energy", true);
    static final FxTex RING = FxTex.of("show/ring");
    static final FxTex FLARE = FxTex.of("show/flare");
    static final FxTex ROCKS = FxTex.pixel("show/rocks");
    static final FxTex[] CORE = {ENERGY, FxTex.BEAM, ENERGY};
    static final double[] CORE_W = {2.4, 1.6, 3.4}, CORE_A = {0.8, 0.85, 0.6}, CORE_REP = {0.18, 0.3, 0.07}, CORE_SPEED = {0.22, 0.5, 1.1};

    private final double[] a = new double[3];
    private final Crystals crystals = new Crystals();
    double hit;
    static double waveArrives(Phases p) {
        return Math.max(0.4, p.boom / 20.0);
    }
    double wave;
    private double[] wallXyz = new double[96 * 4 * 3];
    private float[] wallUv = new float[96 * 4 * 2];
    private int[] wallCol = new int[96 * 4];
    private final double[] ringX = new double[97], ringZ = new double[97], ringBottom = new double[97], ringA = new double[97];

    static final FxTex BAND = FxTex.of("pack/shock_band_flat");
    static final FxTex FOOT = FxTex.of("pack/beam_flare");
    static final FxTex SHOCK = FxTex.of("pack/shock_band");

    void draw(Stage s, ClimaxPart climax, float[] bearings) {
        Phases p = s.p;
        hit = 0;
        wave = 0;
        for (int k = 0; k < Math.min(3, bearings.length); k++) {
            double age = (s.t - p.landed(k)) / 20.0;
            double life = p.pillar / 20.0;
            if (age < 0 || age > life + 1) {
                continue;
            }
            climax.landing(s, bearings[k], a);
            double fx = a[0], fy = a[1], fz = a[2];
            double dist = s.fromCam(fx, fy, fz);
            double stand = Stage.smooth(age / 0.8) * Stage.clamp01((life - age) / 10.0) * s.master;
            double boom = Math.exp(-age * 2.0) * s.master;
            hit = Math.max(hit, age < 1.5 ? boom : 0);
            FxStyle st = FxStyle.GLOW.layer(-70);
            double horizon = (0.35 * stand + 0.9 * boom) * s.master;
            s.d.billboard(FxTex.GLOW_SOFT, fx, fy + dist * 0.01, fz, (float) (dist * 1.1), (float) (dist * 0.07), 0,
                    Stage.argb(JADE, 0.6 * horizon), FxStyle.GLOW.layer(-75));
            double fogLit = (0.85 * boom + 0.3 * stand) * s.master;
            s.d.billboard(FxTex.GLOW_SOFT, fx, fy + dist * 0.015, fz, (float) (dist * (0.5 + 0.5 * boom)), (float) (dist * 0.07), 0,
                    Stage.argb(Stage.mix(PALE, JADE, Stage.clamp01(age / 1.0)), 0.5 * fogLit), FxStyle.GLOW.layer(-30));
            if (age < 8) {
                double flare = (Math.min(1, age * 6) * Math.exp(-age * 0.7)) * s.master;
                s.d.billboard(FxTex.GLOW_SOFT, fx, fy + dist * 0.05, fz, (float) (dist * 1.7), (float) (dist * 0.32), 0,
                        Stage.argb(Stage.mix(PALE, JADE, Stage.clamp01(age / 2.5)), 0.55 * flare), FxStyle.GLOW.layer(-77));
                double top = s.ay + 280;
                s.d.billboard(FxTex.GLOW_SOFT, fx, top, fz, (float) (dist * 0.9), (float) (dist * 0.3), 0,
                        Stage.argb(PALE, 0.4 * flare), FxStyle.GLOW.layer(-92));
            }
            if (age < 5) {
                double snap = Math.exp(-age * 5.0) * s.master;
                s.d.billboard(FxTex.GLOW_CORE, fx, fy + dist * 0.03, fz, (float) (dist * 0.5), (float) (dist * 0.5), 0,
                        Stage.argb(WHITE, snap), st.intensity(2.8f));
                s.d.billboard(FxTex.GLOW_SOFT, fx, fy + dist * 0.05, fz, (float) (dist * 1.2), (float) (dist * 0.9), 0,
                        Stage.argb(PALE, 0.7 * snap), st.intensity(1.6f));
                s.d.billboard(FxTex.GLOW_CORE, fx, fy + dist * 0.03, fz, (float) (dist * 0.2), (float) (dist * 0.2), 0,
                        Stage.argb(WHITE, 0.7 * boom), st.intensity(1.6f));
                groundRing(s, fx, fy, fz, dist, age);
                fireball(s, k, fx, fy, fz, dist, age);
                dust(s, k, fx, fy, fz, dist, age);
                s.d.billboard(FLARE, fx, fy + dist * 0.01, fz, (float) (dist * 1.6), (float) (dist * 0.03), 0,
                        Stage.argb(PALE, 0.95 * boom), st.intensity(1.5f));
                double fire = Math.min(1, age * 8) * Math.exp(-age * 0.55) * s.master;
                double w = dist * (0.24 + 0.62 * Stage.smooth(age / 1.2));
                double base = fy - dist * 0.01 + dist * 0.03 * Stage.smooth(age / 2.0);
                column(s, FxTex.GLOW_SOFT, fx, base, fz, w, w * 0.62, Stage.argb(0x8CFFD0, Math.min(1, 0.9 * fire)), 0.3,
                        FxStyle.GLOW.layer(-31).intensity(1.6f));
                s.d.billboard(FxTex.GLOW_SOFT, fx, base + w * 0.16, fz, (float) (w * 0.6), (float) (w * 0.34), 0,
                        Stage.argb(PALE, 0.95 * fire), FxStyle.GLOW.layer(-30).intensity(1.8f));
                s.d.billboard(FxTex.GLOW_CORE, fx, base + w * 0.12, fz, (float) (w * 0.26), (float) (w * 0.16), 0,
                        Stage.argb(WHITE, fire), FxStyle.GLOW.layer(-30).intensity(2.2f));
                double burstW = dist * (0.08 + 0.36 * Math.exp(-age * 2.5));
                s.d.beam(FxTex.HAZE, fx, fy - dist * 0.05, fz, fx, fy + dist * 1.5, fz, (float) burstW,
                        Stage.argb(PALE, 0.9 * boom), Stage.argb(JADE, 0), 8, (float) (1 / dist), 0, st.intensity(1.4f));
                debris(s, k, fx, fy, fz, dist, age);
            }
            if (age < waveArrives(p) + 1.0) {
                wave = Math.max(wave, groundWave(s, fx, fy, fz, dist, age));
            }
            if (stand <= 0.003) {
                continue;
            }
            double height = dist * 1.5;
            double sec = s.at / 20.0;
            double jit = jitter(s.at, k, 0), jit2 = jitter(s.at, k, 1);
            double flicker = 0.68 + 0.32 * jit;
            double pulse = pulse(sec, k) * flicker;
            double w = dist * 0.05 * (0.86 + 0.1 * Math.sin(sec * 3.1 + k) + 0.16 * (jit2 - 0.5));
            double base = fy - dist * 0.02;
            s.d.beam(FxTex.HAZE, fx, base, fz, fx, fy + height, fz, (float) (w * 5.0), Stage.argb(JADE, 0.42 * stand * (0.75 + 0.25 * pulse)),
                    Stage.argb(JADE, 0), 12, (float) (1 / (dist * 0.4)), (float) (-sec * 0.05), st.bloom(false));
            s.d.beam(FxTex.HAZE, fx, base, fz, fx, fy + height, fz, (float) (w * 2.3), Stage.argb(JADE, 0.9 * stand * pulse),
                    Stage.argb(JADE, 0.05 * stand), 16, (float) (1 / (dist * 0.5)), 0, st.intensity(1.4f));
            for (int c = 0; c < CORE.length; c++) {
                double weight = look(s.at, k, c);
                if (weight <= 0.01) {
                    continue;
                }
                s.d.beam(CORE[c], fx, base, fz, fx, fy + height, fz, (float) (w * CORE_W[c] * (0.9 + 0.2 * jit2)),
                        Stage.argb(PALE, CORE_A[c] * weight * stand * pulse), Stage.argb(JADE, 0), 16,
                        (float) (1 / (dist * CORE_REP[c])), (float) (-sec * CORE_SPEED[c] + k + c), st.intensity(1.3f));
            }
            s.d.beam(FxTex.HAZE, fx, base, fz, fx, fy + height * 0.9, fz, (float) (w * (0.9 + 0.35 * jit)),
                    Stage.argb(WHITE, 0.95 * stand * flicker), Stage.argb(PALE, 0.1 * stand), 12, (float) (1 / (dist * 0.25)), 0, st.intensity(2.0f));
            s.d.billboardMirrored(FOOT, fx, fy + dist * 0.004, fz, (float) (dist * 0.24), (float) (dist * 0.12), 0,
                    Stage.argb(0xFFFFFF, Math.min(1, stand * (0.7 + 0.6 * boom) * flicker)), st.intensity(1.3f), false);
            s.d.billboard(FxTex.GLOW_SOFT, fx, fy + dist * 0.01, fz, (float) (dist * 0.16), (float) (dist * 0.07), 0,
                    Stage.argb(JADE, 0.7 * stand * pulse), st);
            double top = s.ay + 280;
            s.d.billboard(FxTex.GLOW_SOFT, fx, top, fz, (float) (dist * 0.3), (float) (dist * 0.1), 0,
                    Stage.argb(JADE, 0.4 * stand * pulse), FxStyle.GLOW.layer(-92));
            sparks(s, k, fx, fy, fz, dist, w, height, stand, sec);
            int motes = s.count(10);
            for (int i = 0; i < motes; i++) {
                double ph = (sec * (0.05 + 0.04 * Stage.hash(k * 100 + i)) + Stage.hash(k * 100 + i + 50)) % 1.0;
                double ang = Stage.hash(k * 100 + i + 7) * Math.PI * 2 + sec * 0.4;
                double rad = w * (1.5 + 2.5 * Stage.hash(k * 100 + i + 9));
                double size = dist * 0.004;
                s.d.billboard(FxTex.GLOW_CORE, fx + Math.cos(ang) * rad, fy + ph * height * 0.7, fz + Math.sin(ang) * rad,
                        (float) size, (float) size, 0, Stage.argb(PALE, 0.8 * stand * Math.sin(ph * Math.PI)), st);
            }
            s.d.glowPoint(fx, fy + dist * 0.05, fz, 3f, Stage.argb(JADE, stand));
        }
    }

    static double jitter(double at, int k, int which) {
        long slot = (long) Math.floor(at / 2.0);
        return which == 0 ? Stage.hash(slot * 13 + k * 7) : Stage.hash(slot * 29 + k * 11 + 3);
    }

    static double pulse(double sec, int k) {
        return 0.8 + 0.13 * Math.sin(sec * 2.3 + k) + 0.07 * Math.sin(sec * 7.1 + 2 * k);
    }

    static double look(double at, int k, int c) {
        double cycle = at / 7.0 + k * 1.37;
        long now = (long) Math.floor(cycle);
        double blend = Stage.smooth((cycle - now) / 0.35);
        int lookNow = (int) (Stage.hash(now * 17 + k) * CORE.length), lookWas = (int) (Stage.hash((now - 1) * 17 + k) * CORE.length);
        return (c == lookNow ? blend : 0) + (c == lookWas ? 1 - blend : 0);
    }

    private final double[] colXyz = new double[2 * 4 * 3];
    private final float[] colUv = new float[2 * 4 * 2];
    private final int[] colCol = new int[2 * 4];

    private void column(Stage s, FxTex tex, double x, double bottom, double z, double halfW, double height, int argb,
                        double fadeShare, FxStyle style) {
        double dx = x - s.camX, dz = z - s.camZ;
        double l = Math.hypot(dx, dz) + 1e-9;
        double rx = -dz / l * halfW, rz = dx / l * halfW;
        double[] ys = {bottom, bottom + height * fadeShare, bottom + height};
        float[] vs = {1f, (float) (1 - fadeShare), 0f};
        int clear = argb & 0x00FFFFFF;
        for (int q = 0; q < 2; q++) {
            for (int c = 0; c < 4; c++) {
                int row = q + (c == 1 || c == 2 ? 1 : 0);
                double side = c == 2 || c == 3 ? 1 : -1;
                int idx = q * 4 + c;
                colXyz[idx * 3] = x + rx * side;
                colXyz[idx * 3 + 1] = ys[row];
                colXyz[idx * 3 + 2] = z + rz * side;
                colUv[idx * 2] = side > 0 ? 1f : 0f;
                colUv[idx * 2 + 1] = vs[row];
                colCol[idx] = row == 0 ? clear : argb;
            }
        }
        s.d.quads(tex, colXyz, colUv, colCol, 2, style);
    }

    private double groundWave(Stage s, double fx, double fy, double fz, double dist, double age) {
        double arrives = waveArrives(s.p);
        double share = Math.pow(Math.max(0, age) / arrives, 0.82);
        double since = age - arrives;
        double pass = since < -0.25 ? 0 : Math.exp(-Math.max(0, since) * 2.2) * Stage.smooth((since + 0.25) / 0.25);
        if (share >= 1.06) {
            return pass * s.master;
        }
        double radius = dist * share;
        double fade = Math.min(1, age * 5) * (1 - Stage.smooth((share - 0.82) / 0.2)) * s.master;
        if (fade <= 0.004) {
            return pass * s.master;
        }
        int segs = 96;
        if (wallCol.length < segs * 4) {
            wallXyz = new double[segs * 12];
            wallUv = new float[segs * 8];
            wallCol = new int[segs * 4];
        }
        double height = Math.max(6, dist * 0.07 * (1 - 0.5 * share));
        FxWorldQuery world = s.f.world();
        double reach = s.far / 0.9 / 4 * 0.85;
        int q = 0;
        for (int j = 0; j <= segs; j++) {
            double th = Math.PI * 2 * j / segs;
            double x = fx + Math.cos(th) * radius, z = fz + Math.sin(th) * radius;
            double dc = Math.hypot(x - s.camX, z - s.camZ);
            double ground = fy - 4;
            if (world != null && dc < reach) {
                double g = world.groundY(x, z);
                if (Math.abs(g - (s.camY - 1.62)) > 0.01) {
                    double k = Stage.smooth((reach - dc) / (reach * 0.25));
                    ground = ground + (g - 2 - ground) * k;
                }
            }
            ringBottom[j] = ground;
            ringX[j] = x;
            ringZ[j] = z;
            double near = Stage.smooth((s.fromCam(x, ground + height * 0.3, z) - 14) / 60.0);
            ringA[j] = fade * near;
        }
        for (int pass2 = 0; pass2 < 2; pass2++) {
            q = 0;
            for (int j = 0; j < segs; j++) {
                for (int c = 0; c < 4; c++) {
                    int sj = j + (c == 2 || c == 3 ? 1 : 0);
                    boolean up = c == 0 || c == 3;
                    double top = pass2 == 0 ? height : height * 0.6;
                    int idx = q * 4 + c;
                    wallXyz[idx * 3] = ringX[sj];
                    wallXyz[idx * 3 + 1] = ringBottom[sj] + (up ? top : 0);
                    wallXyz[idx * 3 + 2] = ringZ[sj];
                    wallUv[idx * 2] = up ? 0.98f : 0.5f;
                    wallUv[idx * 2 + 1] = (float) (sj * 0.37);
                    double a = ringA[sj];
                    wallCol[idx] = pass2 == 0 ? Stage.argb(0x8AA096, 0.45 * a) : Stage.argb(Stage.mix(PALE, JADE, 0.4), 0.55 * a);
                }
                q++;
            }
            s.d.quads(FxTex.HAZE, wallXyz, wallUv, wallCol, q, pass2 == 0 ? FxStyle.ALPHA.layer(-31) : FxStyle.GLOW.layer(-30).bloom(false));
        }
        return pass * s.master;
    }

    private void sparks(Stage s, int k, double fx, double fy, double fz, double dist, double w, double height, double stand,
                        double sec) {
        FxStyle st = FxStyle.GLOW.layer(-69);
        int sparks = s.count(40);
        for (int i = 0; i < sparks; i++) {
            double h1 = Stage.hash(k * 2000 + i), h2 = Stage.hash(k * 2000 + i + 500), h3 = Stage.hash(k * 2000 + i + 900);
            double ph = (sec * (0.16 + 0.26 * h1) + h2) % 1.0;
            double ang = h3 * Math.PI * 2 + sec * (0.6 + h1) + ph * 3;
            double rad = w * (0.8 + 1.6 * h2) * (1 + 0.5 * ph);
            double size = dist * (0.0025 + 0.003 * h3) * (0.7 + 0.5 * Math.sin(s.at * 1.3 + i));
            double a = stand * Math.sin(ph * Math.PI) * (0.5 + 0.4 * Math.sin(s.at * 0.9 + i * 1.7));
            s.d.billboard(FxTex.GLOW_CORE, fx + Math.cos(ang) * rad, fy + ph * height * 0.75, fz + Math.sin(ang) * rad,
                    (float) size, (float) size, 0, Stage.argb(h1 > 0.7 ? WHITE : PALE, a), st);
        }
    }

    private void groundRing(Stage s, double fx, double fy, double fz, double dist, double age) {
        FxStyle st = FxStyle.GLOW.layer(-32);
        for (int r = 0; r < 2; r++) {
            double a = age - r * 0.25;
            if (a < 0 || a > 2.2) {
                continue;
            }
            double share = 1 - Math.exp(-a * 1.9);
            float rad = (float) (dist * (0.04 + 0.9 * share) * (r == 0 ? 1 : 0.7));
            double alpha = Math.min(1, a * 10) * Math.pow(1 - a / 2.2, 1.4) * s.master;
            s.d.quad(RING, fx, fy + 1.5, fz, rad, 0, 0, 0, 0, rad, Stage.argb(r == 0 ? PALE : JADE, 0.9 * alpha), st.intensity(1.5f));
            s.d.quad(FxTex.GLOW_SOFT, fx, fy + 1.0, fz, rad * 1.1f, 0, 0, 0, 0, rad * 1.1f, Stage.argb(JADE, 0.2 * alpha), st.bloom(false));
        }
    }

    private void fireball(Stage s, int k, double x, double y, double z, double dist, double age) {
        if (age > 3.0) {
            return;
        }
        int n = s.count(26);
        FxStyle st = FxStyle.GLOW.layer(-30);
        for (int i = 0; i < n; i++) {
            double h1 = Stage.hash(k * 900 + i), h2 = Stage.hash(k * 900 + i + 1), h3 = Stage.hash(k * 900 + i + 2);
            double th = h1 * Math.PI * 2, el = h2 * Math.toRadians(75);
            double r = dist * 0.2 * (1 - Math.exp(-age * 2.4)) * (0.45 + 0.55 * h3);
            double px = x + Math.cos(th) * Math.cos(el) * r, py = y + Math.sin(el) * r + dist * 0.02 * age, pz = z + Math.sin(th) * Math.cos(el) * r;
            double size = dist * (0.06 + 0.05 * h3) * (1 + 0.8 * age);
            double alpha = Math.min(1, age * 12) * Math.pow(1 - age / 3.0, 1.6) * 0.6 * s.master;
            int rgb = age < 0.4 ? Stage.mix(WHITE, PALE, age / 0.4) : Stage.mix(PALE, 0x1FAF7A, Stage.clamp01((age - 0.4) / 1.6));
            s.d.billboard(FxTex.SMOKE, px, py, pz, (float) size, (float) size, (float) (h1 * 6 + age * (h2 - 0.5)),
                    Stage.argb(rgb, alpha), st.intensity(1.3f));
        }
    }

    private void dust(Stage s, int k, double x, double y, double z, double dist, double age) {
        if (age > 4.5) {
            return;
        }
        int n = s.count(28);
        FxStyle st = FxStyle.ALPHA.layer(-33);
        for (int i = 0; i < n; i++) {
            double h1 = Stage.hash(k * 800 + i), h2 = Stage.hash(k * 800 + i + 1), h3 = Stage.hash(k * 800 + i + 2);
            double th = h1 * Math.PI * 2;
            double out = dist * (0.03 + 0.1 * h2) * (1 - Math.exp(-age * 1.6));
            double up = dist * (0.01 + 0.06 * h3) * (1 - Math.exp(-age * 1.2));
            double size = dist * (0.025 + 0.03 * h3) * (1 + 1.4 * age / 4.5);
            double alpha = Math.min(1, age * 4) * Math.pow(1 - age / 4.5, 1.3) * 0.75 * s.master;
            int rgb = Stage.mix(0x4E5C55, 0x262E2A, h2);
            s.d.billboard(FxTex.SMOKE, x + Math.cos(th) * out, y + up + size * 0.3, z + Math.sin(th) * out, (float) size,
                    (float) size, (float) (h1 * 6 + age * 0.3), Stage.argb(rgb, alpha), st);
        }
    }

    private void debris(Stage s, int k, double x, double y, double z, double dist, double age) {
        int n = s.count(60);
        double g = dist * 0.12;
        for (int i = 0; i < n; i++) {
            double h1 = Stage.hash(k * 500 + i * 4), h2 = Stage.hash(k * 500 + i * 4 + 1), h3 = Stage.hash(k * 500 + i * 4 + 2);
            double th = h1 * Math.PI * 2;
            double out = dist * (0.02 + 0.06 * h2), up = dist * (0.08 + 0.14 * h3);
            double py = y + up * age - 0.5 * g * age * age;
            if (py < y - 2 || age > 3.5) {
                continue;
            }
            double px = x + Math.cos(th) * out * age, pz = z + Math.sin(th) * out * age;
            double size = dist * (0.006 + 0.011 * h2);
            int cell = i % 4;
            float u0 = (cell % 2) * 0.5f, v0 = (cell / 2) * 0.5f;
            double rot = age * (2 + 5 * h3) * (h1 > 0.5 ? 1 : -1);
            double fade = Math.min(1, (3.5 - age) / 0.8);
            double cool = Stage.clamp01(age / 2.5);
            double vy = up - g * age;
            crystals.add(s, px, py, pz, Math.cos(th) * out, vy, Math.sin(th) * out, size * 3.2, size * 0.7, rot, h1 + i * 0.37,
                    0.95 * (1 - 0.6 * cool), fade);
            s.d.billboard(FxTex.GLOW_CORE, px, py, pz, (float) size * 2.2f, (float) size * 2.2f, 0,
                    Stage.argb(i % 3 == 0 ? PALE : JADE, 0.7 * fade * (1 - 0.6 * cool)), FxStyle.GLOW.layer(-28));
            double pa = Math.max(0, age - 0.18);
            double qx = x + Math.cos(th) * out * pa, qy = y + up * pa - 0.5 * g * pa * pa, qz = z + Math.sin(th) * out * pa;
            double[] line = {qx, qy, qz, px, py, pz};
            float[] lw = {(float) (size * 0.2), (float) (size * 1.2)};
            int[] lc = {Stage.argb(JADE, 0), Stage.argb(PALE, 0.6 * fade * (1 - 0.5 * cool))};
            s.d.ribbon(FxTex.STREAK_SOFT, line, 2, lw, lc, 0.01f, 0, FxStyle.GLOW.layer(-28));
        }
        crystals.lx = s.fx * -0.3;
        crystals.ly = 0.6;
        crystals.lz = s.fz * -0.3;
        crystals.flash = 0.3 * Math.exp(-age * 1.5);
        crystals.flush(s, -29);
    }
}
