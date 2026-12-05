package dev.scrollsmp.fx.dev;

import dev.scrollsmp.fx.FxCore;
import dev.scrollsmp.fx.config.FxConfig;
import dev.scrollsmp.fx.mc.FxShows;
import dev.scrollsmp.fx.mc.render.FxRender;
import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.Locale;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.ConnectScreen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.resolver.ServerAddress;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.flag.FeatureFlags;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.gamerules.GameRules;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;

public final class FxDevDriver implements ClientModInitializer {
    private static final Path DIR = Path.of("qa");
    private static final Path CMD = DIR.resolve("fxcmd.txt");
    private static final Path STATUS = DIR.resolve("fxstatus.txt");
    private static final String WORLD = worldName();

    private static final Deque<String> QUEUE = new ArrayDeque<>();
    private static int waitTicks;
    private static int tick;
    private static boolean worldRequested;
    private static int measureFrames;
    private static long measureStart;
    private static int measured;
    private static long measureFrom;
    private static String measureLabel = "";

    @Override
    public void onInitializeClient() {
        FxCore.LOG.warn("Scrolls SMP FX: development driver active (development runs only)");
        ClientTickEvents.END_CLIENT_TICK.register(FxDevDriver::tick);
    }

    private static void measure() {
        if (measureFrames <= 0) {
            return;
        }
        long now = System.nanoTime();
        long frames = FxRender.frameCount();
        if (measured == 0) {
            measured = 1;
            measureStart = now;
            measureFrom = frames;
            FxRender.takeWorstFrameNanos();
            return;
        }
        if (frames - measureFrom >= measureFrames) {
            double seconds = (now - measureStart) / 1e9;
            double fps = (frames - measureFrom) / seconds;
            status(String.format(Locale.ROOT, "FPS %s avg=%.1f frameMs=%.2f worstMs=%.2f frames=%d", measureLabel,
                    fps, 1000.0 / fps, FxRender.takeWorstFrameNanos() / 1e6, frames - measureFrom));
            measureFrames = 0;
            measured = 0;
        }
    }

    private static void tick(Minecraft mc) {
        tick++;
        if (mc.mouseHandler.isMouseGrabbed()) {
            mc.mouseHandler.releaseMouse();
        }
        if (tick % 5 == 0) {
            read();
        }
        measure();
        if (mc.level == null && mc.screen instanceof TitleScreen && !worldRequested) {
            worldRequested = true;
            openOrCreate(mc);
        }
        if (mc.level == null || mc.player == null) {
            if (!"quit".equals(QUEUE.peek())) {
                return;
            }
        }
        if (waitTicks > 0) {
            waitTicks--;
            return;
        }
        while (!QUEUE.isEmpty() && waitTicks == 0 && measureFrames == 0) {
            String line = QUEUE.poll().trim();
            if (line.isEmpty() || line.startsWith("#")) {
                continue;
            }
            try {
                run(mc, line);
            } catch (Exception e) {
                status("ERROR " + line + " -> " + e);
            }
        }
    }

    private static void run(Minecraft mc, String line) throws Exception {
        String[] a = line.split(" ", 2);
        String arg = a.length > 1 ? a[1].trim() : "";
        switch (a[0]) {
            case "wait" -> waitTicks = Integer.parseInt(arg);
            case "look" -> {
                String[] v = arg.split(" ");
                mc.player.setYRot(Float.parseFloat(v[0]));
                mc.player.setXRot(Float.parseFloat(v[1]));
                mc.player.yRotO = mc.player.getYRot();
                mc.player.xRotO = mc.player.getXRot();
            }
            case "aim" -> {
                String[] v = arg.split(" ");
                double[] at = displayAt(mc, v[0]);
                if (at == null) {
                    status("AIM none");
                } else {
                    double dx = at[0] - mc.player.getX(), dy = at[1] - mc.player.getEyeY(), dz = at[2] - mc.player.getZ();
                    float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz)) + (v.length > 1 ? Float.parseFloat(v[1]) : 0f);
                    float pitch = (float) -Math.toDegrees(Math.atan2(dy, Math.hypot(dx, dz))) + (v.length > 2 ? Float.parseFloat(v[2]) : 0f);
                    mc.player.setYRot(yaw);
                    mc.player.setXRot(Math.max(-90f, Math.min(90f, pitch)));
                    mc.player.yRotO = mc.player.getYRot();
                    mc.player.xRotO = mc.player.getXRot();
                    status(String.format(Locale.ROOT, "AIM %.1f %.1f dist=%.0f", yaw, pitch, Math.sqrt(dx * dx + dy * dy + dz * dz)));
                }
            }
            case "hud" -> mc.options.hideGui = arg.equals("off");
            case "chat" -> {
                if (arg.startsWith("/")) {
                    mc.player.connection.sendCommand(arg.substring(1));
                } else {
                    mc.player.connection.sendChat(arg);
                }
            }
            case "shot" -> {
                String file = arg.endsWith(".png") ? arg : arg + ".png";
                Screenshot.grab(mc.gameDirectory, file, mc.getMainRenderTarget(), 1, message -> { });
                status("SHOT " + file);
            }
            case "fps" -> {
                String[] v = arg.split(" ", 2);
                measureFrames = Integer.parseInt(v[0].isEmpty() ? "600" : v[0]);
                measureLabel = v.length > 1 ? v[1] : "";
                measured = 0;
            }
            case "maxfps" -> {
                mc.options.framerateLimit().set(Integer.parseInt(arg));
                status("MAXFPS " + mc.options.framerateLimit().get());
            }
            case "perspective" -> mc.options.setCameraType(CameraType.values()[Integer.parseInt(arg)]);
            case "show" -> show(arg);
            case "config" -> {
                String[] v = arg.split(" ");
                FxConfig config = FxRender.config();
                Field field = FxConfig.class.getField(v[0]);
                if (field.getType() == boolean.class) {
                    field.setBoolean(config, Boolean.parseBoolean(v[1]));
                } else if (field.getType() == int.class) {
                    field.setInt(config, Integer.parseInt(v[1]));
                } else if (field.getType() == FxConfig.Quality.class) {
                    field.set(config, FxConfig.Quality.valueOf(v[1].toUpperCase(Locale.ROOT)));
                }
                status("CONFIG " + v[0] + "=" + field.get(config));
            }
            case "shaders" -> {
                Class.forName("net.irisshaders.iris.Iris").getMethod("toggleShaders", Minecraft.class, boolean.class)
                        .invoke(null, mc, arg.equals("on"));
                status("SHADERS " + arg);
            }
            case "state" -> status("STATE shaderpack=" + FxRender.shaderPackActive() + " size="
                    + mc.getMainRenderTarget().width + "x" + mc.getMainRenderTarget().height + " fps=" + mc.getFps()
                    );
            case "camstate" -> {
                var cam = mc.gameRenderer.getMainCamera();
                var f = cam.forwardVector();
                var look = mc.player.getViewVector(1f);
                double dot = f.x() * look.x + f.y() * look.y + f.z() * look.z;
                double angle = Math.toDegrees(Math.acos(Math.max(-1, Math.min(1, dot))));
                status(String.format(Locale.ROOT, "CAM offAxisDeg=%.3f upY=%.4f playerYaw=%.2f playerPitch=%.2f trauma=%.2f",
                        angle, cam.upVector().y(), mc.player.getYRot(), mc.player.getXRot(), FxRender.shake().trauma()));
            }
            case "fov" -> {
                mc.options.fov().set(Integer.parseInt(arg));
                status("FOV " + mc.options.fov().get());
            }
            case "reload" -> {
                mc.reloadResourcePacks();
                status("RELOAD");
            }
            case "echo" -> status(arg);
            case "pos" -> status(String.format(Locale.ROOT, "POS %.2f %.2f %.2f", mc.player.getX(), mc.player.getY(), mc.player.getZ()));
            case "quit" -> mc.stop();
            default -> status("ERROR unknown " + line);
        }
    }

    private static void show(String arg) {
        String[] v = arg.split(" ");
        var local = FxShows.local();
        switch (v[0]) {
            case "start" -> status("SHOW " + FxShows.startLocal(v.length > 1 ? Integer.parseInt(v[1]) : 0));
            case "stop" -> FxShows.stopLocal();
            case "at" -> {
                if (local != null) {
                    local.seek(Integer.parseInt(v[1]));
                }
            }
            case "hold" -> {
                if (local != null) {
                    local.hold(!v[1].equals("off"));
                }
            }
            case "state" -> status("SHOWSTATE " + (local == null ? "-" : local.now()));
            default -> status("ERROR show " + arg);
        }
    }

    private static double[] displayAt(Minecraft mc, String model) {
        for (Entity e : mc.level.entitiesForRendering()) {
            if (e instanceof Display.ItemDisplay d) {
                var id = d.getItemStack().get(DataComponents.ITEM_MODEL);
                if (id != null && id.toString().startsWith(model) && d.renderState() != null) {
                    var t = d.renderState().transformation().get(1f).getMatrix().getTranslation(new org.joml.Vector3f());
                    new org.joml.Quaternionf().rotationYXZ((float) Math.toRadians(-e.getYRot()), (float) Math.toRadians(e.getXRot()), 0f).transform(t);
                    return new double[]{e.getX() + t.x, e.getY() + t.y, e.getZ() + t.z};
                }
            }
        }
        return null;
    }

    private static void openOrCreate(Minecraft mc) {
        if (WORLD.startsWith("server:")) {
            String address = WORLD.substring("server:".length());
            status("SERVER join " + address);
            ConnectScreen.startConnecting(new TitleScreen(), mc,
                    ServerAddress.parseString(address),
                    new ServerData("test", address,
                            ServerData.Type.OTHER), false, null);
            return;
        }
        try {
            if (mc.getLevelSource().levelExists(WORLD)) {
                status("WORLD open " + WORLD);
                mc.createWorldOpenFlows().openWorld(WORLD, () -> mc.setScreen(new TitleScreen()));
            } else {
                status("WORLD create " + WORLD);
                WorldDataConfiguration data = WorldDataConfiguration.DEFAULT;
                LevelSettings settings = new LevelSettings(WORLD, GameType.CREATIVE, false, Difficulty.PEACEFUL, true,
                        new GameRules(FeatureFlags.DEFAULT_FLAGS), data);
                boolean terrain = WORLD.contains("terrain");
                mc.createWorldOpenFlows().createFreshLevel(WORLD, settings, new WorldOptions(20261202L, false, false),
                        provider -> terrain ? WorldPresets.createNormalWorldDimensions(provider)
                                : WorldPresets.createFlatWorldDimensions(provider), new TitleScreen());
            }
        } catch (RuntimeException e) {
            status("ERROR world " + e);
        }
    }

    private static String worldName() {
        try {
            Path file = DIR.resolve("world.txt");
            if (Files.exists(file)) {
                String name = Files.readString(file, StandardCharsets.UTF_8).trim();
                if (!name.isEmpty()) {
                    return name;
                }
            }
        } catch (IOException ignored) {
        }
        return System.getProperty("scrollsfx.dev.world", "fxtest");
    }

    private static void read() {
        try {
            if (!Files.exists(CMD) || Files.size(CMD) == 0) {
                return;
            }
            List<String> lines = Files.readAllLines(CMD, StandardCharsets.UTF_8);
            Files.writeString(CMD, "", StandardCharsets.UTF_8);
            QUEUE.addAll(lines);
        } catch (IOException e) {
            status("ERROR read " + e);
        }
    }

    private static void status(String text) {
        try {
            Files.createDirectories(DIR);
            Files.writeString(STATUS, text + "\n", StandardCharsets.UTF_8, StandardOpenOption.CREATE,
                    StandardOpenOption.APPEND);
        } catch (IOException ignored) {
        }
    }
}
