package dev.scrollsmp.fx.render;

public record Grade(float exposure, float liftR, float liftG, float liftB, float gammaR, float gammaG, float gammaB,
                    float gainR, float gainG, float gainB, float saturation, float contrast, float tintR, float tintG,
                    float tintB, float tintAmount) {
    public static final Grade NEUTRAL = new Grade(1, 0, 0, 0, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 1, 0);

    public boolean isNeutral() {
        return equals(NEUTRAL);
    }

    public static Grade lerp(Grade a, Grade b, float t) {
        t = t < 0 ? 0 : t > 1 ? 1 : t;
        return new Grade(l(a.exposure, b.exposure, t), l(a.liftR, b.liftR, t), l(a.liftG, b.liftG, t),
                l(a.liftB, b.liftB, t), l(a.gammaR, b.gammaR, t), l(a.gammaG, b.gammaG, t), l(a.gammaB, b.gammaB, t),
                l(a.gainR, b.gainR, t), l(a.gainG, b.gainG, t), l(a.gainB, b.gainB, t),
                l(a.saturation, b.saturation, t), l(a.contrast, b.contrast, t), l(a.tintR, b.tintR, t),
                l(a.tintG, b.tintG, t), l(a.tintB, b.tintB, t), l(a.tintAmount, b.tintAmount, t));
    }

    private static float l(float a, float b, float t) {
        return a + (b - a) * t;
    }
}
