package dev.scrollsmp.fx.render;

import dev.scrollsmp.fx.config.FxConfig;

public final class FxFrame {
    private final FxDraw draw = new FxDraw();
    private final PostParams post = new PostParams();
    private final SkyParams sky = new SkyParams();
    private final CameraShake shake;
    private FxConfig config;
    private FxWorldQuery world;
    double camX, camY, camZ;
    float fwdX, fwdY, fwdZ, upX, upY, upZ, leftX, leftY, leftZ;
    double time;
    float dt;
    float partialTick;

    public FxFrame(CameraShake shake) {
        this.shake = shake;
    }

    public void begin(FxConfig config, FxWorldQuery world, double x, double y, double z, float fx, float fy, float fz,
                      float ux, float uy, float uz, float lx, float ly, float lz, float farRadius, double time,
                      float dt) {
        this.config = config;
        this.world = world;
        camX = x;
        camY = y;
        camZ = z;
        fwdX = fx;
        fwdY = fy;
        fwdZ = fz;
        upX = ux;
        upY = uy;
        upZ = uz;
        leftX = lx;
        leftY = ly;
        leftZ = lz;
        this.time = time;
        this.dt = dt;
        draw.begin(x, y, z, fx, fy, fz, ux, uy, uz, lx, ly, lz, farRadius);
        post.reset();
        sky.reset();
    }

    public FxDraw draw() {
        return draw;
    }

    public PostParams post() {
        return post;
    }

    public SkyParams sky() {
        return sky;
    }

    public CameraShake shake() {
        return shake;
    }

    public FxConfig config() {
        return config;
    }

    public FxConfig.Quality quality() {
        return config.quality;
    }

    public FxWorldQuery world() {
        return world;
    }

    public double camX() {
        return camX;
    }

    public double camY() {
        return camY;
    }

    public double camZ() {
        return camZ;
    }

    public float fwdX() {
        return fwdX;
    }

    public float fwdY() {
        return fwdY;
    }

    public float fwdZ() {
        return fwdZ;
    }

    public double time() {
        return time;
    }

    public void partialTick(float value) {
        partialTick = value;
    }

    public float partialTick() {
        return partialTick;
    }

    public float dt() {
        return dt;
    }
}
