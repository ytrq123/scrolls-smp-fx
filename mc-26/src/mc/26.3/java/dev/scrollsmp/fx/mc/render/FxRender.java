package dev.scrollsmp.fx.mc.render;

import dev.scrollsmp.fx.FxCore;
import dev.scrollsmp.fx.config.FxConfig;
import dev.scrollsmp.fx.render.CameraShake;
import dev.scrollsmp.fx.render.FxEffects;
import dev.scrollsmp.fx.render.FxFrame;
import dev.scrollsmp.fx.render.FxWorldQuery;
import dev.scrollsmp.fx.render.SkyParams;
import dev.scrollsmp.fx.shattering.ShardHit;
import java.util.Arrays;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3fc;
import org.joml.Vector4f;

public final class FxRender {
    private static FxCore core;
    private static final CameraShake SHAKE = new CameraShake();
    private static final FxFrame FRAME = new FxFrame(SHAKE);
    private static final FxEffects EFFECTS = new FxEffects();
    private static final FxWorldRenderer WORLD = new FxWorldRenderer();
    private static final Matrix4f VIEW = new Matrix4f();
    private static final Matrix4f PROJ = new Matrix4f();
    private static final float[] SHAKE_OUT = new float[6];

    private static long frame;
    private static boolean frameActive;
    private static boolean worldDrawn;
    private static boolean irisPack;
    private static boolean failed;
    private static Runnable onFailure = () -> { };
    private static long lastNanos;
    private static long worstFrameNanos;
    private static long lastShakeNanos;
    private static double clock;

    private static final FxWorldQuery WORLD_QUERY = new McWorldQuery();

    private FxRender() {
    }

    public static void init(FxCore fxCore, Runnable failureListener) {
        core = fxCore;
        onFailure = failureListener;
        fxCore.route("sh.", effect -> {
            if ("sh.hit".equals(effect.id()) && core.config().enabled) {
                EFFECTS.add(new ShardHit());
            }
        });
        FxPipelines.register();
        LevelRenderEvents.END_MAIN.register(context -> endMain());
        HudElementRegistry.addFirst(FxPipelines.id("screen_fallback"), FxHud::render);
        HudElementRegistry.addLast(FxPipelines.id("title_card"), FxHud::titleCard);
        ClientPlayConnectionEvents.DISCONNECT.register((handler, client) -> {
            EFFECTS.clear();
            SHAKE.clear();
        });
        ClientLifecycleEvents.CLIENT_STOPPING.register(client -> {
            EFFECTS.clear();
            WORLD.close();
        });
    }

    public static FxEffects effects() {
        return EFFECTS;
    }

    public static CameraShake shake() {
        return SHAKE;
    }

    public static FxConfig config() {
        return core.config();
    }

    public static boolean available() {
        return !failed;
    }

    public static boolean shaderPackActive() {
        return irisPack;
    }

    public static long frameCount() {
        return frame;
    }

    public static long takeWorstFrameNanos() {
        long worst = worstFrameNanos;
        worstFrameNanos = 0;
        return worst;
    }

    public static void beginFrame() {
        frame++;
        worldDrawn = false;
        frameActive = false;
        if (failed) {
            return;
        }
        try {
            setupFrame();
        } catch (RuntimeException | LinkageError e) {
            fail(e);
        }
    }

    private static void setupFrame() {
        Minecraft mc = Minecraft.getInstance();
        long now = System.nanoTime();
        float dt = lastNanos == 0 ? 0f : (float) Math.min(0.1, (now - lastNanos) / 1e9);
        if (lastNanos != 0) {
            worstFrameNanos = Math.max(worstFrameNanos, now - lastNanos);
        }
        lastNanos = now;
        clock += dt;
        FxConfig config = core.config();
        if (!config.enabled) {
            if (!EFFECTS.isEmpty()) {
                EFFECTS.clear();
            }
            return;
        }
        if (mc.level == null) {
            return;
        }
        irisPack = IrisCompat.shaderPackInUse();
        Camera camera = mc.gameRenderer.mainCamera();
        Vec3 pos = camera.position();
        Vector3fc f = camera.forwardVector(), u = camera.upVector(), l = camera.leftVector();
        float depthFar = Math.max(mc.options.getEffectiveRenderDistance() * 64f, mc.options.cloudRange().get() * 16f);
        float far = Math.min(depthFar * 0.9f, 8000f);
        FRAME.begin(config, WORLD_QUERY, pos.x, pos.y, pos.z, f.x(), f.y(), f.z(), u.x(), u.y(), u.z(), l.x(),
                l.y(), l.z(), far, clock, dt);
        FRAME.partialTick(mc.getDeltaTracker().getGameTimeDeltaPartialTick(false));
        EFFECTS.frame(FRAME);
        WORLD.prepare(FRAME.draw());
        frameActive = true;
    }

    public static void levelMatrices(Matrix4f view, Matrix4f projection) {
        VIEW.set(view);
        PROJ.set(projection);
    }

    private static void endMain() {
        if (frameActive && !irisPack) {
            try {
                drawWorld();
            } catch (RuntimeException | LinkageError e) {
                fail(e);
            }
        }
    }

    public static void afterLevel() {
        if (!frameActive) {
            return;
        }
        try {
            finishLevel();
        } catch (RuntimeException | LinkageError e) {
            fail(e);
        }
    }

    private static void finishLevel() {
        if (!worldDrawn) {
            drawWorld();
        }
        WORLD.endFrame();
    }

    public static float fovScale() {
        if (!frameActive || core == null) {
            return 1f;
        }
        try {
            float kick = FRAME.post().fovKick * core.config().cameraShakeScale();
            return kick <= 0f ? 1f : 1f - Math.min(0.2f, kick);
        } catch (RuntimeException | LinkageError e) {
            fail(e);
            return 1f;
        }
    }

    public static float[] cameraShake() {
        long now = System.nanoTime();
        double dt = lastShakeNanos == 0 ? 0 : (now - lastShakeNanos) / 1e9;
        lastShakeNanos = now;
        if (failed) {
            Arrays.fill(SHAKE_OUT, 0f);
            return SHAKE_OUT;
        }
        try {
            SHAKE.update(dt);
            FxConfig config = core == null ? null : core.config();
            float scale = config == null || !config.enabled ? 0f : config.cameraShakeScale();
            SHAKE.sample(scale, SHAKE_OUT);
        } catch (RuntimeException | LinkageError e) {
            fail(e);
            Arrays.fill(SHAKE_OUT, 0f);
        }
        return SHAKE_OUT;
    }

    public static void fogColor(Vector4f color) {
        if (!frameActive) {
            return;
        }
        SkyParams sky = FRAME.sky();
        if (sky.fogAmount <= 0f) {
            return;
        }
        float a = sky.fogAmount;
        color.x += (sky.fogR - color.x) * a;
        color.y += (sky.fogG - color.y) * a;
        color.z += (sky.fogB - color.z) * a;
    }

    static boolean hudFallbackActive() {
        return frameActive;
    }

    static boolean frameActive() {
        return frameActive;
    }

    static FxFrame frame() {
        return FRAME;
    }

    static Matrix4f view() {
        return VIEW;
    }

    static Matrix4f projection() {
        return PROJ;
    }

    static float[] project(double x, double y, double z) {
        Vec3 cam = Minecraft.getInstance().gameRenderer.mainCamera().position();
        Vector4f p = new Vector4f((float) (x - cam.x), (float) (y - cam.y), (float) (z - cam.z), 1f);
        VIEW.transform(p);
        PROJ.transform(p);
        if (p.w <= 0.01f) {
            return null;
        }
        return new float[]{p.x / p.w * 0.5f + 0.5f, p.y / p.w * 0.5f + 0.5f};
    }

    private static void drawWorld() {
        worldDrawn = true;
        if (!WORLD.hasWork()) {
            return;
        }
        WORLD.draw(Minecraft.getInstance().gameRenderer.mainRenderTarget(), VIEW);
    }

    public static void fail(Throwable e) {
        if (failed) {
            return;
        }
        failed = true;
        frameActive = false;
        FxCore.LOG.error("Scrolls SMP FX: drawing failed; the mod draws nothing more until restart and the server sends the vanilla show", e);
        try {
            EFFECTS.clear();
            SHAKE.clear();
            onFailure.run();
        } catch (RuntimeException | LinkageError ignored) {
        }
    }
}
