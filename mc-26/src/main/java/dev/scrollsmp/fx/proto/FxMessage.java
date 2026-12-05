package dev.scrollsmp.fx.proto;

import java.util.Map;

public sealed interface FxMessage {
    record HelloRequest() implements FxMessage {
    }

    record ShowStart(String showId, int tick, int timelineVersion, float pagodaBearing,
                     Map<String, Integer> phases) implements FxMessage {
    }

    record ShowSync(String showId, int tick, float pagodaBearing) implements FxMessage {
    }

    record ShowStop(String showId) implements FxMessage {
    }

    record ShowImpacts(String showId, float[] bearings) implements FxMessage {
    }

    record Effect(String id, float[] floats, int[] ints) implements FxMessage {
    }

    record Unknown(int type) implements FxMessage {
    }

    record Unsupported(int protocol) implements FxMessage {
    }
}
