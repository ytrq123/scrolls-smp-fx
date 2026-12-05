package dev.scrollsmp.fx.mc;

import dev.scrollsmp.fx.FxCore;
import dev.scrollsmp.fx.config.FxConfig;
import dev.scrollsmp.fx.mc.render.FxRender;
import dev.scrollsmp.fx.proto.FxCodec;
import dev.scrollsmp.fx.proto.FxProtocol;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ServerboundPlayChannelEvents;
import net.minecraft.client.Minecraft;

final class FxNetwork {
    private static FxCore core;
    private static String modVersion = "unknown";
    private static volatile boolean helloSent;
    private static volatile int sentCapabilities = -1;

    private FxNetwork() {
    }

    static void register(FxCore fxCore, String version) {
        core = fxCore;
        modVersion = version;
        FxPayloads.register();
        ClientPlayNetworking.registerGlobalReceiver(FxPayloads.Show.TYPE, (payload, context) -> core.receive(payload.data()));
        core.onHelloRequested(() -> {
            helloSent = false;
            sayHello();
        });
        ClientPlayConnectionEvents.INIT.register((handler, client) -> {
            helloSent = false;
            sentCapabilities = -1;
        });
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> client.execute(FxNetwork::sayHello));
        ServerboundPlayChannelEvents.REGISTER.register((handler, sender, client, channels) -> {
            if (channels.contains(FxPayloads.Hello.TYPE.id())) {
                client.execute(FxNetwork::sayHello);
            }
        });
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> client.execute(() -> {
            helloSent = false;
            sentCapabilities = -1;
            core.disconnected();
        }));
    }

    static boolean linked() {
        return helloSent;
    }

    static int capabilities() {
        FxConfig config = core.config();
        if (!config.enabled || !FxRender.available()) {
            return 0;
        }
        return FxProtocol.CAP_SHATTERING;
    }

    static void sayHello() {
        if (helloSent || !core.config().enabled || Minecraft.getInstance().getConnection() == null) {
            return;
        }
        send(capabilities());
    }

    static void settingsChanged() {
        int bits = capabilities();
        if (helloSent && bits != sentCapabilities && Minecraft.getInstance().getConnection() != null) {
            send(bits);
            return;
        }
        sayHello();
    }

    private static void send(int bits) {
        try {
            if (!ClientPlayNetworking.canSend(FxPayloads.Hello.TYPE)) {
                return;
            }
            ClientPlayNetworking.send(new FxPayloads.Hello(FxCodec.encodeHello(modVersion, bits)));
            helloSent = true;
            sentCapabilities = bits;
        } catch (IllegalStateException notInGame) {
        }
    }
}
