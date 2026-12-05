import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.stream.IntStream;
import javax.imageio.ImageIO;

public final class ShowTextureGen {
    private static Path out;

    public static void main(String[] args) throws IOException {
        out = Path.of(args.length > 0 ? args[0] : "src/main/resources/assets/scrollsfx/textures/show");
        Files.createDirectories(out);
        String only = args.length > 1 ? args[1] : "";

        if (only.isEmpty() || only.equals("energy")) {
            Noise n = new Noise(707);
            write("energy", 256, 512, 4, (u, v) -> {
                double d = Math.abs(u - 0.5) * 2;
                double stria = n.fbm(u * 10, v * 3, 0, 3, 5) * 0.5 + 0.5;
                double flow = n.fbm(u * 3 + stria * 0.4, v * 6, 0, 6, 4) * 0.5 + 0.5;
                double core = Math.exp(-sq(d / 0.10));
                double body = Math.exp(-sq(d / 0.42)) * (0.45 + 0.75 * smooth(0.3, 0.8, flow)) * (0.7 + 0.3 * stria);
                double a = clamp(core * 0.9 + body * 0.7) * window(d);
                return new float[]{1, 1, 1, (float) a};
            });
        }

        if (only.isEmpty() || only.equals("ring")) {
            write("ring", 512, 512, 8, (u, v) -> {
                double r = radius(u, v);
                double rim = Math.exp(-sq((r - 0.86) / 0.035));
                double inner = Math.exp(-sq((r - 0.78) / 0.12)) * 0.35;
                return new float[]{1, 1, 1, (float) (clamp(rim + inner) * window(r))};
            });
        }

        if (only.isEmpty() || only.equals("flare")) {
            write("flare", 512, 64, 8, (u, v) -> {
                double d = Math.abs(v - 0.5) * 2, e = Math.abs(u - 0.5) * 2;
                double a = (Math.exp(-sq(d / 0.12)) + 0.35 * Math.exp(-sq(d / 0.4))) * Math.pow(1 - e, 2.2);
                return new float[]{1, 1, 1, (float) (clamp(a / 1.2) * window(d))};
            });
        }

        if (only.isEmpty() || only.equals("rocks")) {
            Noise n = new Noise(808);
            write("rocks", 256, 256, 8, (u, v) -> {
                int cell = (u < 0.5 ? 0 : 1) + (v < 0.5 ? 0 : 2);
                double x = (u % 0.5) * 4 - 1, y = (v % 0.5) * 4 - 1;
                double ang = Math.atan2(y, x);
                double r = Math.sqrt(x * x + y * y);
                double edgeR = 0.62 + 0.22 * n.fbm(Math.cos(ang) * 1.2 + cell * 7, Math.sin(ang) * 1.2, 0, 0, 3);
                double sd = r - edgeR;
                double a = smooth(0.03, -0.03, sd);
                double rim = Math.exp(-sq((sd + 0.06) / 0.05)) * clamp(-y * 1.4 + 0.2);
                double tex = 0.12 + 0.1 * (n.fbm(x * 3 + cell, y * 3, 0, 0, 4) * 0.5 + 0.5);
                double c = clamp(tex + rim * 0.7);
                return new float[]{(float) c, (float) c, (float) c, (float) a};
            });
        }

        System.out.println("show textures written to " + out.toAbsolutePath());
    }

    private interface Shader {
        float[] at(double u, double v);
    }

    private static void write(String name, int w, int h, int flags, Shader shader) throws IOException {
        BufferedImage image = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        boolean tileU = (flags & 3) != 0, tileV = (flags & 1) != 0 || (flags & 4) != 0;
        int ss = (flags & 8) != 0 ? 4 : 1;
        int[] rgba = new int[w * h];
        IntStream.range(0, h).parallel().forEach(y -> {
            for (int x = 0; x < w; x++) {
                float[] acc = new float[4];
                for (int sy = 0; sy < ss; sy++) {
                    for (int sx = 0; sx < ss; sx++) {
                        double u = (x + (sx + 0.5) / ss) / w;
                        double v = (y + (sy + 0.5) / ss) / h;
                        float[] c = shader.at(u, v);
                        for (int i = 0; i < 3; i++) {
                            acc[i] += c[i] * c[3];
                        }
                        acc[3] += c[3];
                    }
                }
                float a = acc[3] / (ss * ss);
                float r = acc[3] > 1e-6f ? acc[0] / acc[3] : 1f, g = acc[3] > 1e-6f ? acc[1] / acc[3] : 1f,
                        b = acc[3] > 1e-6f ? acc[2] / acc[3] : 1f;
                double dither = (BAYER[(y & 3) * 4 + (x & 3)] + 0.5) / 16.0 - 0.5;
                int ai = q(a, dither);
                if ((!tileU && (x == 0 || x == w - 1)) || (!tileV && (y == 0 || y == h - 1))) {
                    ai = 0;
                }
                rgba[y * w + x] = (ai << 24) | (q(r, dither) << 16) | (q(g, dither) << 8) | q(b, dither);
            }
        });
        image.setRGB(0, 0, w, h, rgba, 0, w);
        File file = out.resolve(name + ".png").toFile();
        ImageIO.write(image, "png", file);
        System.out.println("  " + name + " " + w + "x" + h);
    }

    private static final int[] BAYER = {0, 8, 2, 10, 12, 4, 14, 6, 3, 11, 1, 9, 15, 7, 13, 5};

    private static int q(double value, double dither) {
        int i = (int) Math.round(clamp(value) * 255.0 + dither);
        return Math.max(0, Math.min(255, i));
    }

    private static double radius(double u, double v) {
        double x = (u - 0.5) * 2, y = (v - 0.5) * 2;
        return Math.sqrt(x * x + y * y);
    }

    private static double window(double r) {
        if (r >= 1) {
            return 0;
        }
        double t = 1 - r * r;
        return t * t;
    }

    private static double sq(double x) {
        return x * x;
    }

    private static double clamp(double x) {
        return x < 0 ? 0 : x > 1 ? 1 : x;
    }

    private static double smooth(double e0, double e1, double x) {
        double t = clamp((x - e0) / (e1 - e0));
        return t * t * (3 - 2 * t);
    }

    private static final class Noise {
        private final double[] gx = new double[4096], gy = new double[4096];
        private final long seed;

        Noise(long seed) {
            this.seed = seed;
            java.util.Random random = new java.util.Random(seed);
            for (int i = 0; i < gx.length; i++) {
                double a = random.nextDouble() * Math.PI * 2;
                gx[i] = Math.cos(a);
                gy[i] = Math.sin(a);
            }
        }

        private int hash(int x, int y, int px, int py) {
            if (px > 0) {
                x = Math.floorMod(x, px);
            }
            if (py > 0) {
                y = Math.floorMod(y, py);
            }
            int h = x * 73856093 ^ y * 19349663 ^ (int) seed * 83492791;
            h ^= h >>> 13;
            h *= 0x5bd1e995;
            h ^= h >>> 15;
            return Math.floorMod(h, gx.length);
        }

        double noise(double x, double y, int px, int py) {
            int x0 = (int) Math.floor(x), y0 = (int) Math.floor(y);
            double fx = x - x0, fy = y - y0;
            double n00 = dot(x0, y0, fx, fy, px, py), n10 = dot(x0 + 1, y0, fx - 1, fy, px, py);
            double n01 = dot(x0, y0 + 1, fx, fy - 1, px, py), n11 = dot(x0 + 1, y0 + 1, fx - 1, fy - 1, px, py);
            double ux = fade(fx), uy = fade(fy);
            return lerp(lerp(n00, n10, ux), lerp(n01, n11, ux), uy) * 1.41;
        }

        private double dot(int x, int y, double dx, double dy, int px, int py) {
            int h = hash(x, y, px, py);
            return gx[h] * dx + gy[h] * dy;
        }

        double fbm(double x, double y, int px, int py, int octaves) {
            double sum = 0, amp = 0.5, norm = 0;
            int f = 1;
            for (int i = 0; i < octaves; i++) {
                sum += amp * noise(x * f, y * f, px * f, py * f);
                norm += amp;
                amp *= 0.5;
                f *= 2;
            }
            return sum / norm;
        }

        private static double fade(double t) {
            return t * t * t * (t * (t * 6 - 15) + 10);
        }

        private static double lerp(double a, double b, double t) {
            return a + (b - a) * t;
        }
    }
}
