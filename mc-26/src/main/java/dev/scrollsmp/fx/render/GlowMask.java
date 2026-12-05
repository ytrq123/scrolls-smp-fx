package dev.scrollsmp.fx.render;

public final class GlowMask {
    public static final String SUFFIX = "_glowmask";

    private GlowMask() {
    }

    public static float weight(int r, int g, int b) {
        float rf = r / 255f, gf = g / 255f, bf = b / 255f;
        float max = Math.max(rf, Math.max(gf, bf)), min = Math.min(rf, Math.min(gf, bf));
        if (max <= 0f) {
            return 0f;
        }
        float sat = (max - min) / max;
        if (sat < 0.2f) {
            return smooth(0.92f, 0.99f, rf);
        }
        if (gf >= rf && gf >= bf) {
            return smooth(0.45f, 0.9f, gf);
        }
        return smooth(0.72f, 0.98f, rf) * smooth(0.35f, 0.6f, sat);
    }

    public static int mask(int argb) {
        int a = argb >>> 24;
        int r = (argb >> 16) & 0xFF, g = (argb >> 8) & 0xFF, b = argb & 0xFF;
        float w = weight(r, g, b) * a / 255f;
        return (Math.round(w * 255f) << 24) | (r << 16) | (g << 8) | b;
    }

    private static float smooth(float lo, float hi, float x) {
        float t = Math.max(0f, Math.min(1f, (x - lo) / (hi - lo)));
        return t * t * (3f - 2f * t);
    }
}
