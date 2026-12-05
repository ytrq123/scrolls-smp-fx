package dev.scrollsmp.fx.shattering;

import dev.scrollsmp.fx.config.FxConfig;
import dev.scrollsmp.fx.render.FxDraw;
import dev.scrollsmp.fx.render.FxFrame;

final class Stage {
    static final double LEVEL_PX = Armour.SPIRIT ? 9.0 : 15.0;
    static final double EYES_PX = 30.0;
    static final double EYES_UP_DEG = 17.2;
    static final double CLOUD_BASE = 192.0;
    static final double TOP_SLOPE = Armour.SPIRIT ? 0.8 : 1.75;
    static final double PX_SLOPE = Armour.SPIRIT ? 0.036 : 0.027;
    double levelPx = LEVEL_PX;
    final double eyesUpDeg = EYES_UP_DEG;
    private double lift;

    final Phases p = new Phases();
    FxFrame f;
    FxDraw d;
    FxConfig.Quality quality = FxConfig.Quality.HIGH;
    double t, at;
    float master = 1f;

    double camX, camY, camZ;
    double ax, ay, az, nx, ny, nz;
    boolean anchored;
    double bearing = Double.NaN;
    double fx, fz, rx, rz;
    double dist, far, scale;
    final double tc = 1, ts = 0;

    void begin(FxFrame frame, double showTicks, double animTicks, float pagodaBearing) {
        f = frame;
        d = frame.draw();
        quality = frame.quality();
        t = showTicks;
        at = animTicks;
        camX = frame.camX();
        camY = frame.camY();
        camZ = frame.camZ();
        far = d.farRadius();
        float dt = Math.max(0f, Math.min(0.1f, frame.dt()));
        if (!anchored) {
            anchored = true;
            ax = nx = camX;
            ay = ny = camY;
            az = nz = camZ;
        } else {
            follow(dt);
        }
        if (Double.isNaN(bearing)) {
            bearing = pagodaBearing;
        } else {
            double diff = wrapDeg(pagodaBearing - bearing);
            bearing = bearing + diff * (1 - Math.exp(-dt / 1.2));
        }
        double b = Math.toRadians(bearing);
        fx = Math.sin(b);
        fz = -Math.cos(b);
        rx = Math.cos(b);
        rz = Math.sin(b);
        double blocked = 0;
        if (frame.world() != null) {
            double left = skyline(frame, b - 0.21), mid = skyline(frame, b), right = skyline(frame, b + 0.21);
            blocked = Math.max(Math.min(left, mid), Math.min(Math.max(left, mid), right));
        }
        lift += (Math.min(blocked, 35) - lift) * (1 - Math.exp(-dt / 1.5));
        double rise = Math.tan(Math.toRadians(lift));
        dist = clamp((CLOUD_BASE - 12 - camY) / (TOP_SLOPE + rise), 26, Math.min(560, 0.42 * far));
        scale = dist * PX_SLOPE;
        levelPx = LEVEL_PX - dist * rise / scale;
    }

    private double skyline(FxFrame frame, double bearingRad) {
        double dx = Math.sin(bearingRad), dz = -Math.cos(bearingRad), best = 0;
        for (double reach = 8; reach <= 160; reach += reach < 48 ? 2 : 8) {
            double ground = frame.world().groundY(camX + dx * reach, camZ + dz * reach);
            if (!Double.isNaN(ground) && ground > -64) {
                best = Math.max(best, Math.toDegrees(Math.atan2(ground + 3 - camY, reach)));
            }
        }
        return best;
    }

    private void follow(float dt) {
        double k = 1 - Math.exp(-dt / 16.0);
        ax += (camX - ax) * k;
        ay += (camY - ay) * k;
        az += (camZ - az) * k;
        clampLag(true, Math.max(12, dist * 0.16));
        double kn = 1 - Math.exp(-dt / 14.0);
        nx += (camX - nx) * kn;
        ny += (camY - ny) * kn;
        nz += (camZ - nz) * kn;
        clampLag(false, Math.max(12, dist * 0.22));
    }

    private void clampLag(boolean giant, double most) {
        double dx = (giant ? ax : nx) - camX, dy = (giant ? ay : ny) - camY, dz = (giant ? az : nz) - camZ;
        double len = Math.sqrt(dx * dx + dy * dy + dz * dz);
        if (len > most) {
            double s = most / len;
            if (giant) {
                ax = camX + dx * s;
                ay = camY + dy * s;
                az = camZ + dz * s;
            } else {
                nx = camX + dx * s;
                ny = camY + dy * s;
                nz = camZ + dz * s;
            }
        }
    }

    void dir(double az, double el, double[] out) {
        double a = Math.toRadians(az), e = Math.toRadians(el);
        double h = Math.cos(e);
        out[0] = (fx * Math.cos(a) + rx * Math.sin(a)) * h;
        out[1] = Math.sin(e);
        out[2] = (fz * Math.cos(a) + rz * Math.sin(a)) * h;
    }

    static void compass(double bearingDeg, double el, double[] out) {
        double b = Math.toRadians(bearingDeg), e = Math.toRadians(el);
        double h = Math.cos(e);
        out[0] = Math.sin(b) * h;
        out[1] = Math.sin(e);
        out[2] = -Math.cos(b) * h;
    }

    void sky(double azDeg, double el, double distance, double[] out) {
        dir(azDeg, el, out);
        out[0] = ax + out[0] * distance;
        out[1] = ay + out[1] * distance;
        out[2] = this.az + out[2] * distance;
    }

    void figure(double x, double y, double z, double grow, double[] out) {
        double sx = (x * tc + z * ts) * scale * grow, sy = (y - levelPx) * scale * grow, sz = (z * tc - x * ts) * scale * grow;
        out[0] = ax + fx * (dist + sz) - rx * sx;
        out[1] = ay + sy;
        out[2] = az + fz * (dist + sz) - rz * sx;
    }

    double fromCam(double x, double y, double z) {
        return Math.sqrt(sq(x - camX) + sq(y - camY) + sq(z - camZ));
    }

    double in(double from, double ticks) {
        return smooth((t - from) / ticks);
    }

    double out(double from, double ticks) {
        return 1 - smooth((t - from) / ticks);
    }

    int count(int high) {
        return switch (quality) {
            case LOW -> Math.max(1, high * 2 / 5);
            case MEDIUM -> Math.max(1, high * 7 / 10);
            case HIGH -> high;
            case ULTRA -> high * 3 / 2;
        };
    }

    static double wrapDeg(double degrees) {
        double d = degrees % 360.0;
        if (d > 180) {
            d -= 360;
        } else if (d < -180) {
            d += 360;
        }
        return d;
    }

    static double smooth(double x) {
        x = x < 0 ? 0 : x > 1 ? 1 : x;
        return x * x * (3 - 2 * x);
    }

    static double easeInOut(double x) {
        x = x < 0 ? 0 : x > 1 ? 1 : x;
        return x < 0.5 ? 4 * x * x * x : 1 - Math.pow(-2 * x + 2, 3) / 2;
    }

    static double clamp(double x, double lo, double hi) {
        return x < lo ? lo : x > hi ? hi : x;
    }

    static double ipow(double x, int n) {
        double r = 1;
        while (n > 0) {
            if ((n & 1) != 0) {
                r *= x;
            }
            x *= x;
            n >>= 1;
        }
        return r;
    }

    static double clamp01(double x) {
        return x < 0 ? 0 : x > 1 ? 1 : x;
    }

    static double sq(double x) {
        return x * x;
    }

    static double hash(long n) {
        long h = n * 0x9E3779B97F4A7C15L;
        h ^= h >>> 31;
        h *= 0xBF58476D1CE4E5B9L;
        h ^= h >>> 29;
        h *= 0x94D049BB133111EBL;
        h ^= h >>> 32;
        return (h >>> 11) * 0x1.0p-53;
    }

    static int argb(int rgb, double alpha) {
        return FxDraw.withAlpha(rgb, (float) clamp01(alpha));
    }

    static int mix(int a, int b, double t) {
        return FxDraw.lerpColor(0xFF000000 | a, 0xFF000000 | b, (float) clamp01(t)) & 0xFFFFFF;
    }
}
