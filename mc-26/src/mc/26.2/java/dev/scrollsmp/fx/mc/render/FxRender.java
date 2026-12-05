package dev.scrollsmp.fx.mc.render;

import com.mojang.blaze3d.pipeline.RenderTarget;
import dev.scrollsmp.fx.FxCore;
import dev.scrollsmp.fx.config.FxConfig;
import dev.scrollsmp.fx.render.CameraShake;
import dev.scrollsmp.fx.render.FxEffects;
import dev.scrollsmp.fx.render.FxFrame;
import dev.scrollsmp.fx.render.FxWorldQuery;
import dev.scrollsmp.fx.render.Grade;
import dev.scrollsmp.fx.render.PostParams;
import dev.scrollsmp.fx.render.SkyParams;
import dev.scrollsmp.fx.shattering.ShardHit;
import java.util.Arrays;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.fabricmc.loader.api.FabricLoader;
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
    private static final FxPostProcessor POST = new FxPostProcessor();
    private static final Matrix4f VIEW = new Matrix4f();
    private static final Matrix4f PROJ = new Matrix4f();
    private static final float[] SHAKE_OUT = new float[6];

    private static long frame;
    private static boolean frameActive;
    private static boolean worldDrawn;
    private static boolean glowUsed;
    private static boolean irisPack;
    private static boolean postBroken;
    private static boolean postUnsupported;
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
        postUnsupported = FabricLoader.getInstance().isModLoaded("vulkanmod");
        if (postUnsupported) {
            FxCore.LOG.info("Scrolls SMP FX: VulkanMod found; bloom and post-processing are off, screen effects use the HUD");
        }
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
            POST.close();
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
        glowUsed = false;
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
        if (bloomActive() && (glowUsed || FRAME.post().sceneBloom > 0)) {
            try {
                FxConfig config = core.config();
                POST.bloom(frame, Minecraft.getInstance().gameRenderer.mainRenderTarget(), FRAME.post(),
                        FRAME.post().bloom * config.bloomScale(), bloomLevels(config.quality), glowUsed);
            } catch (RuntimeException e) {
                postFailed(e);
            }
        }
        WORLD.endFrame();
    }

    public static void afterHand() {
        if (!frameActive || !postAllowed()) {
            return;
        }
        try {
            post();
        } catch (RuntimeException | LinkageError e) {
            fail(e);
        }
    }

    private static void post() {
        FxConfig config = core.config();
        PostParams p = FRAME.post();
        boolean grading = config.colourGrading;
        Grade grade = grading ? p.grade : Grade.NEUTRAL;
        float vignette = grading ? p.vignette : 0f;
        boolean distort = config.chromaticAberration;
        float chromatic = distort ? p.chromatic : 0f;
        float wave = distort ? p.waveStrength : 0f;
        float punch = distort ? p.punch : 0f;
        float zoom = distort ? p.zoom : 0f;
        float heat = distort ? p.heat : 0f;
        float ground = grading ? p.groundR + p.groundG + p.groundB : 0f;
        float exposure = grading ? p.exposure : 1f;
        boolean needed = !grade.isNeutral() || p.flash > 0.002f || vignette > 0.002f || chromatic > 0.002f
                || Math.abs(wave) > 1e-4f || punch > 0.002f || zoom > 0.002f || heat > 0.002f || ground > 0.002f
                || exposure > 1.002f;
        if (!needed) {
            return;
        }
        float waveU = 0.5f, waveV = 0.5f;
        if (wave != 0f) {
            if (p.waveOnScreen) {
                waveU = (float) p.waveX;
                waveV = (float) p.waveY;
            } else {
                float[] uv = project(p.waveX, p.waveY, p.waveZ);
                if (uv == null) {
                    wave = 0f;
                } else {
                    waveU = uv[0];
                    waveV = uv[1];
                }
            }
        }
        float zoomU = 0.5f, zoomV = 0.5f;
        if (zoom > 0f) {
            float[] uv = p.zoomOnScreen ? new float[]{(float) p.zoomX, (float) p.zoomY} : project(p.zoomX, p.zoomY, p.zoomZ);
            if (uv == null) {
                zoom = 0f;
            } else {
                zoomU = uv[0];
                zoomV = uv[1];
            }
        }
        org.joml.Vector3f up = VIEW.transformDirection(new org.joml.Vector3f(0f, 1f, 0f));
        float[] extra = {zoomU, zoomV, zoom, heat,
                grading ? p.groundR : 0f, grading ? p.groundG : 0f, grading ? p.groundB : 0f, (float) (clock % 1000.0),
                up.x, up.y, up.z, exposure,
                1f / PROJ.m00(), 1f / PROJ.m11(), grading ? p.keepJade : 0f};
        try {
            POST.grade(frame, Minecraft.getInstance().gameRenderer.mainRenderTarget(), grade, p.flashR, p.flashG, p.flashB,
                    p.flash, vignette, chromatic, punch, waveU, waveV, p.waveRadius, p.waveWidth, wave, extra);
        } catch (RuntimeException e) {
            postFailed(e);
        }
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
        return frameActive && (postBroken || postUnsupported);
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

    private static boolean postAllowed() {
        return core.config().enabled && !postBroken && !postUnsupported;
    }

    private static boolean bloomActive() {
        FxConfig config = core.config();
        return postAllowed() && config.bloom && config.bloomStrength > 0 && FRAME.post().bloom > 0f;
    }

    private static int bloomLevels(FxConfig.Quality quality) {
        return switch (quality) {
            case LOW -> 4;
            case MEDIUM -> 5;
            case HIGH -> 6;
            case ULTRA -> 7;
        };
    }

    private static void drawWorld() {
        worldDrawn = true;
        if (!WORLD.hasWork()) {
            return;
        }
        RenderTarget main = Minecraft.getInstance().gameRenderer.mainRenderTarget();
        RenderTarget glow = bloomActive() && WORLD.hasBloomItems() ? POST.glowTarget(main.width, main.height) : null;
        WORLD.draw(main, glow, VIEW);
        glowUsed = glow != null;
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

    private static void postFailed(RuntimeException e) {
        if (!postBroken) {
            postBroken = true;
            FxCore.LOG.error("Scrolls SMP FX: post-processing failed and is off until restart (HUD fallback used)", e);
        }
    }
}
