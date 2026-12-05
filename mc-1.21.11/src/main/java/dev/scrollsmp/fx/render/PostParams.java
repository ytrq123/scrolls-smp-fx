package dev.scrollsmp.fx.render;

public final class PostParams {
    public float bloom;
    public float sceneBloom;
    public float threshold;
    public float glowThreshold;
    public Grade grade;
    public float flashR, flashG, flashB, flash;
    public float chromatic;
    public float vignette;
    public float punch;
    public double waveX, waveY, waveZ;
    public boolean waveOnScreen;
    public float waveRadius, waveWidth, waveStrength;
    public double zoomX, zoomY, zoomZ;
    public boolean zoomOnScreen;
    public float zoom;
    public float heat;
    public float groundR, groundG, groundB;
    public float exposure;
    public float fovKick;
    public float keepJade;
    public double burstX, burstY, burstZ;
    public float burstRadiusDeg;
    public int burstArgb;
    public float titleGlow, titleSweep;
    public int titleRgb = 0x3DFFA8;
    public float titleCard = Float.NaN, titleFade;
    public boolean titleLocal;

    public PostParams() {
        reset();
    }

    public void reset() {
        bloom = 1f;
        sceneBloom = 0f;
        threshold = 0.82f;
        glowThreshold = 0f;
        grade = Grade.NEUTRAL;
        flashR = flashG = flashB = flash = 0f;
        chromatic = 0f;
        vignette = 0f;
        punch = 0f;
        waveStrength = 0f;
        waveRadius = 0f;
        waveWidth = 0.08f;
        waveOnScreen = false;
        zoom = 0f;
        zoomOnScreen = false;
        heat = 0f;
        groundR = groundG = groundB = 0f;
        exposure = 1f;
        fovKick = 0f;
        keepJade = 0f;
        burstRadiusDeg = 0f;
        burstArgb = 0;
        titleGlow = 0f;
        titleSweep = 0f;
        titleCard = Float.NaN;
        titleFade = 0f;
        titleLocal = false;
    }

    public void titleCard(float seconds, boolean local, float fade) {
        titleCard = seconds;
        titleLocal = local;
        titleFade = fade;
    }

    public void titleGlow(float amount, float sweep, int rgb) {
        if (amount > titleGlow) {
            titleGlow = amount;
            titleSweep = sweep;
            titleRgb = rgb;
        }
    }

    public void zoomBlur(double x, double y, double z, float amount) {
        if (amount > zoom) {
            zoom = amount;
            zoomX = x;
            zoomY = y;
            zoomZ = z;
            zoomOnScreen = false;
        }
    }

    public void heat(float amount) {
        heat = Math.max(heat, amount);
    }

    public void groundLight(int rgb, float amount) {
        if (amount <= 0) {
            return;
        }
        groundR += ((rgb >> 16) & 0xFF) / 255f * amount;
        groundG += ((rgb >> 8) & 0xFF) / 255f * amount;
        groundB += (rgb & 0xFF) / 255f * amount;
    }

    public void exposure(float k) {
        exposure = Math.max(exposure, k);
    }

    public void keepJade(float amount) {
        keepJade = Math.max(keepJade, amount);
    }

    public void fovKick(float amount) {
        fovKick = Math.max(fovKick, amount);
    }

    public void burst(double x, double y, double z, float radiusDeg, int argb) {
        if ((argb >>> 24) > (burstArgb >>> 24)) {
            burstX = x;
            burstY = y;
            burstZ = z;
            burstRadiusDeg = radiusDeg;
            burstArgb = argb;
        }
    }

    public void glowThreshold(float value) {
        glowThreshold = Math.max(glowThreshold, value);
    }

    public void bloom(float strength) {
        bloom = Math.max(bloom, strength);
    }

    public void sceneBloom(float amount, float threshold) {
        if (amount > sceneBloom) {
            sceneBloom = amount;
            this.threshold = threshold;
        }
    }

    public void grade(Grade target, float weight) {
        grade = Grade.lerp(grade, target, weight);
    }

    public void flash(int rgb, float amount) {
        if (amount <= 0) {
            return;
        }
        amount = Math.min(1f, amount);
        float r = ((rgb >> 16) & 0xFF) / 255f * amount, g = ((rgb >> 8) & 0xFF) / 255f * amount,
                b = (rgb & 0xFF) / 255f * amount;
        float cr = 1 - (1 - flashR * flash) * (1 - r);
        float cg = 1 - (1 - flashG * flash) * (1 - g);
        float cb = 1 - (1 - flashB * flash) * (1 - b);
        float m = Math.max(cr, Math.max(cg, cb));
        flash = m;
        if (m > 0) {
            flashR = cr / m;
            flashG = cg / m;
            flashB = cb / m;
        }
    }

    public void chromatic(float amount) {
        chromatic = Math.max(chromatic, amount);
    }

    public void vignette(float amount) {
        vignette = Math.max(vignette, amount);
    }

    public void punch(float amount) {
        punch = Math.max(punch, amount);
    }

    public void shockwave(double x, double y, double z, float radius, float width, float strength) {
        if (Math.abs(strength) > Math.abs(waveStrength)) {
            waveX = x;
            waveY = y;
            waveZ = z;
            waveOnScreen = false;
            waveRadius = radius;
            waveWidth = width;
            waveStrength = strength;
        }
    }
}
