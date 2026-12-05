package dev.scrollsmp.fx.shattering;

import dev.scrollsmp.fx.render.FxDraw;
import dev.scrollsmp.fx.render.FxStyle;
import dev.scrollsmp.fx.render.FxTex;
import java.util.Arrays;

final class Crystals {
    static final int DEEP = 0x062A1F, JADE = 0x3DFFA8, PALE = 0xCFFFEA, WHITE = 0xF4FFFA;
    private static final int SIDES = 6;

    private double[] xyz = new double[256 * 12];
    private float[] uv = new float[256 * 8];
    private int[] col = new int[256 * 4];
    private double[] gxyz = new double[256 * 12];
    private float[] guv = new float[256 * 8];
    private int[] gcol = new int[256 * 4];
    private int n, g;
    private final double[] ring = new double[SIDES * 2 * 3];
    private final double[] tipA = new double[3], tipB = new double[3];
    private final double[] u = new double[3], w = new double[3];
    private double ox, oy, oz;

    double lx = 0, ly = 1, lz = 0, key = 0.6;
    double flash;

    void add(Stage s, double x, double y, double z, double ax, double ay, double az, double length, double radius,
             double roll, double seed, double glow, double alpha) {
        if (alpha <= 0.003 || length <= 0) {
            return;
        }
        double al = Math.sqrt(ax * ax + ay * ay + az * az);
        if (al < 1e-9) {
            ax = 0;
            ay = 1;
            az = 0;
            al = 1;
        }
        ax /= al;
        ay /= al;
        az /= al;
        ox = x;
        oy = y;
        oz = z;
        double px = Math.abs(ay) < 0.9 ? 0 : 1, py = Math.abs(ay) < 0.9 ? 1 : 0, pz = 0;
        u[0] = py * az - pz * ay;
        u[1] = pz * ax - px * az;
        u[2] = px * ay - py * ax;
        double ul = Math.sqrt(u[0] * u[0] + u[1] * u[1] + u[2] * u[2]);
        u[0] /= ul;
        u[1] /= ul;
        u[2] /= ul;
        w[0] = ay * u[2] - az * u[1];
        w[1] = az * u[0] - ax * u[2];
        w[2] = ax * u[1] - ay * u[0];
        double fwd = length * (0.55 + 0.1 * Stage.hash((long) (seed * 1e6) + 1));
        double back = length - fwd;
        double hiAt = fwd * (0.18 + 0.12 * Stage.hash((long) (seed * 1e6) + 2));
        double loAt = -back * (0.25 + 0.2 * Stage.hash((long) (seed * 1e6) + 3));
        tipA[0] = x + ax * fwd;
        tipA[1] = y + ay * fwd;
        tipA[2] = z + az * fwd;
        tipB[0] = x - ax * back;
        tipB[1] = y - ay * back;
        tipB[2] = z - az * back;
        for (int i = 0; i < SIDES; i++) {
            double th = roll + i * Math.PI * 2 / SIDES + (Stage.hash((long) (seed * 1e6) + 10 + i) - 0.5) * 0.5;
            double r = radius * (0.62 + 0.38 * Stage.hash((long) (seed * 1e6) + 20 + i));
            double cx = Math.cos(th) * r, cy = Math.sin(th) * r * 0.8;
            for (int h = 0; h < 2; h++) {
                double along = h == 0 ? hiAt : loAt;
                double shrink = h == 0 ? 1 : 0.85;
                int k = (i * 2 + h) * 3;
                ring[k] = x + ax * along + (u[0] * cx + w[0] * cy) * shrink;
                ring[k + 1] = y + ay * along + (u[1] * cx + w[1] * cy) * shrink;
                ring[k + 2] = z + az * along + (u[2] * cx + w[2] * cy) * shrink;
            }
        }
        for (int i = 0; i < SIDES; i++) {
            int j = (i + 1) % SIDES;
            int hi0 = (i * 2) * 3, hi1 = (j * 2) * 3, lo0 = (i * 2 + 1) * 3, lo1 = (j * 2 + 1) * 3;
            face(s, tipA, 0, ring, hi0, ring, hi1, ring, hi1, glow, alpha, 1.0);
            face(s, ring, hi0, ring, lo0, ring, lo1, ring, hi1, glow, alpha, 0.0);
            face(s, tipB, 0, ring, lo1, ring, lo0, ring, lo0, glow, alpha, 0.6);
        }
    }

    private void face(Stage s, double[] a, int ai, double[] b, int bi, double[] c, int ci, double[] d, int di,
                      double glow, double alpha, double tip) {
        double e1x = b[bi] - a[ai], e1y = b[bi + 1] - a[ai + 1], e1z = b[bi + 2] - a[ai + 2];
        double e2x = c[ci] - a[ai], e2y = c[ci + 1] - a[ai + 1], e2z = c[ci + 2] - a[ai + 2];
        double nx = e1y * e2z - e1z * e2y, ny = e1z * e2x - e1x * e2z, nz = e1x * e2y - e1y * e2x;
        double nl = Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (nl < 1e-12) {
            return;
        }
        nx /= nl;
        ny /= nl;
        nz /= nl;
        double mx = (a[ai] + b[bi] + c[ci]) / 3, my = (a[ai + 1] + b[bi + 1] + c[ci + 1]) / 3, mz = (a[ai + 2] + b[bi + 2] + c[ci + 2]) / 3;
        double vx = s.camX - mx, vy = s.camY - my, vz = s.camZ - mz;
        double vl = Math.sqrt(vx * vx + vy * vy + vz * vz) + 1e-9;
        vx /= vl;
        vy /= vl;
        vz /= vl;
        if (nx * (mx - ox) + ny * (my - oy) + nz * (mz - oz) < 0) {
            nx = -nx;
            ny = -ny;
            nz = -nz;
        }
        double facing = nx * vx + ny * vy + nz * vz;
        if (facing <= 0) {
            return;
        }
        double diff = Math.max(0, nx * lx + ny * ly + nz * lz);
        double rx = 2 * diff * nx - lx, ry = 2 * diff * ny - ly, rz = 2 * diff * nz - lz;
        double glint = Stage.ipow(Math.max(0, rx * vx + ry * vy + rz * vz), 18);
        double fres = Math.pow(1 - facing, 2.2);
        double r = 0.02 + 0.10 * diff * key + 0.16 * fres + 0.9 * glint + 0.20 * glow + 0.7 * flash;
        double gr = 0.16 + 0.45 * diff * key + 0.85 * fres + 1.0 * glint + 0.85 * glow + 0.75 * flash;
        double bl = 0.11 + 0.30 * diff * key + 0.55 * fres + 0.95 * glint + 0.55 * glow + 0.72 * flash;
        int base = FxDraw.argb((float) alpha, (float) Math.min(1, r), (float) Math.min(1, gr), (float) Math.min(1, bl));
        double hot = tip * (0.45 + 0.55 * glow);
        int tipCol = FxDraw.argb((float) alpha, (float) Math.min(1, r + 0.5 * hot), (float) Math.min(1, gr + 0.6 * hot),
                (float) Math.min(1, bl + 0.55 * hot));
        ensure(n + 1);
        int o = n * 12;
        put(xyz, o, a, ai);
        put(xyz, o + 3, b, bi);
        put(xyz, o + 6, c, ci);
        put(xyz, o + 9, d, di);
        Arrays.fill(uv, n * 8, n * 8 + 8, 0.5f);
        col[n * 4] = tip > 0 ? tipCol : base;
        col[n * 4 + 1] = base;
        col[n * 4 + 2] = base;
        col[n * 4 + 3] = base;
        n++;
        double light = Math.min(1, 0.85 * glint + 0.35 * glow * (0.4 + tip) + 0.5 * flash) * alpha;
        if (light > 0.04) {
            ensureGlow(g + 1);
            int go = g * 12;
            System.arraycopy(xyz, o, gxyz, go, 12);
            Arrays.fill(guv, g * 8, g * 8 + 8, 0.5f);
            int lc = FxDraw.argb(1f, (float) (0.55 * light), (float) light, (float) (0.8 * light));
            Arrays.fill(gcol, g * 4, g * 4 + 4, lc);
            g++;
        }
    }

    private static void put(double[] out, int o, double[] p, int pi) {
        out[o] = p[pi];
        out[o + 1] = p[pi + 1];
        out[o + 2] = p[pi + 2];
    }

    private void ensure(int quads) {
        if (col.length < quads * 4) {
            int m = Math.max(quads, col.length / 2) * 4;
            xyz = Arrays.copyOf(xyz, m * 3);
            uv = Arrays.copyOf(uv, m * 2);
            col = Arrays.copyOf(col, m);
        }
    }

    private void ensureGlow(int quads) {
        if (gcol.length < quads * 4) {
            int m = Math.max(quads, gcol.length / 2) * 4;
            gxyz = Arrays.copyOf(gxyz, m * 3);
            guv = Arrays.copyOf(guv, m * 2);
            gcol = Arrays.copyOf(gcol, m);
        }
    }

    void flush(Stage s, int layer) {
        if (n > 0) {
            s.d.quads(FxTex.WHITE, xyz, uv, col, n, FxStyle.EMISSIVE.layer(layer).bloom(false));
        }
        if (g > 0) {
            s.d.quads(FxTex.WHITE, gxyz, guv, gcol, g, FxStyle.GLOW.layer(layer + 1).intensity(1.6f));
        }
        n = 0;
        g = 0;
    }
}
