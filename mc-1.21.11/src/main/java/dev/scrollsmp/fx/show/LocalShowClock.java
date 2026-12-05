package dev.scrollsmp.fx.show;

import java.util.Map;

public final class LocalShowClock implements ShowSource {
    private final String showId;
    private final Map<String, Integer> phases;
    private final float pagoda;
    private final float[] impacts;
    private boolean running;
    private boolean held;
    private int tick;

    public LocalShowClock(String showId, Map<String, Integer> phases, float pagoda, float[] impacts, int from) {
        this.showId = showId;
        this.phases = phases;
        this.pagoda = pagoda;
        this.impacts = impacts.clone();
        this.tick = Math.max(0, from);
        this.running = true;
    }

    public void tick() {
        if (!running || held) {
            return;
        }
        tick++;
        Integer end = phases.get("END");
        if (end != null && tick > end + 20) {
            running = false;
        }
    }

    public void stop() {
        running = false;
    }

    public void hold(boolean hold) {
        held = hold;
    }

    public void seek(int to) {
        tick = Math.max(0, to);
    }

    public int now() {
        return tick;
    }

    @Override
    public boolean isRunning() {
        return running;
    }

    @Override
    public String showId() {
        return showId;
    }

    @Override
    public double time(float partialTick) {
        if (!running) {
            return -1.0;
        }
        return tick + (held ? 0f : Math.max(0f, Math.min(1f, partialTick)));
    }

    @Override
    public int phase(String key, int fallback) {
        Integer value = phases.get(key);
        return value == null ? fallback : value;
    }

    @Override
    public float pagodaBearing() {
        return pagoda;
    }

    @Override
    public float[] impacts() {
        Integer shatter = phases.get("SHATTER");
        return shatter != null && tick >= shatter ? impacts.clone() : new float[0];
    }
}
