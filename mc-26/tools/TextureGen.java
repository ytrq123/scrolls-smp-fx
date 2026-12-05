import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.imageio.ImageIO;

public final class TextureGen {
    private static Path out;

    public static void main(String[] args) throws IOException {
        out = Path.of(args.length > 0 ? args[0] : "src/main/resources/assets/scrollsfx/textures/fx");
        Files.createDirectories(out);

        write("white", 8, 8, true, (u, v) -> new float[]{1, 1, 1, 1});

        write("glow_soft", 256, 256, false, (u, v) -> {
            double r = radius(u, v);
            double a = 0.55 * Math.exp(-sq(r / 0.10)) + 0.30 * Math.exp(-sq(r / 0.28)) + 0.15 / (1 + sq(r / 0.12));
            return white(a / 1.0 * window(r));
        });

        write("glow_core", 128, 128, false, (u, v) -> {
            double r = radius(u, v);
            double a = Math.exp(-sq(r / 0.075)) + 0.35 * Math.exp(-sq(r / 0.24));
            return white(a / 1.35 * window(r));
        });

        write("streak", 64, 128, true, (u, v) -> {
            double d = Math.abs(v - 0.5) * 2.0;
            double a = Math.exp(-sq(d / 0.07)) + 0.45 * Math.exp(-sq(d / 0.30)) + 0.12 * Math.exp(-sq(d / 0.6));
            return white(a / 1.57 * window(d));
        });

        write("streak_soft", 16, 128, true, (u, v) -> {
            double d = Math.abs(v - 0.5) * 2.0;
            return white(Math.exp(-sq(d / 0.42)) * window(d));
        });

        Perlin beamNoise = new Perlin(7, 1, 16);
        write("beam", 128, 256, true, (u, v) -> {
            double d = Math.abs(u - 0.5) * 2.0;
            double a = Math.exp(-sq(d / 0.05)) + 0.5 * Math.exp(-sq(d / 0.20)) + 0.22 * Math.exp(-sq(d / 0.48));
            double stria = 0.86 + 0.14 * beamNoise.fbm(u * 1, v * 16, 3);
            return white(a / 1.72 * stria * window(d));
        });

        write("haze", 128, 16, true, (u, v) -> {
            double d = Math.abs(u - 0.5) * 2.0;
            return white(Math.exp(-sq(d / 0.42)) * window(d));
        });

        Perlin smokeNoise = new Perlin(11, 8, 8);
        write("smoke", 256, 256, false, (u, v) -> {
            double r = radius(u, v);
            double n = smokeNoise.fbm(u * 8, v * 8, 5) * 0.5 + 0.5;
            double body = smooth(0.0, 1.0, 1.0 - r * 1.05);
            double a = clamp(body * (0.35 + 0.9 * n) - 0.12) * window(r);
            return white(Math.pow(a, 1.2));
        });

        write("vignette", 256, 256, false, (u, v) -> {
            double x = (u - 0.5) * 2, y = (v - 0.5) * 2;
            double r = Math.sqrt(x * x * 0.8 + y * y);
            return new float[]{0, 0, 0, (float) Math.pow(smooth(0.35, 1.45, r), 1.6)};
        });

        System.out.println("textures written to " + out.toAbsolutePath());
    }

    private interface Shader {
        float[] at(double u, double v);
    }

    private static void write(String name, int w, int h, boolean opaqueOk, Shader shader) throws IOException {
        BufferedImage image = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        for (int y = 0; y < h; y++) {
            for (int x = 0; x < w; x++) {
                float[] acc = new float[4];
                for (int sy = 0; sy < 4; sy++) {
                    for (int sx = 0; sx < 4; sx++) {
                        double u = (x + (sx + 0.5) / 4.0) / w;
                        double v = (y + (sy + 0.5) / 4.0) / h;
                        float[] c = shader.at(u, v);
                        for (int i = 0; i < 4; i++) {
                            acc[i] += c[i] / 16f;
                        }
                    }
                }
                double dither = (BAYER[(y & 3) * 4 + (x & 3)] + 0.5) / 16.0 - 0.5;
                int a = q(acc[3], dither);
                int r = q(acc[0], dither);
                int g = q(acc[1], dither);
                int b = q(acc[2], dither);
                if (!opaqueOk && x == 0 || !opaqueOk && y == 0 || !opaqueOk && x == w - 1 || !opaqueOk && y == h - 1) {
                    a = 0;
                }
                image.setRGB(x, y, (a << 24) | (r << 16) | (g << 8) | b);
            }
        }
        File file = out.resolve(name + ".png").toFile();
        ImageIO.write(image, "png", file);
        Files.writeString(out.resolve(name + ".png.mcmeta"), opaqueOk && !name.equals("white")
                ? "{\"texture\":{\"blur\":true}}\n"
                : "{\"texture\":{\"blur\":true,\"clamp\":true}}\n");
    }

    private static final int[] BAYER = {0, 8, 2, 10, 12, 4, 14, 6, 3, 11, 1, 9, 15, 7, 13, 5};

    private static int q(float value, double dither) {
        int i = (int) Math.round(clamp(value) * 255.0 + dither);
        return Math.max(0, Math.min(255, i));
    }

    private static float[] white(double a) {
        return new float[]{1, 1, 1, (float) clamp(a)};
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

    private static final class Perlin {
        private final int px, py;
        private final double[] gx = new double[4096], gy = new double[4096];

        Perlin(long seed, int px, int py) {
            this.px = px;
            this.py = py;
            java.util.Random random = new java.util.Random(seed);
            for (int i = 0; i < gx.length; i++) {
                double a = random.nextDouble() * Math.PI * 2;
                gx[i] = Math.cos(a);
                gy[i] = Math.sin(a);
            }
        }

        private int hash(int x, int y, int period) {
            int h = Math.floorMod(x, px * period) * 73856093 ^ Math.floorMod(y, py * period) * 19349663 ^ period * 83492791;
            h ^= h >>> 13;
            h *= 0x5bd1e995;
            h ^= h >>> 15;
            return Math.floorMod(h, gx.length);
        }

        double noise(double x, double y, int period) {
            int x0 = (int) Math.floor(x), y0 = (int) Math.floor(y);
            double fx = x - x0, fy = y - y0;
            double n00 = dot(x0, y0, fx, fy, period), n10 = dot(x0 + 1, y0, fx - 1, fy, period);
            double n01 = dot(x0, y0 + 1, fx, fy - 1, period), n11 = dot(x0 + 1, y0 + 1, fx - 1, fy - 1, period);
            double ux = fade(fx), uy = fade(fy);
            return lerp(lerp(n00, n10, ux), lerp(n01, n11, ux), uy) * 1.41;
        }

        private double dot(int x, int y, double dx, double dy, int period) {
            int h = hash(x, y, period);
            return gx[h] * dx + gy[h] * dy;
        }

        double fbm(double x, double y, int octaves) {
            double sum = 0, amp = 0.5, norm = 0;
            int period = 1;
            for (int i = 0; i < octaves; i++) {
                sum += amp * noise(x * period, y * period, period);
                norm += amp;
                amp *= 0.5;
                period *= 2;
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
