package dev.scrollsmp.fx.render;

public interface FxWorldQuery {
    double groundY(double x, double z);

    default boolean entity(int id, FxEntity out) {
        return false;
    }

    default int localPlayerId() {
        return -1;
    }
}
