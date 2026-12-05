package dev.scrollsmp.fx.shattering;

import dev.scrollsmp.fx.render.FxStyle;
import dev.scrollsmp.fx.render.FxTex;
import java.util.List;

final class GiantPart {
    static final int JADE = 0x3DFFA8, PALE = 0xCFFFEA, DEEP = 0x0E6B4E, WHITE = 0xF4FFFA;
    static final FxTex FLARE = FxTex.of("show/flare");
    static final double RAISED_LEAN = 6;
    static final double RAISED_ABOVE = 4.0;
    static final double RAISED_SIDE = 0.0;
    static final double RAISED_FRONT = -16.0;
    static final double SHOULDERS = 3.8;
    static final double SEARCH_DEG = 24;
    static final float HEAD_LIFT = 7.0f;
    static final int L_GLOW = -56;

    private final BlockyGiant g;
    private final double[] tmp = new double[3], tmp2 = new double[3], tmp3 = new double[3];

    float[][] pose;
    final double[] tip = new double[3], breakAt = new double[3], eyeR = new double[3], eyeL = new double[3];
    final double[] head = new double[3], chest = new double[3], foot = new double[3], mouth = new double[3];
    boolean hasBreak;
    double present, eyeVis = 1;
    double pulled;
    double flash, white;
    double drawFlash;
    private double grow = 1;
    private final GhostPart ghost;

    GiantPart(BlockyGiant g) {
        this(g, null);
    }

    GiantPart(BlockyGiant g, GiantMesh mesh) {
        this.g = g;
        this.ghost = mesh == null || g == null ? null : new GhostPart(g, mesh);
    }

    static List<FxTex> textures() {
        return List.of(FLARE);
    }

    static List<FxTex> textures(GiantMesh mesh) {
        return mesh == null ? List.of() : GhostPart.textures(mesh);
    }

    void draw(Stage s) {
        Phases p = s.p;
        if (s.t < p.vortexFrom || s.t > p.giantGone + 160) {
            present = 0;
            return;
        }
        pose = poseAt(s, s.t, s.at);
        grow = 0.86 + 0.14 * Stage.smooth((s.t - p.riseFrom) / p.rise);
        point(s, pose, BlockyGiant.HEAD, GhostPart.EYE_R, grow, eyeR);
        point(s, pose, BlockyGiant.HEAD, GhostPart.EYE_L, grow, eyeL);
        point(s, pose, BlockyGiant.HEAD, new double[]{0, 6, 0}, grow, head);
        point(s, pose, BlockyGiant.CHEST, new double[]{0, 4, 0}, grow, chest);
        point(s, pose, BlockyGiant.HEAD, GhostPart.MOUTH, grow, mouth);
        s.figure(0, 0, -2, grow, foot);
        blade(s, pose, 1.0, grow, false, tip);
        if (!hasBreak && s.t >= p.freeze) {
            float[][] frozen = poseAt(s, p.freeze, p.freeze);
            blade(s, frozen, 0.55, grow, false, breakAt);
            hasBreak = true;
        }
        if (ghost != null) {
            ghost.draw(s, this, pose, grow);
            if (s.t < p.shatter) {
                glows(s);
                drawMoment(s);
            }
        } else if (ghost == null) {
            present = 0;
        }
    }

    float[][] poseAt(Stage s, double t, double at) {
        float[][] base = g.pose(s.p, Math.min(t, s.p.shatter));
        double sec = at / 20.0;
        double breath = Math.sin(sec * 0.9) * 0.4 + Math.sin(sec * 0.37 + 1.3) * 0.18;
        double sway = Math.sin(sec * 0.31) * 0.34 + Math.sin(sec * 0.13 + 0.7) * 0.2;
        float[][] out = new float[base.length][];
        for (int i = 0; i < base.length; i++) {
            if (base[i] == null) {
                continue;
            }
            out[i] = java.util.Arrays.copyOf(base[i], i >= BlockyGiant.R_ARM && i <= BlockyGiant.L_FORE ? 8 : 7);
            if (out[i].length > 7) {
                out[i][7] = 1f;
            }
            out[i][1] += (float) (breath * (i == BlockyGiant.HIP ? 0.3 : 1.0));
            out[i][0] += (float) (sway + (i == BlockyGiant.R_ARM || i == BlockyGiant.R_FORE || i == BlockyGiant.KATANA ? SHOULDERS
                    : i == BlockyGiant.L_ARM || i == BlockyGiant.L_FORE ? -SHOULDERS : 0));
        }
        Phases p = s.p;
        float[] head = out[BlockyGiant.HEAD], k = out[BlockyGiant.KATANA];
        if (head != null) {
            head[1] += HEAD_LIFT;
        }
        double look = Stage.smooth((t - (p.eyes - 40)) / 60.0);
        if (head != null && look > 1e-3) {
            double cx = -((s.camX - s.ax) * s.rx + (s.camZ - s.az) * s.rz) / s.scale;
            double cz = ((s.camX - s.ax) * s.fx + (s.camZ - s.az) * s.fz - s.dist) / s.scale;
            double cy = s.levelPx + (s.camY - s.ay) / s.scale;
            double dx = cx - head[0], dy = cy - (head[1] + 6), dz = cz - head[2];
            double atYaw = Math.atan2(-dx, -dz) * 0.85, atPitch = Math.atan2(dy, Math.hypot(dx, dz)) * 0.7;
            double search = Math.max(1, p.lock - p.searchFrom);
            double sweep = t < p.searchFrom ? 0 : Math.sin(2 * Math.PI * Stage.clamp01((t - p.searchFrom) / search))
                    * Stage.smooth((t - p.searchFrom) / 30.0);
            double locked = Stage.smooth((t - p.lock) / 26.0);
            double yaw = (atYaw * locked + Math.toRadians(SEARCH_DEG) * sweep * (1 - locked)) * look;
            double pitch = (atPitch * locked + Math.toRadians(-8) * (1 - locked)) * look;
            turn(head, 0, 1, 0, yaw);
            turn(head, Math.cos(yaw), 0, -Math.sin(yaw), pitch);
        }
        float[] saya = out[BlockyGiant.SAYA], chest = out[BlockyGiant.CHEST];
        double drawn = (t - p.drawFrom) / (double) Math.max(1, p.draw);
        pulled = drawn <= 0 ? 0 : 1e6;
        if (Armour.SPIRIT && k != null && chest != null && drawn > 0 && drawn < 1.2) {
            double leave = Stage.smooth((drawn - 0.82) / 0.18);
            double[] line = {-0.12, 0.42, -0.9};
            float[] held = {0, 0, 0, 0, 0, 0, 1};
            double axisLen = Math.hypot(line[2], line[0]);
            turn(held, line[2] / axisLen, 0, -line[0] / axisLen, Math.acos(line[1]));
            double bob = 0.5 * Math.sin(t * 0.07);
            double px = chest[0] + 7.5, py = chest[1] + 4.0 + bob, pz = chest[2] - 15.5;
            float[] free = java.util.Arrays.copyOf(k, k.length);
            k[0] = (float) px;
            k[1] = (float) py;
            k[2] = (float) pz;
            System.arraycopy(held, 3, k, 3, 4);
            blend(k, free[0], free[1], free[2], free, leave);
            reach(out[BlockyGiant.R_ARM], out[BlockyGiant.R_FORE], k[0] - line[0] * 1.6, k[1] - line[1] * 1.6, k[2] - line[2] * 1.6, 5.0, 1 - leave);
            double grip = (g == null ? 1.44 : g.guardY) * GhostPart.KATANA;
            double blade = ((g == null ? 19.22 : g.tipY) - (g == null ? 1.44 : g.guardY)) * GhostPart.KATANA;
            double grown = Stage.smooth((drawn - 0.02) / 0.3);
            pulled = grown >= 1 ? 1e6 : grip * Stage.smooth(drawn / 0.04) + blade * grown;
        } else if (k != null && saya != null && chest != null && drawn > 0 && drawn < 1.2) {
            double present = Stage.smooth(drawn / 0.22) * (1 - Stage.smooth((drawn - 0.84) / 0.16));
            double slide = Stage.easeInOut((drawn - 0.26) / 0.5);
            double leave = Stage.smooth((drawn - 0.8) / 0.2);
            double mx = chest[0] + (Armour.SPIRIT ? 0 : 5.0), my = chest[1] + (Armour.SPIRIT ? 6.3 : 6.0), mz = chest[2] - (Armour.SPIRIT ? 5.2 : 10.0);
            double[] line = Armour.SPIRIT ? new double[]{-0.5, -0.62, 0.6} : new double[]{-0.76, -0.64, -0.1};
            float[] held = {0, 0, 0, 0, 0, 0, 1};
            double axisLen = Math.hypot(line[2], line[0]);
            turn(held, line[2] / axisLen, 0, -line[0] / axisLen, Math.acos(line[1]));
            blend(saya, mx, my, mz, held, present);
            double grip = (g == null ? 1.44 : g.guardY) * GhostPart.KATANA;
            double blade = ((g == null ? 19.22 : g.tipY) - (g == null ? 1.44 : g.guardY)) * GhostPart.KATANA;
            double back = grip + blade * slide;
            float[] free = java.util.Arrays.copyOf(k, k.length);
            k[0] = (float) mx;
            k[1] = (float) my;
            k[2] = (float) mz;
            System.arraycopy(held, 3, k, 3, 4);
            k[0] -= (float) (line[0] * back);
            k[1] -= (float) (line[1] * back);
            k[2] -= (float) (line[2] * back);
            blend(k, free[0], free[1], free[2], free, leave);
            double hold = Stage.smooth((drawn - 0.04) / 0.2) * (1 - leave);
            reach(out[BlockyGiant.R_ARM], out[BlockyGiant.R_FORE], k[0] - line[0] * 1.6, k[1] - line[1] * 1.6, k[2] - line[2] * 1.6, 6.0, hold);
            if (Armour.SPIRIT) {
                pulled = drawn < 0.16 ? 0 : slide >= 1 ? 1e6 : back;
                reach(out[BlockyGiant.L_ARM], out[BlockyGiant.L_FORE], mx + 5.5, my - 4.5, mz - 3.5, -6.0, present * 0.7);
            } else {
                reach(out[BlockyGiant.L_ARM], out[BlockyGiant.L_FORE], saya[0] + line[0] * 5, saya[1] + line[1] * 5, saya[2] + line[2] * 5, -6.0, present);
            }
        }
        double raised = Stage.easeInOut((t - p.raiseFrom) / (double) Math.max(1, p.raise));
        if (k != null && head != null && raised > 1e-4) {
            double gx = k[0] + (head[0] + RAISED_SIDE - k[0]) * raised, gy = k[1] + (head[1] + 14.9 + RAISED_ABOVE - k[1]) * raised,
                    gz = k[2] + (RAISED_FRONT - k[2]) * raised;
            turn(k, 1, 0, 0, -Math.toRadians(RAISED_LEAN) * raised);
            double[] axis = new double[3], fist = new double[3], hand = new double[3];
            BlockyGiant.rotate(k[3], k[4], k[5], k[6], 0, 1, 0, axis);
            for (int side = 0; side < 2; side++) {
                float[] arm = out[side == 0 ? BlockyGiant.R_ARM : BlockyGiant.L_ARM], fore = out[side == 0 ? BlockyGiant.R_FORE : BlockyGiant.L_FORE];
                if (arm == null || fore == null) {
                    continue;
                }
                BlockyGiant.rotate(fore[3], fore[4], fore[5], fore[6], 0, -5.85, 0, fist);
                double fx0 = fore[0] + fist[0], fy0 = fore[1] + fist[1], fz0 = fore[2] + fist[2];
                double at2 = side == 0 ? -1.2 : -5.6;
                hand[0] = fx0 + (gx + axis[0] * at2 - fx0) * raised;
                hand[1] = fy0 + (gy + axis[1] * at2 - fy0) * raised;
                hand[2] = fz0 + (gz + axis[2] * at2 - fz0) * raised;
                double out0 = side == 0 ? 15.0 : -15.0;
                double ex = fore[0] + ((arm[0] + hand[0]) / 2 + out0 - fore[0]) * raised, ey = fore[1] + ((arm[1] + hand[1]) / 2 - 1.2 - fore[1]) * raised,
                        ez = fore[2] + ((arm[2] + hand[2]) / 2 + 1.4 - fore[2]) * raised;
                arm[7] = (float) aim(arm, fore[0] - arm[0], fore[1] - arm[1], fore[2] - arm[2], ex - arm[0], ey - arm[1], ez - arm[2]);
                fore[7] = (float) aim(fore, fist[0], fist[1], fist[2], hand[0] - ex, hand[1] - ey, hand[2] - ez);
                fore[0] = (float) ex;
                fore[1] = (float) ey;
                fore[2] = (float) ez;
            }
            k[0] = (float) gx;
            k[1] = (float) gy;
            k[2] = (float) gz;
        }
        return out;
    }

    private static void blend(float[] part, double x, double y, double z, float[] turned, double w) {
        part[0] += (float) ((x - part[0]) * w);
        part[1] += (float) ((y - part[1]) * w);
        part[2] += (float) ((z - part[2]) * w);
        double dot = part[3] * turned[3] + part[4] * turned[4] + part[5] * turned[5] + part[6] * turned[6];
        double sign = dot < 0 ? -1 : 1;
        double qx = part[3] + (sign * turned[3] - part[3]) * w, qy = part[4] + (sign * turned[4] - part[4]) * w,
                qz = part[5] + (sign * turned[5] - part[5]) * w, qw = part[6] + (sign * turned[6] - part[6]) * w;
        double len = Math.sqrt(qx * qx + qy * qy + qz * qz + qw * qw) + 1e-12;
        part[3] = (float) (qx / len);
        part[4] = (float) (qy / len);
        part[5] = (float) (qz / len);
        part[6] = (float) (qw / len);
    }

    private static void reach(float[] arm, float[] fore, double tx, double ty, double tz, double outward, double w) {
        if (arm == null || fore == null || w <= 1e-4) {
            return;
        }
        double[] fist = new double[3];
        BlockyGiant.rotate(fore[3], fore[4], fore[5], fore[6], 0, -5.85, 0, fist);
        double fx0 = fore[0] + fist[0], fy0 = fore[1] + fist[1], fz0 = fore[2] + fist[2];
        double hx = fx0 + (tx - fx0) * w, hy = fy0 + (ty - fy0) * w, hz = fz0 + (tz - fz0) * w;
        double ex = fore[0] + ((arm[0] + hx) / 2 + outward - fore[0]) * w, ey = fore[1] + ((arm[1] + hy) / 2 - 2.0 - fore[1]) * w,
                ez = fore[2] + ((arm[2] + hz) / 2 - 1.0 - fore[2]) * w;
        arm[7] = (float) aim(arm, fore[0] - arm[0], fore[1] - arm[1], fore[2] - arm[2], ex - arm[0], ey - arm[1], ez - arm[2]);
        fore[7] = (float) aim(fore, fist[0], fist[1], fist[2], hx - ex, hy - ey, hz - ez);
        fore[0] = (float) ex;
        fore[1] = (float) ey;
        fore[2] = (float) ez;
    }

    private static void turn(float[] part, double ax, double ay, double az, double angle) {
        double sn = Math.sin(angle / 2), cw = Math.cos(angle / 2);
        double x = ax * sn, y = ay * sn, z = az * sn;
        double qx = part[3], qy = part[4], qz = part[5], qw = part[6];
        part[3] = (float) (cw * qx + x * qw + y * qz - z * qy);
        part[4] = (float) (cw * qy - x * qz + y * qw + z * qx);
        part[5] = (float) (cw * qz + x * qy - y * qx + z * qw);
        part[6] = (float) (cw * qw - x * qx - y * qy - z * qz);
    }

    private static double aim(float[] part, double fx, double fy, double fz, double tx, double ty, double tz) {
        double fl = Math.sqrt(fx * fx + fy * fy + fz * fz) + 1e-9, tl = Math.sqrt(tx * tx + ty * ty + tz * tz) + 1e-9;
        double ax = (fy * tz - fz * ty) / (fl * tl), ay = (fz * tx - fx * tz) / (fl * tl), az = (fx * ty - fy * tx) / (fl * tl);
        double sin = Math.sqrt(ax * ax + ay * ay + az * az), cos = (fx * tx + fy * ty + fz * tz) / (fl * tl);
        if (sin > 1e-6) {
            turn(part, ax / sin, ay / sin, az / sin, Math.atan2(sin, cos));
        }
        return tl / fl;
    }

    static double roarAt(Phases p, double t) {
        double a = t - (p.eyes + 4), b = t - p.strike;
        double first = a >= 0 && a < 34 ? Math.sin(Math.PI * Math.pow(a / 34.0, 0.55)) : 0;
        double second = b >= 0 && b < 36 ? Math.sin(Math.PI * Math.pow(b / 36.0, 0.5)) : 0;
        return Math.max(first, second);
    }

    double poolLevel(Stage s) {
        Phases p = s.p;
        double base = 0.35 * s.in(p.riseFrom + p.rise * 0.2, p.rise * 0.6) + 0.25 * s.in(p.eyes, 40);
        double charge = s.t >= p.chargeFrom && s.t < p.shatter ? 0.25 * s.in(p.chargeFrom, 140) : 0;
        double shatter = s.t >= p.shatter ? 1.3 * s.out(p.shatter, 70) : 0;
        double strike = s.t >= p.strike && s.t < p.freeze ? 0.6 * strikePulse(s) : 0;
        return Math.min(1.3, (base + charge + strike) * s.out(p.shatter, 40) + shatter) * s.master;
    }

    double backLevel(Stage s) {
        Phases p = s.p;
        double level = s.in(p.riseFrom + p.rise * 0.1, p.rise * 0.75) * s.out(p.shatter + 4, 50);
        if (s.t >= p.chargeFrom && s.t < p.shatter) {
            level *= 1 + 0.35 * Stage.clamp01((s.t - p.chargeFrom) / (p.strike - p.chargeFrom));
        }
        return level;
    }

    double eyeLevel(Stage s) {
        Phases p = s.p;
        if (s.t < p.eyes - 6) {
            return 0;
        }
        double age = s.t - (p.eyes - 6);
        double lock = s.t >= p.lock ? 0.7 * Math.exp(-(s.t - p.lock) / 16.0) : 0;
        return Stage.smooth(age / 10.0) * (1 + 0.8 * Math.exp(-age / 14.0) + lock);
    }

    double strikePulse(Stage s) {
        return s.t >= s.p.strike && s.t < s.p.freeze ? ClimaxPart.strokeLight(s.t - s.p.strike) : 0;
    }

    double bladeLevel(Stage s) {
        Phases p = s.p;
        double out = p.drawFrom + p.draw * (g.drawFree - 0.1);
        if (s.t < out) {
            return 0;
        }
        if (s.t < p.chargeFrom) {
            return 0.35 + 0.25 * Stage.smooth((s.t - out) / 200.0);
        }
        double charge = Stage.clamp01((s.t - p.chargeFrom) / (p.strike - p.chargeFrom));
        return 0.6 + 0.4 * charge + 0.08 * Math.sin(s.at * 0.7);
    }

    double charge(Stage s) {
        Phases p = s.p;
        return s.t >= p.chargeFrom && s.t < p.shatter + 10 ? Stage.clamp01((s.t - p.chargeFrom) / (p.strike - p.chargeFrom)) : 0;
    }

    private void glows(Stage s) {
        Phases p = s.p;
        double level = bladeLevel(s) * s.master;
        if (level > 0.01 && s.t < p.shatter) {
            int n = 18;
            double[] pts = new double[n * 3];
            float[] w = new float[n];
            int[] c = new int[n];
            float[] wc = new float[n];
            int[] cc = new int[n];
            double charge = charge(s);
            boolean struck = s.t >= p.strike;
            double hit = struck ? ClimaxPart.struck(Math.min(s.t, p.freeze) - p.strike) : 0;
            double shown = Stage.clamp01((s.t - (p.drawFrom + p.draw * 0.2)) / Math.max(1.0, p.draw * (g.drawFree - 0.2)));
            if (Armour.SPIRIT) {
                shown = Stage.clamp01((pulled - g.guardY * GhostPart.KATANA) / Math.max(0.1, (g.tipY - g.guardY) * GhostPart.KATANA));
            }
            if (shown <= 0.02) {
                return;
            }
            for (int i = 0; i < n; i++) {
                double u = (0.08 + 0.94 * i / (n - 1.0)) * shown;
                blade(s, pose, u, grow, tmp);
                pts[i * 3] = tmp[0];
                pts[i * 3 + 1] = tmp[1];
                pts[i * 3 + 2] = tmp[2];
                double edge = Math.min(1, Math.min(i, n - 1 - i) / 2.5);
                w[i] = (float) (s.scale * (1.5 + 1.6 * charge + 1.6 * hit + 1.5 * flash) * (0.5 + 0.5 * edge));
                c[i] = Stage.argb(JADE, 0.42 * level * (0.4 + 0.6 * edge));
                wc[i] = (float) (s.scale * (0.3 + 0.4 * charge + 0.4 * hit));
                cc[i] = Stage.argb(struck ? 0xF4FFFA : PALE, Math.min(1, level * (0.55 + 0.45 * charge)) * (0.4 + 0.6 * edge));
            }
            s.d.ribbon(FxTex.STREAK_SOFT, pts, n, w, c, 0.02f, 0, FxStyle.GLOW.layer(L_GLOW));
            s.d.ribbon(FxTex.STREAK, pts, n, wc, cc, 0.02f, (float) (s.at * 0.05), FxStyle.GLOW.layer(L_GLOW).intensity(1.4f));
            s.d.glowPoint(tip[0], tip[1], tip[2], 2.2f, Stage.argb(JADE, level));
        }
    }

    private void drawMoment(Stage s) {
        Phases p = s.p;
        drawFlash = 0;
        double freeAt = p.drawFrom + p.draw * g.drawFree;
        double age = s.t - freeAt;
        if (age < -40 || age > 120) {
            return;
        }
        FxStyle st = FxStyle.GLOW.layer(L_GLOW + 1);
        if (age > -26 && age < 30) {
            int n = 24;
            double[] pts = new double[n * 3];
            float[] w = new float[n], wc = new float[n];
            int[] c = new int[n], cc = new int[n];
            double fade = Stage.smooth((age + 26) / 8.0) * (1 - Stage.smooth((age - 6) / 24.0)) * s.master;
            for (int i = 0; i < n; i++) {
                double back = (n - 1 - i) * 1.1;
                float[][] then = poseAt(s, Math.min(s.t, freeAt + 6) - back, Math.min(s.at, freeAt + 6) - back);
                blade(s, then, 1.0, grow, tmp);
                pts[i * 3] = tmp[0];
                pts[i * 3 + 1] = tmp[1];
                pts[i * 3 + 2] = tmp[2];
                double k = i / (n - 1.0);
                w[i] = (float) (s.scale * (1.0 + 5.0 * k * k));
                c[i] = Stage.argb(JADE, 0.55 * fade * k);
                wc[i] = (float) (s.scale * (0.25 + 0.9 * k));
                cc[i] = Stage.argb(WHITE, 0.9 * fade * k * k);
            }
            s.d.ribbon(FxTex.STREAK_SOFT, pts, n, w, c, 0.01f, 0, st);
            s.d.ribbon(FxTex.STREAK, pts, n, wc, cc, 0.01f, 0, st.intensity(1.5f));
        }
        if (age > -4 && age < 22) {
            double u = 0.06 + 0.98 * Stage.smooth((age + 4) / 18.0);
            double level = Math.sin(Math.PI * Stage.clamp01((age + 4) / 26.0)) * s.master;
            drawFlash = Math.max(drawFlash, level);
            blade(s, pose, u, grow, tmp);
            double size = s.scale * (1.6 + 1.4 * level);
            s.d.billboard(FxTex.GLOW_CORE, tmp[0], tmp[1], tmp[2], (float) size, (float) size, 0,
                    Stage.argb(WHITE, level), st.intensity(2.2f));
            s.d.billboard(FxTex.GLOW_SOFT, tmp[0], tmp[1], tmp[2], (float) size * 4, (float) size * 4, 0,
                    Stage.argb(JADE, 0.6 * level), st);
            s.d.billboard(FLARE, tmp[0], tmp[1], tmp[2], (float) (size * 14), (float) (size * 0.5), 0,
                    Stage.argb(PALE, 0.8 * level), st.intensity(1.3f));
            s.d.billboard(FLARE, tmp[0], tmp[1], tmp[2], (float) (size * 0.4), (float) (size * 6), 0,
                    Stage.argb(PALE, 0.5 * level), st);
            s.d.glowPoint(tmp[0], tmp[1], tmp[2], 5f, Stage.argb(PALE, level));
        }
        if (age > 0 && age < 60) {
            float[][] atFree = g.pose(p, freeAt);
            blade(s, atFree, 1.0, grow, tmp3);
            int n = s.count(46);
            double sec = age / 20.0;
            for (int i = 0; i < n; i++) {
                double h1 = Stage.hash(i * 7 + 901), h2 = Stage.hash(i * 7 + 902), h3 = Stage.hash(i * 7 + 903);
                double life = 0.8 + 1.6 * h3;
                if (sec > life) {
                    continue;
                }
                double th = h1 * Math.PI * 2, el = (h2 - 0.3) * 1.6;
                double speed = s.scale * (8 + 14 * h3);
                double x = tmp3[0] + Math.cos(th) * Math.cos(el) * speed * sec;
                double y = tmp3[1] + Math.sin(el) * speed * sec - s.scale * 9 * sec * sec;
                double z = tmp3[2] + Math.sin(th) * Math.cos(el) * speed * sec;
                double fade = (1 - sec / life) * s.master;
                double size = s.scale * (0.18 + 0.22 * h2);
                s.d.billboard(FxTex.GLOW_CORE, x, y, z, (float) size, (float) size, 0,
                        Stage.argb(h1 > 0.55 ? WHITE : PALE, fade), st.intensity(1.8f));
            }
        }
    }

    void point(Stage s, float[][] pose, int part, double[] local, double grow, double[] out) {
        float[] f = pose[part];
        if (f == null || local == null) {
            s.figure(0, 30, 0, grow, out);
            return;
        }
        double k = part == BlockyGiant.HEAD ? GhostPart.HEAD : 1;
        BlockyGiant.rotate(f[3], f[4], f[5], f[6], local[0] * k, local[1] * k, local[2] * k, tmp2);
        s.figure(f[0] + tmp2[0], f[1] + tmp2[1], f[2] + tmp2[2], grow, out);
    }

    void blade(Stage s, float[][] pose, double u, double grow, double[] out) {
        blade(s, pose, u, grow, s.t >= s.p.shatter, out);
    }

    void blade(Stage s, float[][] pose, double u, double grow, boolean stub, double[] out) {
        float[] k = pose[BlockyGiant.KATANA];
        if (k == null) {
            s.figure(0, 40, 0, grow, out);
            return;
        }
        double guard = g == null ? 1.44 : g.guardY;
        double reach = (stub ? (g == null ? 7.49 : g.stubY) : (g == null ? 19.22 : g.tipY)) - guard;
        double curve = stub ? (g == null ? 0.31 : g.stubZ) : (g == null ? 3.29 : g.tipZ);
        BlockyGiant.rotate(k[3], k[4], k[5], k[6], 0, (guard + reach * u) * GhostPart.KATANA, curve * u * u * GhostPart.KATANA, tmp2);
        s.figure(k[0] + tmp2[0], k[1] + tmp2[1], k[2] + tmp2[2], grow, out);
    }

    double grow() {
        return grow;
    }
}
