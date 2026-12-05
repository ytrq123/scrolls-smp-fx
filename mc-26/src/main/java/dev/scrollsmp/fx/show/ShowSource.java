package dev.scrollsmp.fx.show;

public interface ShowSource {
    boolean isRunning();

    String showId();

    double time(float partialTick);

    int phase(String key, int fallback);

    float pagodaBearing();

    float[] impacts();
}
