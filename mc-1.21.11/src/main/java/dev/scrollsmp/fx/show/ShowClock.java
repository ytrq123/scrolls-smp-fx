package dev.scrollsmp.fx.show;

import dev.scrollsmp.fx.proto.FxMessage;
import java.util.Map;

public final class ShowClock implements ShowSource {
    static final int SNAP_TICKS = 40;
    static final double SLEW_PER_TICK = 0.1;
    static final int SYNC_TIMEOUT_TICKS = 20 * 30;
    static final int AFTER_END_TICKS = 100;

    private boolean running;
    private String showId = "";
    private int timelineVersion;
    private Map<String, Integer> phases = Map.of();
    private int tick;
    private double correction;
    private double pending;
    private int quiet;
    private float pagodaBearing;
    private float[] impacts = new float[0];
    private String lastStop = "";

    public void start(FxMessage.ShowStart start) {
        running = true;
        showId = start.showId();
        timelineVersion = start.timelineVersion();
        phases = start.phases();
        tick = start.tick();
        correction = 0.0;
        pending = 0.0;
        quiet = 0;
        pagodaBearing = start.pagodaBearing();
        impacts = new float[0];
        lastStop = "";
    }

    public boolean sync(FxMessage.ShowSync sync) {
        if (!running || !showId.equals(sync.showId())) {
            return false;
        }
        double error = sync.tick() - (tick + correction + pending);
        if (Math.abs(error) > SNAP_TICKS) {
            tick = sync.tick();
            correction = 0.0;
            pending = 0.0;
        } else {
            pending += error;
        }
        pagodaBearing = sync.pagodaBearing();
        quiet = 0;
        return true;
    }

    public boolean impacts(FxMessage.ShowImpacts message) {
        if (!running || !showId.equals(message.showId())) {
            return false;
        }
        impacts = message.bearings().clone();
        return true;
    }

    public boolean stop(FxMessage.ShowStop stop) {
        if (!running || !showId.equals(stop.showId())) {
            return false;
        }
        stop("SHOW_STOP");
        return true;
    }

    public void stop(String reason) {
        if (running) {
            lastStop = reason;
        }
        running = false;
        impacts = new float[0];
    }

    public void tick() {
        if (!running) {
            return;
        }
        tick++;
        if (pending != 0.0) {
            double step = Math.max(-SLEW_PER_TICK, Math.min(SLEW_PER_TICK, pending));
            correction += step;
            pending -= step;
            if (Math.abs(pending) < 1e-6) {
                pending = 0.0;
            }
        }
        if (++quiet > SYNC_TIMEOUT_TICKS) {
            stop("no sync for " + SYNC_TIMEOUT_TICKS + " ticks");
            return;
        }
        Integer end = phases.get("END");
        if (end != null && tick > end + AFTER_END_TICKS) {
            stop("past END");
        }
    }

    @Override
    public double time(float partialTick) {
        if (!running) {
            return -1.0;
        }
        float partial = Math.max(0f, Math.min(1f, partialTick));
        return tick + correction + partial;
    }

    @Override
    public int phase(String key, int fallback) {
        Integer value = phases.get(key);
        return value == null ? fallback : value;
    }

    @Override
    public boolean isRunning() {
        return running;
    }

    @Override
    public String showId() {
        return showId;
    }

    public int timelineVersion() {
        return timelineVersion;
    }

    public Map<String, Integer> phases() {
        return phases;
    }

    @Override
    public float pagodaBearing() {
        return pagodaBearing;
    }

    @Override
    public float[] impacts() {
        return impacts.clone();
    }

    public String lastStop() {
        return lastStop;
    }
}
