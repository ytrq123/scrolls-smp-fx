package dev.scrollsmp.fx.render;

import java.util.Arrays;

public final class CameraShake {
    static final float MAX_YAW = 2.4f, MAX_PITCH = 2.0f, MAX_ROLL = 3.0f, MAX_OFFSET = 0.035f;

    private float trauma;
    private float decayPerSecond = 0.85f;
    private double time;

    public void add(float amount, float decayPerSecond) {
        trauma = Math.min(1f, trauma + Math.max(0f, amount));
        this.decayPerSecond = Math.max(0.1f, decayPerSecond);
    }

    public void add(float amount) {
        add(amount, 0.85f);
    }

    public float trauma() {
        return trauma;
    }

    public void clear() {
        trauma = 0;
    }

    public void update(double dt) {
        dt = Math.max(0, Math.min(0.1, dt));
        time += dt;
        trauma = Math.max(0f, trauma - (float) (decayPerSecond * dt));
    }

    public void sample(float scale, float[] out) {
        float s = trauma * trauma * scale;
        if (s <= 0) {
            Arrays.fill(out, 0f);
            return;
        }
        double f = 7.0 + 11.0 * trauma;
        double t = time * f;
        out[0] = s * MAX_YAW * fbm(t, 11);
        out[1] = s * MAX_PITCH * fbm(t, 23);
        out[2] = s * MAX_ROLL * fbm(t * 0.8, 37);
        out[3] = s * MAX_OFFSET * fbm(t, 41);
        out[4] = s * MAX_OFFSET * fbm(t, 53);
        out[5] = s * MAX_OFFSET * 0.5f * fbm(t, 67);
    }

    private static float fbm(double t, int seed) {
        return (float) (noise(t, seed) * 0.7 + noise(t * 2.1, seed + 101) * 0.3) * 1.4f;
    }

    static double noise(double x, int seed) {
        long i = (long) Math.floor(x);
        double f = x - i;
        double g0 = grad(i, seed), g1 = grad(i + 1, seed);
        double u = f * f * f * (f * (f * 6 - 15) + 10);
        return (g0 * f) * (1 - u) + (g1 * (f - 1)) * u;
    }

    private static double grad(long i, int seed) {
        long h = i * 0x9E3779B97F4A7C15L + seed * 0xC2B2AE3D27D4EB4FL;
        h ^= h >>> 31;
        h *= 0xBF58476D1CE4E5B9L;
        h ^= h >>> 29;
        return ((h >>> 11) * 0x1.0p-53) * 2.0 - 1.0;
    }
}
