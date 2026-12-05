package dev.scrollsmp.fx.render;

public enum FxBlend {
    ADDITIVE,
    ALPHA,
    EMISSIVE,
    FIRE,
    SMOKE;

    public boolean light() {
        return this == ADDITIVE || this == FIRE;
    }

    public boolean covers() {
        return this == ALPHA || this == SMOKE;
    }

    public boolean ghost() {
        return this == FIRE || this == SMOKE;
    }
}
