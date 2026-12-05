package dev.scrollsmp.fx.render;

@FunctionalInterface
public interface FxEffect {
    boolean frame(FxFrame frame);

    default void stopped() {
    }
}
