package dev.scrollsmp.fx;

import dev.scrollsmp.fx.config.FxConfig;
import dev.scrollsmp.fx.proto.FxCodec;
import dev.scrollsmp.fx.proto.FxFormatException;
import dev.scrollsmp.fx.proto.FxMessage;
import dev.scrollsmp.fx.proto.FxProtocol;
import dev.scrollsmp.fx.show.ShowClock;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class FxCore {
    public static final String MOD_ID = "scrollsfx";
    public static final Logger LOG = LoggerFactory.getLogger(MOD_ID);

    private final FxConfig config;
    private final ShowClock clock = new ShowClock();
    private Runnable helloRequested = () -> { };
    private final Map<String, Consumer<FxMessage.Effect>> routes = new LinkedHashMap<>();
    private boolean warnedFormat;
    private boolean warnedProtocol;
    private boolean warnedUnknown;

    public FxCore(FxConfig config) {
        this.config = config;
    }

    public FxConfig config() {
        return config;
    }

    public ShowClock clock() {
        return clock;
    }

    public void onHelloRequested(Runnable action) {
        this.helloRequested = action;
    }

    public void route(String prefix, Consumer<FxMessage.Effect> handler) {
        routes.put(prefix, handler);
    }

    public void receive(byte[] data) {
        FxMessage message;
        try {
            message = FxCodec.decode(data);
        } catch (FxFormatException bad) {
            if (!warnedFormat) {
                warnedFormat = true;
                LOG.warn("Scrolls SMP FX: ignoring a malformed server message ({}); further ones are ignored silently",
                        bad.getMessage());
            }
            return;
        }
        handle(message);
    }

    void handle(FxMessage message) {
        switch (message) {
            case FxMessage.HelloRequest ignored -> helloRequested.run();
            case FxMessage.Unsupported unsupported -> {
                if (!warnedProtocol) {
                    warnedProtocol = true;
                    LOG.warn("Scrolls SMP FX: the server speaks protocol {}, this mod {}; its messages are ignored",
                            unsupported.protocol(), FxProtocol.VERSION);
                }
            }
            case FxMessage.Unknown unknown -> {
                if (!warnedUnknown) {
                    warnedUnknown = true;
                    LOG.info("Scrolls SMP FX: ignoring message type {} (from a newer server)", unknown.type());
                }
            }
            case FxMessage.ShowStart start -> {
                if (config.enabled) {
                    clock.start(start);
                    LOG.info("Scrolls SMP FX: show '{}' runs (tick {}, timeline {})", start.showId(), start.tick(),
                            start.timelineVersion());
                }
            }
            case FxMessage.ShowSync sync -> clock.sync(sync);
            case FxMessage.ShowImpacts impacts -> clock.impacts(impacts);
            case FxMessage.ShowStop stop -> {
                if (clock.stop(stop)) {
                    LOG.info("Scrolls SMP FX: show '{}' stopped", stop.showId());
                }
            }
            case FxMessage.Effect effect -> {
                if (config.enabled) {
                    dispatch(effect);
                }
            }
        }
    }

    private void dispatch(FxMessage.Effect effect) {
        for (Map.Entry<String, Consumer<FxMessage.Effect>> route : routes.entrySet()) {
            if (effect.id().startsWith(route.getKey())) {
                route.getValue().accept(effect);
                return;
            }
        }
    }

    public void tick() {
        if (!config.enabled && clock.isRunning()) {
            clock.stop("effects turned off");
        }
        clock.tick();
    }

    public void disconnected() {
        clock.stop("disconnect");
    }
}
