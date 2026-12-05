package dev.scrollsmp.fx.mc;

import dev.scrollsmp.fx.FxCore;
import dev.scrollsmp.fx.config.FxConfig;
import dev.scrollsmp.fx.proto.FxProtocol;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandManager;
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.loader.api.FabricLoader;

public final class FxClient implements ClientModInitializer {
    private static FxCore core;
    private static boolean openSettings;

    @Override
    public void onInitializeClient() {
        FabricLoader loader = FabricLoader.getInstance();
        FxConfig config = FxConfig.load(loader.getConfigDir().resolve(FxCore.MOD_ID + ".json"));
        core = new FxCore(config);
        String version = loader.getModContainer(FxCore.MOD_ID)
                .map(mod -> mod.getMetadata().getVersion().getFriendlyString())
                .orElse("unknown");

        FxNetwork.register(core, version);
        FxRenderHook.register(core);

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            core.tick();
            FxShows.tick(core);
            if (openSettings) {
                openSettings = false;
                client.setScreen(new FxSettingsScreen(client.screen, core));
            }
        });
        ClientCommandRegistrationCallback.EVENT.register((dispatcher, registryAccess) ->
                dispatcher.register(ClientCommandManager.literal("scrollsfx").executes(context -> {
                    openSettings = true;
                    return 1;
                })));
        FxCore.LOG.info("Scrolls SMP FX {} ready (protocol {})", version, FxProtocol.VERSION);
    }

    static FxCore core() {
        return core;
    }
}
