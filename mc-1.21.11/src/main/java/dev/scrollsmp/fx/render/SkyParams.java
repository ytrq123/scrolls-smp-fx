package dev.scrollsmp.fx.render;

public final class SkyParams {
    public float fogR, fogG, fogB, fogAmount;

    public void reset() {
        fogAmount = 0;
    }

    public void fog(int rgb, float amount) {
        if (amount > fogAmount) {
            fogR = ((rgb >> 16) & 0xFF) / 255f;
            fogG = ((rgb >> 8) & 0xFF) / 255f;
            fogB = (rgb & 0xFF) / 255f;
            fogAmount = Math.min(1f, amount);
        }
    }
}
