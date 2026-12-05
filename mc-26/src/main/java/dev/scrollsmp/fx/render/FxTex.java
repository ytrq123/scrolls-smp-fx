package dev.scrollsmp.fx.render;

public record FxTex(String path, boolean repeat, boolean pixel) {
    public FxTex(String path, boolean repeat) {
        this(path, repeat, false);
    }

    public static final FxTex WHITE = new FxTex("fx/white", false);
    public static final FxTex GLOW_SOFT = new FxTex("fx/glow_soft", false);
    public static final FxTex GLOW_CORE = new FxTex("fx/glow_core", false);
    public static final FxTex STREAK = new FxTex("fx/streak", true);
    public static final FxTex STREAK_SOFT = new FxTex("fx/streak_soft", true);
    public static final FxTex BEAM = new FxTex("fx/beam", true);
    public static final FxTex HAZE = new FxTex("fx/haze", true);
    public static final FxTex SMOKE = new FxTex("fx/smoke", false);
    public static final FxTex VIGNETTE = new FxTex("fx/vignette", false);

    public static FxTex of(String path) {
        return new FxTex(path, false);
    }

    public static FxTex pixel(String path) {
        return new FxTex(path, false, true);
    }
}
