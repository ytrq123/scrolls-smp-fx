package dev.scrollsmp.fx.render;

import java.util.ArrayList;
import java.util.List;

public final class FxEffects {
    private final List<FxEffect> running = new ArrayList<>();
    private final List<FxEffect> added = new ArrayList<>();

    public void add(FxEffect effect) {
        added.add(effect);
    }

    public boolean remove(FxEffect effect) {
        boolean was = running.remove(effect) | added.remove(effect);
        if (was) {
            effect.stopped();
        }
        return was;
    }

    public void clear() {
        for (FxEffect effect : running) {
            effect.stopped();
        }
        running.clear();
        added.clear();
    }

    public boolean isEmpty() {
        return running.isEmpty() && added.isEmpty();
    }

    public <T extends FxEffect> T find(Class<T> type) {
        for (FxEffect effect : running) {
            if (type.isInstance(effect)) {
                return type.cast(effect);
            }
        }
        for (FxEffect effect : added) {
            if (type.isInstance(effect)) {
                return type.cast(effect);
            }
        }
        return null;
    }

    public void frame(FxFrame frame) {
        running.addAll(added);
        added.clear();
        for (int i = 0; i < running.size(); i++) {
            FxEffect effect = running.get(i);
            if (!effect.frame(frame)) {
                running.remove(i--);
                effect.stopped();
            }
        }
    }
}
