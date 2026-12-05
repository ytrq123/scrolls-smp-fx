package dev.scrollsmp.fx.shattering;

import dev.scrollsmp.fx.show.ShowSource;
import java.util.LinkedHashMap;
import java.util.Map;

public final class Phases {
    public static final String SHOW_ID = "shattering";
    public static final int TIMELINE = 1;

    public int fall = 60;
    public int vortexFrom = 60, vortexIn = 180, riseFrom = 240, rise = 360, eyes = 600, searchFrom = 680, lock = 840;
    public int drawFrom = 1040, draw = 160, raiseFrom = 1200, raise = 240, chargeFrom = 1440, strike = 1500;
    public int freeze = 1650, shatter = 1670, cometFrom = 34, comet = 220, cometGap = 12, impactDelay = 6;
    public int dissolve = 1790, giantGone = 1820, title = 1994, pillar = 1200, dayFrom = 3154;
    public int liftFrom = 3154, lift = 200, end = 3374;
    public int boom = 26;

    public void read(ShowSource s) {
        fall = s.phase("FALL", fall);
        vortexFrom = s.phase("VORTEX_FROM", vortexFrom);
        vortexIn = s.phase("VORTEX_IN", vortexIn);
        riseFrom = s.phase("RISE_FROM", riseFrom);
        rise = s.phase("RISE", rise);
        eyes = s.phase("EYES", riseFrom + rise);
        searchFrom = s.phase("SEARCH_FROM", eyes + 80);
        lock = s.phase("LOCK", searchFrom + 160);
        drawFrom = s.phase("DRAW_FROM", drawFrom);
        draw = s.phase("DRAW", draw);
        raiseFrom = s.phase("RAISE_FROM", raiseFrom);
        raise = s.phase("RAISE", raise);
        chargeFrom = s.phase("CHARGE_FROM", raiseFrom + raise);
        strike = s.phase("STRIKE", strike);
        freeze = s.phase("FREEZE", freeze);
        shatter = s.phase("SHATTER", shatter);
        cometFrom = s.phase("COMET_FROM", cometFrom);
        comet = s.phase("COMET", comet);
        cometGap = s.phase("COMET_GAP", cometGap);
        impactDelay = s.phase("IMPACT_DELAY", impactDelay);
        dissolve = s.phase("DISSOLVE", dissolve);
        giantGone = s.phase("GIANT_GONE", giantGone);
        title = s.phase("TITLE", title);
        pillar = s.phase("PILLAR", pillar);
        dayFrom = s.phase("DAY_FROM", dayFrom);
        liftFrom = s.phase("LIFT_FROM", dayFrom);
        lift = s.phase("LIFT", lift);
        end = s.phase("END", end);
        boom = s.phase("BOOM_DELAY", boom);
    }

    public int launch(int k) {
        return shatter + cometFrom + k * cometGap;
    }

    public int landed(int k) {
        return launch(k) + comet + impactDelay;
    }

    public static Map<String, Integer> defaults() {
        Phases p = new Phases();
        Map<String, Integer> all = new LinkedHashMap<>();
        all.put("FALL", p.fall);
        all.put("VORTEX_FROM", p.vortexFrom);
        all.put("VORTEX_IN", p.vortexIn);
        all.put("RISE_FROM", p.riseFrom);
        all.put("RISE", p.rise);
        all.put("EYES", p.eyes);
        all.put("SEARCH_FROM", p.searchFrom);
        all.put("LOCK", p.lock);
        all.put("DRAW_FROM", p.drawFrom);
        all.put("DRAW", p.draw);
        all.put("RAISE_FROM", p.raiseFrom);
        all.put("RAISE", p.raise);
        all.put("CHARGE_FROM", p.chargeFrom);
        all.put("STRIKE", p.strike);
        all.put("FREEZE", p.freeze);
        all.put("SHATTER", p.shatter);
        all.put("COMET_FROM", p.cometFrom);
        all.put("COMET", p.comet);
        all.put("COMET_GAP", p.cometGap);
        all.put("IMPACT_DELAY", p.impactDelay);
        all.put("DISSOLVE", p.dissolve);
        all.put("GIANT_GONE", p.giantGone);
        all.put("TITLE", p.title);
        all.put("PILLAR", p.pillar);
        all.put("DAY_FROM", p.dayFrom);
        all.put("LIFT_FROM", p.liftFrom);
        all.put("LIFT", p.lift);
        all.put("END", p.end);
        all.put("BOOM_DELAY", p.boom);
        return all;
    }
}
