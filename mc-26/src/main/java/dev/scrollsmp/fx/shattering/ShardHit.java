package dev.scrollsmp.fx.shattering;

import dev.scrollsmp.fx.render.FxEffect;
import dev.scrollsmp.fx.render.FxEntity;
import dev.scrollsmp.fx.render.FxFrame;
import dev.scrollsmp.fx.render.FxStyle;
import dev.scrollsmp.fx.render.FxTex;
import dev.scrollsmp.fx.render.FxWorldQuery;

public final class ShardHit implements FxEffect {
    static final int JADE = 0x3DFFA8, PALE = 0xCFFFEA;
    private static final double LIFE = 1.8;
    private double age = -1;
    private double x, y, z;
    private boolean placed;
    private final Crystals crystals = new Crystals();
    private final Stage stage = new Stage();

    @Override
    public boolean frame(FxFrame f) {
        if (age < 0) {
            age = 0;
            f.shake().add(0.85f, 0.95f);
        } else {
            age += Math.max(0, Math.min(0.1, f.dt()));
        }
        if (age > LIFE) {
            return false;
        }
        if (!placed) {
            placed = true;
            FxWorldQuery w = f.world();
            FxEntity me = new FxEntity();
            if (w != null && w.entity(w.localPlayerId(), me)) {
                x = me.x;
                y = me.y;
                z = me.z;
                double ground = w.groundY(x, z);
                if (ground <= y + 0.01 && y - ground < 6) {
                    y = ground;
                }
            } else {
                x = f.camX();
                y = f.camY() - 1.62;
                z = f.camZ();
            }
        }
        double k = Math.exp(-age * 5.5);
        f.post().flash(0xE8FFF2, (float) (0.62 * k));
        f.post().chromatic((float) (1.5 * Math.exp(-age * 3.2)));
        f.post().fovKick((float) (0.05 * Math.exp(-age * 6)));
        f.post().exposure((float) (1 + 0.5 * k));
        f.post().heat((float) (0.55 * Math.exp(-age * 2.2)));
        f.post().vignette((float) (0.35 * Math.exp(-age * 1.5)));
        f.post().bloom(1.6f);
        var d = f.draw();
        for (int i = 0; i < 2; i++) {
            double t = age - i * 0.06;
            if (t <= 0 || t > 0.9) {
                continue;
            }
            double r = (i == 0 ? 7.5 : 4.5) * (1 - Math.pow(1 - t / 0.9, 2.2)) + 0.3;
            double fade = (1 - Stage.smooth(t / 0.9)) * Math.min(1, t * 20);
            d.quad(ImpactPart.RING, x, y + 0.08 + 0.02 * i, z, (float) r, 0, 0, 0, 0, (float) r,
                    Stage.argb(i == 0 ? JADE : PALE, (i == 0 ? 0.85 : 0.6) * fade), FxStyle.GLOW.layer(30).intensity(1.5f));
        }
        double glow = Math.exp(-age * 4);
        d.billboard(FxTex.GLOW_SOFT, x, y + 0.6, z, (float) (3.2 + 2 * age), (float) (2.2 + age), 0,
                Stage.argb(JADE, 0.5 * glow), FxStyle.GLOW.layer(30));
        d.billboard(FxTex.GLOW_CORE, x, y + 0.3, z, 1.4f, 0.9f, 0, Stage.argb(PALE, 0.9 * glow), FxStyle.GLOW.layer(30).intensity(1.6f));
        for (int i = 0; i < 16; i++) {
            double h1 = Stage.hash(i * 7 + 61), h2 = Stage.hash(i * 7 + 62), h3 = Stage.hash(i * 7 + 63);
            double th = h1 * Math.PI * 2;
            double t = age - 0.03 * h3;
            if (t <= 0) {
                continue;
            }
            double out = (2.5 + 3.5 * h2) * (1 - Math.exp(-t * 3.2));
            double up = 0.3 + (0.6 + 1.2 * h3) * (1 - Math.exp(-t * 2));
            double size = 0.7 + 1.6 * t + 0.6 * h2;
            double fade = Math.min(1, t * 12) * (1 - Stage.smooth(t / (1.2 + 0.5 * h1)));
            d.billboard(FxTex.SMOKE, x + Math.cos(th) * out, y + up, z + Math.sin(th) * out, (float) size, (float) size,
                    (float) (h2 * 6 + t), Stage.argb(h3 > 0.5 ? 0x4E4A45 : 0x3A3936, 0.55 * fade), FxStyle.ALPHA.layer(31));
        }
        stage.camX = f.camX();
        stage.camY = f.camY();
        stage.camZ = f.camZ();
        stage.d = d;
        crystals.lx = 0;
        crystals.ly = 1;
        crystals.lz = 0;
        crystals.flash = 0.4 * k;
        for (int i = 0; i < 12; i++) {
            double h1 = Stage.hash(i * 5 + 81), h2 = Stage.hash(i * 5 + 82), h3 = Stage.hash(i * 5 + 83);
            double th = h1 * Math.PI * 2, sp = 4 + 6 * h2, vy = 4 + 5 * h3;
            double t = age;
            double px = x + Math.cos(th) * sp * t, pz = z + Math.sin(th) * sp * t, py = y + 0.3 + vy * t - 9 * t * t;
            if (py < y - 0.2) {
                continue;
            }
            double fade = 1 - Stage.smooth(t / 1.2);
            crystals.add(stage, px, py, pz, Math.cos(th) * sp, vy - 18 * t, Math.sin(th) * sp, 0.35 + 0.3 * h2,
                    0.07 + 0.04 * h3, t * 6 + h1 * 6, h1 + i, 0.9, fade);
        }
        crystals.flush(stage, 32);
        return true;
    }
}
