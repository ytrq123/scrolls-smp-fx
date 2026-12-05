package dev.scrollsmp.fx.mc.render;

import dev.scrollsmp.fx.FxCore;
import java.lang.reflect.Method;
import net.fabricmc.loader.api.FabricLoader;

public final class IrisCompat {
    private static Object api;
    private static Method inUse;
    private static boolean failed;

    private IrisCompat() {
    }

    public static boolean shaderPackInUse() {
        if (!init()) {
            return false;
        }
        try {
            return (Boolean) inUse.invoke(api);
        } catch (ReflectiveOperationException | RuntimeException e) {
            fail(e);
            return false;
        }
    }

    private static synchronized boolean init() {
        if (api != null) {
            return true;
        }
        if (failed || !FabricLoader.getInstance().isModLoaded("iris")) {
            failed = true;
            return false;
        }
        try {
            Class<?> type = Class.forName("net.irisshaders.iris.api.v0.IrisApi");
            api = type.getMethod("getInstance").invoke(null);
            inUse = type.getMethod("isShaderPackInUse");
            return true;
        } catch (ReflectiveOperationException | RuntimeException e) {
            fail(e);
            return false;
        }
    }

    private static void fail(Throwable e) {
        if (!failed) {
            FxCore.LOG.warn("Scrolls SMP FX: Iris API not usable ({}); treating shaders as off", e.toString());
        }
        failed = true;
        api = null;
    }
}
