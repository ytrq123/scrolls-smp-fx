package dev.scrollsmp.fx.mc;

import dev.scrollsmp.fx.FxCore;
import dev.scrollsmp.fx.mc.render.FxRender;

final class FxRenderHook {
    private FxRenderHook() {
    }

    static void register(FxCore core) {
        FxRender.init(core, FxNetwork::settingsChanged);
    }
}
