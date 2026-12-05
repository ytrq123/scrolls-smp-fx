package dev.scrollsmp.fx.shattering;

import dev.scrollsmp.fx.render.FxStyle;
import dev.scrollsmp.fx.render.FxTex;
import java.util.Random;

final class Bolts {
    static final int JADE = 0x3DFFA8, PALE = 0xCFFFEA, WHITE = 0xF4FFFA;
    private static final int MAX = 200;
    private final double[] pts = new double[MAX * 3];
    private final double[] keep = new double[MAX * 3];
    private final float[] widths = new float[MAX];
    private final int[] colors = new int[MAX];

    int path(Random r, double[] from, double[] to, int segments, double roughness) {
        segments = Math.min(MAX - 1, segments);
        double len = Math.sqrt(Stage.sq(to[0] - from[0]) + Stage.sq(to[1] - from[1]) + Stage.sq(to[2] - from[2]));
        for (int i = 0; i <= segments; i++) {
            double k = (double) i / segments;
            for (int j = 0; j < 3; j++) {
                pts[i * 3 + j] = from[j] + (to[j] - from[j]) * k;
            }
        }
        for (int step = Integer.highestOneBit(segments); step > 1; step /= 2) {
            for (int i = 0; i + step <= segments; i += step) {
                int mid = i + step / 2;
                double amp = len * roughness * step / segments;
                for (int j = 0; j < 3; j++) {
                    pts[mid * 3 + j] = (pts[i * 3 + j] + pts[(i + step) * 3 + j]) * 0.5 + (r.nextDouble() - 0.5) * 2 * amp;
                }
            }
        }
        return segments + 1;
    }

    void at(int i, double[] out) {
        out[0] = pts[i * 3];
        out[1] = pts[i * 3 + 1];
        out[2] = pts[i * 3 + 2];
    }

    void draw(Stage s, int n, double width, double level, boolean taper, int layer) {
        if (level <= 0.01 || n < 2) {
            return;
        }
        System.arraycopy(pts, 0, keep, 0, n * 3);
        strip(s, n, width * 0.26, WHITE, Math.min(1, level * 1.1), taper, FxTex.STREAK, 2.2f, layer + 1);
        strip(s, n, width, JADE, Math.min(1, 0.85 * level), taper, FxTex.STREAK, 1.5f, layer);
        int h = 0;
        for (int i = 0; i < n; i += 2) {
            System.arraycopy(keep, i * 3, pts, h * 3, 3);
            h++;
        }
        strip(s, h, width * 6.5, JADE, 0.3 * level, taper, FxTex.STREAK_SOFT, 1f, layer - 1);
        System.arraycopy(keep, 0, pts, 0, n * 3);
    }

    private void strip(Stage s, int n, double width, int rgb, double alpha, boolean taper, FxTex tex, float hot, int layer) {
        for (int i = 0; i < n; i++) {
            double k = taper ? 1 - (double) i / (n - 1) : 1;
            double edge = Math.min(1.0, Math.min(i, n - 1 - i) / 3.0);
            widths[i] = (float) (width * (taper ? 0.25 + 0.75 * k : 0.45 + 0.55 * edge));
            colors[i] = Stage.argb(rgb, alpha * (taper ? k : 0.35 + 0.65 * edge));
        }
        s.d.ribbon(tex, pts, n, widths, colors, (float) (1 / Math.max(1, width * 8)), 0, FxStyle.GLOW.layer(layer).intensity(hot));
    }

    void bolt(Stage s, long seed, double[] from, double[] to, double width, double level, int forks, double sideX,
              double sideZ, int layer) {
        Random r = new Random(seed);
        int n = path(r, from, to, 64, 0.085);
        double len = Math.sqrt(Stage.sq(to[0] - from[0]) + Stage.sq(to[1] - from[1]) + Stage.sq(to[2] - from[2]));
        double[] main = new double[n * 3];
        System.arraycopy(pts, 0, main, 0, n * 3);
        draw(s, n, width, level, false, layer);
        double[] a = new double[3], b = new double[3], c = new double[3], d = new double[3];
        for (int f = 0; f < forks; f++) {
            int i = 5 + r.nextInt(n - 22);
            System.arraycopy(main, i * 3, a, 0, 3);
            double fl = len * (0.14 + 0.24 * r.nextDouble());
            double side = r.nextBoolean() ? 1 : -1;
            double dx = main[(i + 5) * 3] - a[0], dy = main[(i + 5) * 3 + 1] - a[1], dz = main[(i + 5) * 3 + 2] - a[2];
            double dl = Math.sqrt(dx * dx + dy * dy + dz * dz) + 1e-9;
            double lean = 0.45 + 0.6 * r.nextDouble();
            b[0] = a[0] + (dx / dl * 0.55 + sideX * side * lean) * fl;
            b[1] = a[1] + (dy / dl * 0.55 - 0.2 * r.nextDouble()) * fl;
            b[2] = a[2] + (dz / dl * 0.55 + sideZ * side * lean) * fl;
            int m = path(r, a, b, 32, 0.15);
            draw(s, m, width * 0.55, level * 0.8, true, layer);
            if (r.nextDouble() < 0.7) {
                int k = 8 + r.nextInt(14);
                at(k, c);
                d[0] = c[0] + (sideX * side * (0.3 + 0.5 * r.nextDouble())) * fl * 0.6;
                d[1] = c[1] - (0.25 + 0.4 * r.nextDouble()) * fl * 0.5;
                d[2] = c[2] + (sideZ * side * (0.3 + 0.5 * r.nextDouble())) * fl * 0.6;
                int m2 = path(r, c, d, 16, 0.18);
                draw(s, m2, width * 0.32, level * 0.6, true, layer);
            }
        }
    }
}
