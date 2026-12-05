package dev.scrollsmp.fx.mc;

import dev.scrollsmp.fx.FxCore;
import dev.scrollsmp.fx.mc.render.FxRender;
import dev.scrollsmp.fx.mc.render.FxTextures;
import dev.scrollsmp.fx.render.FxTex;
import dev.scrollsmp.fx.shattering.Phases;
import dev.scrollsmp.fx.shattering.ShatteringShow;
import dev.scrollsmp.fx.show.LocalShowClock;
import dev.scrollsmp.fx.show.ShowClock;
import dev.scrollsmp.fx.show.ShowSource;
import java.util.ArrayDeque;
import java.util.Deque;

public final class FxShows {
    private static final float[] TEST_IMPACTS = {215f, 85f, 318f};
    private static LocalShowClock local;
    private static final Deque<FxTex> PRELOAD = new ArrayDeque<>();

    private FxShows() {
    }

    static void tick(FxCore core) {
        if (!FxRender.available()) {
            local = null;
            PRELOAD.clear();
            return;
        }
        try {
            update(core);
        } catch (RuntimeException | LinkageError e) {
            FxRender.fail(e);
        }
    }

    private static void update(FxCore core) {
        if (local != null) {
            local.tick();
            if (!local.isRunning()) {
                local = null;
            }
        }
        ShowSource source = null;
        if (FxRender.config().enabled) {
            ShowClock server = core.clock();
            if (local != null) {
                source = local;
            } else if (server.isRunning() && Phases.SHOW_ID.equals(server.showId())
                    && server.timelineVersion() == Phases.TIMELINE) {
                source = server;
            }
        }
        ShatteringShow active = FxRender.effects().find(ShatteringShow.class);
        if (source != null && (active == null || active.source() != source || active.fading())) {
            if (active != null) {
                FxRender.effects().remove(active);
            }
            FxRender.effects().add(new ShatteringShow(source));
            PRELOAD.clear();
            PRELOAD.addAll(ShatteringShow.textures());
        }
        for (int i = 0; i < 2 && !PRELOAD.isEmpty(); i++) {
            try {
                FxTextures.view(PRELOAD.poll());
            } catch (RuntimeException failed) {
                FxCore.LOG.warn("Scrolls SMP FX: preloading a show texture failed: {}", failed.toString());
            }
        }
    }

    public static boolean startLocal(int from) {
        if (!FxRender.config().enabled) {
            return false;
        }
        local = new LocalShowClock(Phases.SHOW_ID, Phases.defaults(), 0f, TEST_IMPACTS, from);
        return true;
    }

    public static void stopLocal() {
        if (local != null) {
            local.stop();
        }
    }

    public static LocalShowClock local() {
        return local;
    }
}
