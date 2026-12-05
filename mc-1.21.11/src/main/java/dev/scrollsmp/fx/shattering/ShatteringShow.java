package dev.scrollsmp.fx.shattering;

import dev.scrollsmp.fx.render.FxEffect;
import dev.scrollsmp.fx.render.FxFrame;
import dev.scrollsmp.fx.render.FxTex;
import dev.scrollsmp.fx.render.Grade;
import dev.scrollsmp.fx.show.ShowSource;
import java.util.List;

public final class ShatteringShow implements FxEffect {
    static final int JADE = 0x3DFFA8, PALE = 0xCFFFEA, WHITE = 0xF4FFFA;
    public static final FxTex TITLE = FxTex.of("show/shattering_title");
    static final Grade FREEZE = new Grade(0.86f, 0.01f, 0.012f, 0.014f, 1f, 1f, 1f, 1f, 1f, 1f, 0.08f, 1.28f, 1f, 1f, 1f, 0f);
    static final Grade NIGHT = new Grade(0.97f, -0.014f, -0.014f, -0.012f, 0.93f, 0.93f, 0.93f, 1.06f, 1.06f, 1.06f,
            1.02f, 1.16f, 1f, 1f, 1f, 0f);

    private static BlockyGiant model;
    private static GiantMesh mesh;
    private static boolean modelTried;

    private final ShowSource source;
    private final Stage s = new Stage();
    private final GiantPart giant;
    private final ClimaxPart climax = new ClimaxPart();
    private final ImpactPart impacts = new ImpactPart();
    private double lastT = Double.NaN;
    private float fade = 1f;

    public ShatteringShow(ShowSource source) {
        this.source = source;
        if (!modelTried) {
            modelTried = true;
            model = BlockyGiant.load();
            mesh = GiantMesh.load(model);
        } else if (mesh == null && GiantMesh.present()) {
            mesh = GiantMesh.load(model);
        }
        giant = model == null ? null : new GiantPart(model, mesh);
    }

    public ShowSource source() {
        return source;
    }

    public boolean fading() {
        return !source.isRunning();
    }

    public static List<FxTex> textures() {
        List<FxTex> all = new java.util.ArrayList<>(List.of(ClimaxPart.SHARDS, ClimaxPart.STAR,
                ClimaxPart.SHOCK, ImpactPart.ENERGY, ImpactPart.ROCKS,
                ImpactPart.BAND, ImpactPart.FOOT, FxTex.SMOKE, FxTex.GLOW_SOFT, FxTex.GLOW_CORE, FxTex.STREAK, FxTex.STREAK_SOFT,
                FxTex.BEAM, FxTex.HAZE, FxTex.WHITE));
        all.addAll(GiantPart.textures());
        all.addAll(GiantPart.textures(mesh));
        all.add(TITLE);
        return all;
    }

    @Override
    public boolean frame(FxFrame f) {
        double t;
        if (source.isRunning()) {
            s.p.read(source);
            t = source.time(f.partialTick());
            fade = Math.min(1f, fade + f.dt() / 0.5f);
        } else {
            if (Double.isNaN(lastT)) {
                return false;
            }
            t = lastT;
            fade -= f.dt() / 1.5f;
            if (fade <= 0f) {
                return false;
            }
        }
        if (t < 0) {
            return false;
        }
        Phases p = s.p;
        double at = t < p.freeze ? t : t < p.shatter ? p.freeze : t - (p.shatter - p.freeze);
        s.master = fade;
        s.begin(f, t, at, source.pagodaBearing());
        float[] bearings = source.impacts();
        double strike = 0, shatter = 0;
        if (giant != null) {
            giant.draw(s);
            strike = climax.strike(s, giant);
            giant.flash = strike;
            shatter = climax.shatter(s, giant);
            giant.white = s.t >= p.shatter && s.t < p.shatter + 30 ? Math.exp(-(s.t - p.shatter) / 6.0) : 0;
            climax.comets(s, giant, bearings);
        }
        impacts.draw(s, climax, bearings);
        post(f, strike, shatter);
        lastT = t;
        return true;
    }

    private void post(FxFrame f, double strike, double shatter) {
        Phases p = s.p;
        double t = s.t;
        double night = s.in(0, p.fall) * s.out(p.liftFrom, p.lift) * s.master;
        if (night <= 0.002 && t > p.liftFrom) {
            return;
        }
        f.sky().fog(0x040607, (float) (0.85 * night));
        f.post().bloom((float) (1.3 + 0.2 * strike + 1.2 * shatter));
        f.post().glowThreshold((float) (0.085 * night));
        if (shatter > 0.01) {
            f.post().sceneBloom((float) (0.3 * shatter), 0.9f);
        }
        f.post().grade(NIGHT, (float) (0.9 * night));
        f.post().vignette((float) (0.36 * night));
        double pool = giant != null ? giant.poolLevel(s) : 0;
        f.post().groundLight(JADE, (float) (0.035 * pool * night));
        double charge = t >= p.chargeFrom && t < p.freeze ? Stage.clamp01((t - p.chargeFrom) / (p.strike - p.chargeFrom)) : 0;
        if (charge > 0) {
            f.post().vignette((float) (0.3 + 0.2 * charge));
            f.post().groundLight(JADE, (float) (0.08 * charge));
        }
        if (strike > 0) {
            double hits = ClimaxPart.struck(t - p.strike);
            f.post().flash(0xCFFFEA, (float) ((0.06 + 0.05 * hits) * strike));
            f.post().chromatic((float) (0.4 * strike));
            f.post().groundLight(0xA8FFD8, (float) ((0.45 + 0.3 * hits) * strike));
            f.post().exposure((float) (1 + (0.1 + 0.1 * hits) * strike));
            f.post().fovKick((float) (0.02 * strike));
        }
        double roarAge = (t - (p.eyes + 4)) / 20.0;
        if (giant != null && roarAge >= 0 && roarAge < 1.0) {
            double[] m = giant.mouth;
            f.post().shockwave(m[0], m[1], m[2], (float) (0.02 + 0.5 * roarAge), 0.09f, (float) (0.035 * (1 - roarAge)));
            f.post().fovKick((float) (0.03 * Math.exp(-roarAge * 4)));
        }
        if (giant != null && giant.drawFlash > 0) {
            f.post().bloom((float) (1.25 + 0.9 * giant.drawFlash));
            f.post().fovKick((float) (0.035 * giant.drawFlash));
            f.post().groundLight(JADE, (float) (0.12 * giant.drawFlash));
        }
        if (t >= p.freeze && t < p.shatter + 4) {
            double k = Stage.smooth((t - p.freeze) / 4.0) * (1 - Stage.smooth((t - p.shatter) / 4.0));
            f.post().grade(FREEZE, (float) k);
            f.post().keepJade((float) k);
            f.post().vignette((float) (0.55 * k));
            f.post().fovKick((float) (0.045 * Stage.smooth((t - p.freeze) / (p.shatter - p.freeze)) * k));
        }
        double age = (t - p.shatter) / 20.0;
        if (age >= 0 && age < 6) {
            double white = age < 0.09 ? 1 : 0.85 * Math.exp(-(age - 0.09) * 13);
            f.post().flash(0xFFF4D8, (float) white);
            f.post().exposure((float) (1 + 2.6 * Math.exp(-age * 2.4)));
            f.post().bloom((float) (1.25 + 2.4 * Math.exp(-age * 1.4)));
            f.post().sceneBloom((float) (0.75 * Math.exp(-age * 1.2)), 0.62f);
            f.post().chromatic((float) (1.8 * Math.exp(-age * 1.6)));
            f.post().fovKick((float) (0.09 * Math.exp(-age * 4.5) * Stage.smooth(age / 0.05)));
            f.post().vignette((float) (0.5 * Math.exp(-age)));
            f.post().groundLight(0xFFF0D0, (float) (1.1 * Math.exp(-age * 2.2)));
            f.post().groundLight(JADE, (float) (0.3 * Math.exp(-age * 0.7)));
            if (giant != null && giant.hasBreak) {
                double[] at = giant.breakAt;
                f.post().zoomBlur(at[0], at[1], at[2], (float) (Math.exp(-age * 3.2) * Stage.smooth(age / 0.04)));
                double share = ClimaxPart.waveShare(age);
                if (share < 0.995) {
                    double radius = Math.tan(Math.asin(Math.min(0.995, share))) * 0.714;
                    f.post().shockwave(at[0], at[1], at[2], (float) (0.04 + radius), (float) (0.1 + 0.12 * share),
                            (float) (0.055 * (1 - share * share * 0.6)));
                }
                f.post().burst(at[0], at[1], at[2], (float) (35 + 25 * Stage.smooth(age / 0.5)),
                        Stage.argb(0xCFFFEA, Math.min(1, 0.9 * Math.exp(-age * 1.1))));
            }
            double since = age - ClimaxPart.WAVE_REACH;
            if (since > -0.1) {
                double pass = Math.exp(-Math.max(0, since) * 1.4) * Stage.smooth((since + 0.1) / 0.15);
                f.post().heat((float) pass);
                f.post().groundLight(0xCFFFEA, (float) (0.4 * pass));
                f.post().flash(0x9FFFE0, (float) (0.12 * pass * Math.exp(-Math.max(0, since) * 4)));
                f.post().fovKick((float) (0.03 * pass * Math.exp(-Math.max(0, since) * 3)));
            }
        }
        if (impacts.hit > 0) {
            f.post().flash(0xC8FFEA, (float) (0.3 * impacts.hit));
            f.post().groundLight(PALE, (float) (0.3 * impacts.hit));
            f.post().groundLight(JADE, (float) (0.35 * impacts.hit));
            f.post().exposure((float) (1 + 0.3 * impacts.hit));
        }
        if (impacts.wave > 0.003) {
            f.post().heat((float) impacts.wave);
            f.post().groundLight(PALE, (float) (0.4 * impacts.wave));
            f.post().flash(0xBFFFE6, (float) (0.1 * impacts.wave));
            f.post().chromatic((float) (0.45 * impacts.wave));
            f.post().fovKick((float) (0.025 * impacts.wave));
        }
        if (t >= p.title - 2 && t < p.title + 200) {
            f.post().titleCard((float) ((t - p.title) / 20.0), source instanceof dev.scrollsmp.fx.show.LocalShowClock,
                    s.master);
        }
        if (!Double.isNaN(lastT) && t > lastT && t - lastT < 40) {
            crossed(f, p.eyes + 4, 0.45f, 0.9f);
            if (model != null) {
                crossed(f, p.drawFrom + p.draw * model.drawFree, 0.3f, 1.2f);
            }
            for (int i = 0; i < ClimaxPart.STROKES.length; i++) {
                crossed(f, p.strike + ClimaxPart.STROKES[i], 0.36f + 0.035f * i, 1.4f);
            }
            crossed(f, p.strike + ClimaxPart.ALL_AT, 0.85f, 0.9f);
            crossed(f, p.shatter, 1.0f, 0.62f);
            crossed(f, p.shatter + ClimaxPart.WAVE_REACH * 20, 0.7f, 0.9f);
            for (int k = 0; k < 3; k++) {
                crossed(f, p.launch(k) + p.comet * 0.5, 0.42f, 0.9f);
                crossed(f, p.landed(k), 0.3f, 0.9f);
                crossed(f, p.landed(k) + p.boom, 0.62f, 0.75f);
            }
        }
    }

    private void crossed(FxFrame f, double at, float trauma, float decay) {
        if (lastT < at && s.t >= at) {
            f.shake().add(trauma, decay);
        }
    }
}
