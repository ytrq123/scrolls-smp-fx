package dev.scrollsmp.fx.render;

public record FxStyle(FxBlend blend, FxDepth depth, int layer, boolean bloom, float r, float g, float b, float a) {
    public static final FxStyle GLOW = new FxStyle(FxBlend.ADDITIVE, FxDepth.TEST, 0, true, 1, 1, 1, 1);
    public static final FxStyle ALPHA = new FxStyle(FxBlend.ALPHA, FxDepth.TEST, 0, false, 1, 1, 1, 1);
    public static final FxStyle EMISSIVE = new FxStyle(FxBlend.EMISSIVE, FxDepth.TEST, 0, true, 1, 1, 1, 1);

    public FxStyle layer(int newLayer) {
        return new FxStyle(blend, depth, newLayer, bloom, r, g, b, a);
    }

    public FxStyle depth(FxDepth newDepth) {
        return new FxStyle(blend, newDepth, layer, bloom, r, g, b, a);
    }

    public FxStyle bloom(boolean on) {
        return new FxStyle(blend, depth, layer, on, r, g, b, a);
    }

    public FxStyle intensity(float k) {
        return new FxStyle(blend, depth, layer, bloom, r * k, g * k, b * k, a);
    }

    public FxStyle alpha(float na) {
        return new FxStyle(blend, depth, layer, bloom, r, g, b, na);
    }
}
