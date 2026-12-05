package dev.scrollsmp.fx.render;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public final class FxDraw {
    public interface VertexSink {
        void vertex(float x, float y, float z, float u, float v, int rgba);
    }

    public record Batch(FxStyle style, FxTex tex, int firstVertex, int vertexCount) {
    }

    public record GlowPoint(double x, double y, double z, float radiusDeg, int argb) {
    }

    private double camX, camY, camZ;
    private float fx, fy, fz, ux, uy, uz, lx, ly, lz;
    private float farRadius = 1000f;
    private double flowX, flowY, flowZ, flowPerBlock = 1, flowTime;

    private float[] vx = new float[4096], vy = new float[4096], vz = new float[4096], vu = new float[4096], vv = new float[4096];
    private int[] vc = new int[4096];
    private int vertexCount;

    private FxStyle[] itemStyle = new FxStyle[512];
    private FxTex[] itemTex = new FxTex[512];
    private int[] itemFirst = new int[512];
    private int[] itemCount = new int[512];
    private float[] itemDist = new float[512];
    private int items;

    private final List<GlowPoint> glowPoints = new ArrayList<>();
    private final List<Batch> batches = new ArrayList<>();
    private Integer[] order = new Integer[512];

    public void begin(double x, double y, double z, float fwdX, float fwdY, float fwdZ, float upX, float upY, float upZ,
                      float leftX, float leftY, float leftZ, float farRadius) {
        camX = x;
        camY = y;
        camZ = z;
        fx = fwdX;
        fy = fwdY;
        fz = fwdZ;
        ux = upX;
        uy = upY;
        uz = upZ;
        lx = leftX;
        ly = leftY;
        lz = leftZ;
        this.farRadius = farRadius;
        vertexCount = 0;
        items = 0;
        glowPoints.clear();
        batches.clear();
    }

    public float farRadius() {
        return farRadius;
    }

    public void flow(double originX, double originY, double originZ, double perBlock, double time) {
        flowX = originX;
        flowY = originY;
        flowZ = originZ;
        flowPerBlock = perBlock;
        flowTime = time;
    }

    public float[] flowUniform() {
        return new float[]{(float) (camX - flowX), (float) (camY - flowY), (float) (camZ - flowZ), (float) flowPerBlock,
                (float) flowTime};
    }

    public boolean isEmpty() {
        return items == 0;
    }

    public List<GlowPoint> glowPoints() {
        return glowPoints;
    }

    public void quad(FxTex tex, double cx, double cy, double cz, float rx, float ry, float rz, float upx, float upy,
                     float upz, int argb, FxStyle style) {
        quadUv(tex, cx, cy, cz, rx, ry, rz, upx, upy, upz, 0, 0, 1, 1, argb, style);
    }

    public void quadUv(FxTex tex, double cx, double cy, double cz, float rx, float ry, float rz, float upx, float upy,
                       float upz, float u0, float v0, float u1, float v1, int argb, FxStyle style) {
        if (alpha(argb) == 0 || style.a() <= 0) {
            return;
        }
        int first = vertexCount;
        put(cx - rx + upx, cy - ry + upy, cz - rz + upz, u0, v0, argb);
        put(cx - rx - upx, cy - ry - upy, cz - rz - upz, u0, v1, argb);
        put(cx + rx - upx, cy + ry - upy, cz + rz - upz, u1, v1, argb);
        put(cx + rx + upx, cy + ry + upy, cz + rz + upz, u1, v0, argb);
        item(style, tex, first, distance(cx, cy, cz));
    }

    public void billboard(FxTex tex, double cx, double cy, double cz, float halfW, float halfH, float rotation, int argb,
                          FxStyle style) {
        float c = (float) Math.cos(rotation), s = (float) Math.sin(rotation);
        float rx = -lx, ry = -ly, rz = -lz;
        float ax = (rx * c + ux * s) * halfW, ay = (ry * c + uy * s) * halfW, az = (rz * c + uz * s) * halfW;
        float bx = (-rx * s + ux * c) * halfH, by = (-ry * s + uy * c) * halfH, bz = (-rz * s + uz * c) * halfH;
        quad(tex, cx, cy, cz, ax, ay, az, bx, by, bz, argb, style);
    }

    public void billboardMirrored(FxTex tex, double cx, double cy, double cz, float halfW, float halfH, float rotation,
                                  int argb, FxStyle style, boolean quarter) {
        float c = (float) Math.cos(rotation), s = (float) Math.sin(rotation);
        float rx = -lx, ry = -ly, rz = -lz;
        float ax = (rx * c + ux * s) * halfW, ay = (ry * c + uy * s) * halfW, az = (rz * c + uz * s) * halfW;
        float bx = (-rx * s + ux * c) * halfH, by = (-ry * s + uy * c) * halfH, bz = (-rz * s + uz * c) * halfH;
        quadMirrored(tex, cx, cy, cz, ax, ay, az, bx, by, bz, argb, style, quarter);
    }

    public void quadMirrored(FxTex tex, double cx, double cy, double cz, float ax, float ay, float az, float bx, float by,
                             float bz, int argb, FxStyle style, boolean quarter) {
        float hax = ax * 0.5f, hay = ay * 0.5f, haz = az * 0.5f;
        if (!quarter) {
            quadUv(tex, cx - hax, cy - hay, cz - haz, hax, hay, haz, bx, by, bz, 0, 0, 1, 1, argb, style);
            quadUv(tex, cx + hax, cy + hay, cz + haz, hax, hay, haz, bx, by, bz, 1, 0, 0, 1, argb, style);
            return;
        }
        float hbx = bx * 0.5f, hby = by * 0.5f, hbz = bz * 0.5f;
        quadUv(tex, cx - hax + hbx, cy - hay + hby, cz - haz + hbz, hax, hay, haz, hbx, hby, hbz, 0, 0, 1, 1, argb, style);
        quadUv(tex, cx + hax + hbx, cy + hay + hby, cz + haz + hbz, hax, hay, haz, hbx, hby, hbz, 1, 0, 0, 1, argb, style);
        quadUv(tex, cx - hax - hbx, cy - hay - hby, cz - haz - hbz, hax, hay, haz, hbx, hby, hbz, 0, 1, 1, 0, argb, style);
        quadUv(tex, cx + hax - hbx, cy + hay - hby, cz + haz - hbz, hax, hay, haz, hbx, hby, hbz, 1, 1, 0, 0, argb, style);
    }

    public void ribbon(FxTex tex, double[] points, int count, float[] widths, int[] colors, float uPerBlock,
                       float uOffset, FxStyle style) {
        if (count < 2) {
            return;
        }
        int first = vertexCount;
        double[] side = new double[count * 3];
        double[] u = new double[count];
        double length = 0;
        for (int i = 0; i < count; i++) {
            int a = Math.max(0, i - 1), b = Math.min(count - 1, i + 1);
            double tx = points[b * 3] - points[a * 3], ty = points[b * 3 + 1] - points[a * 3 + 1],
                    tz = points[b * 3 + 2] - points[a * 3 + 2];
            double px = points[i * 3] - camX, py = points[i * 3 + 1] - camY, pz = points[i * 3 + 2] - camZ;
            double sx = ty * pz - tz * py, sy = tz * px - tx * pz, sz = tx * py - ty * px;
            double len = Math.sqrt(sx * sx + sy * sy + sz * sz);
            if (len < 1e-9) {
                sx = -lx;
                sy = -ly;
                sz = -lz;
                len = 1;
            }
            sx /= len;
            sy /= len;
            sz /= len;
            double tv = Math.sqrt((tx * tx + ty * ty + tz * tz) * (px * px + py * py + pz * pz));
            if (i > 0 && tv > 0 && len / tv < 0.12) {
                sx = side[(i - 1) * 3];
                sy = side[(i - 1) * 3 + 1];
                sz = side[(i - 1) * 3 + 2];
            }
            if (i > 0) {
                double px0 = side[(i - 1) * 3], py0 = side[(i - 1) * 3 + 1], pz0 = side[(i - 1) * 3 + 2];
                if (sx * px0 + sy * py0 + sz * pz0 < 0) {
                    sx = -sx;
                    sy = -sy;
                    sz = -sz;
                }
            }
            side[i * 3] = sx;
            side[i * 3 + 1] = sy;
            side[i * 3 + 2] = sz;
            if (i > 0) {
                length += Math.sqrt(sq(points[i * 3] - points[(i - 1) * 3]) + sq(points[i * 3 + 1] - points[(i - 1) * 3 + 1])
                        + sq(points[i * 3 + 2] - points[(i - 1) * 3 + 2]));
            }
            u[i] = uOffset + length * uPerBlock;
        }
        double mx = 0, my = 0, mz = 0;
        for (int i = 0; i < count - 1; i++) {
            int j = i + 1;
            if (alpha(colors[i]) == 0 && alpha(colors[j]) == 0) {
                continue;
            }
            double hi = widths[i] * 0.5, hj = widths[j] * 0.5;
            put(points[i * 3] + side[i * 3] * hi, points[i * 3 + 1] + side[i * 3 + 1] * hi,
                    points[i * 3 + 2] + side[i * 3 + 2] * hi, (float) u[i], 0, colors[i]);
            put(points[i * 3] - side[i * 3] * hi, points[i * 3 + 1] - side[i * 3 + 1] * hi,
                    points[i * 3 + 2] - side[i * 3 + 2] * hi, (float) u[i], 1, colors[i]);
            put(points[j * 3] - side[j * 3] * hj, points[j * 3 + 1] - side[j * 3 + 1] * hj,
                    points[j * 3 + 2] - side[j * 3 + 2] * hj, (float) u[j], 1, colors[j]);
            put(points[j * 3] + side[j * 3] * hj, points[j * 3 + 1] + side[j * 3 + 1] * hj,
                    points[j * 3 + 2] + side[j * 3 + 2] * hj, (float) u[j], 0, colors[j]);
        }
        for (int i = 0; i < count; i++) {
            mx += points[i * 3];
            my += points[i * 3 + 1];
            mz += points[i * 3 + 2];
        }
        if (vertexCount > first) {
            item(style, tex, first, distance(mx / count, my / count, mz / count));
        }
    }

    public void beam(FxTex tex, double x0, double y0, double z0, double x1, double y1, double z1, float width,
                     int colorStart, int colorEnd, int segments, float vPerBlock, float vOffset, FxStyle style) {
        segments = Math.max(1, segments);
        int first = vertexCount;
        double ax = x1 - x0, ay = y1 - y0, az = z1 - z0;
        double length = Math.sqrt(ax * ax + ay * ay + az * az);
        double[] prev = null;
        for (int i = 0; i <= segments; i++) {
            double t = (double) i / segments;
            double px = x0 + ax * t, py = y0 + ay * t, pz = z0 + az * t;
            double vxw = px - camX, vyw = py - camY, vzw = pz - camZ;
            double sx = ay * vzw - az * vyw, sy = az * vxw - ax * vzw, sz = ax * vyw - ay * vxw;
            double len = Math.sqrt(sx * sx + sy * sy + sz * sz);
            if (len < 1e-9) {
                sx = -lx;
                sy = -ly;
                sz = -lz;
                len = 1;
            }
            double w = width * 0.5 / len;
            int color = lerpColor(colorStart, colorEnd, (float) t);
            float v = (float) (vOffset + length * t * vPerBlock);
            double[] cur = {px - sx * w, py - sy * w, pz - sz * w, px + sx * w, py + sy * w, pz + sz * w, v, color};
            if (prev != null && (alpha((int) prev[7]) != 0 || alpha(color) != 0)) {
                put(prev[0], prev[1], prev[2], 0, (float) prev[6], (int) prev[7]);
                put(cur[0], cur[1], cur[2], 0, v, color);
                put(cur[3], cur[4], cur[5], 1, v, color);
                put(prev[3], prev[4], prev[5], 1, (float) prev[6], (int) prev[7]);
            }
            prev = cur;
        }
        if (vertexCount > first) {
            item(style, tex, first, distance(x0 + ax * 0.5, y0 + ay * 0.5, z0 + az * 0.5));
        }
    }

    public void quads(FxTex tex, double[] xyz, float[] uv, int[] colors, int quadCount, FxStyle style) {
        int first = vertexCount;
        double mx = 0, my = 0, mz = 0;
        for (int q = 0; q < quadCount; q++) {
            boolean any = false;
            for (int k = 0; k < 4; k++) {
                any |= alpha(colors[q * 4 + k]) != 0;
            }
            for (int k = 0; k < 4; k++) {
                int i = q * 4 + k;
                mx += xyz[i * 3];
                my += xyz[i * 3 + 1];
                mz += xyz[i * 3 + 2];
                if (any) {
                    put(xyz[i * 3], xyz[i * 3 + 1], xyz[i * 3 + 2], uv[i * 2], uv[i * 2 + 1], colors[i]);
                }
            }
        }
        if (vertexCount > first) {
            int n = quadCount * 4;
            item(style, tex, first, distance(mx / n, my / n, mz / n));
        }
    }

    public void glowPoint(double x, double y, double z, float radiusDeg, int argb) {
        glowPoints.add(new GlowPoint(x, y, z, radiusDeg, argb));
    }

    public List<Batch> build(VertexSink sink) {
        batches.clear();
        if (items == 0) {
            return batches;
        }
        Map<Integer, Boolean> mixed = new HashMap<>();
        for (int i = 0; i < items; i++) {
            if (!itemStyle[i].blend().light()) {
                mixed.put(itemStyle[i].layer(), Boolean.TRUE);
            }
        }
        if (order.length < items) {
            order = new Integer[items * 2];
        }
        for (int i = 0; i < items; i++) {
            order[i] = i;
        }
        Arrays.sort(order, 0, items, (a, b) -> {
            int la = itemStyle[a].layer(), lb = itemStyle[b].layer();
            if (la != lb) {
                return Integer.compare(la, lb);
            }
            if (mixed.containsKey(la)) {
                int byDistance = Float.compare(itemDist[b], itemDist[a]);
                return byDistance != 0 ? byDistance : Integer.compare(a, b);
            }
            int byTex = itemTex[a].path().compareTo(itemTex[b].path());
            if (byTex != 0) {
                return byTex;
            }
            int byStyle = Integer.compare(itemStyle[a].hashCode(), itemStyle[b].hashCode());
            return byStyle != 0 ? byStyle : Integer.compare(a, b);
        });
        int written = 0;
        FxStyle runStyle = null;
        FxTex runTex = null;
        int runFirst = 0;
        for (int k = 0; k < items; k++) {
            int i = order[k];
            if (!itemStyle[i].equals(runStyle) || !itemTex[i].equals(runTex)) {
                if (runStyle != null && written > runFirst) {
                    batches.add(new Batch(runStyle, runTex, runFirst, written - runFirst));
                }
                runStyle = itemStyle[i];
                runTex = itemTex[i];
                runFirst = written;
            }
            int end = itemFirst[i] + itemCount[i];
            for (int v = itemFirst[i]; v < end; v++) {
                sink.vertex(vx[v], vy[v], vz[v], vu[v], vv[v], vc[v]);
            }
            written += itemCount[i];
        }
        if (runStyle != null && written > runFirst) {
            batches.add(new Batch(runStyle, runTex, runFirst, written - runFirst));
        }
        return batches;
    }

    public int vertexCount() {
        return vertexCount;
    }

    private void put(double x, double y, double z, float u, float v, int argb) {
        if (vertexCount == vx.length) {
            int n = vx.length * 2;
            vx = Arrays.copyOf(vx, n);
            vy = Arrays.copyOf(vy, n);
            vz = Arrays.copyOf(vz, n);
            vu = Arrays.copyOf(vu, n);
            vv = Arrays.copyOf(vv, n);
            vc = Arrays.copyOf(vc, n);
        }
        double rx = x - camX, ry = y - camY, rz = z - camZ;
        double d = Math.sqrt(rx * rx + ry * ry + rz * rz);
        if (d > farRadius) {
            double k = farRadius / d;
            rx *= k;
            ry *= k;
            rz *= k;
        }
        vx[vertexCount] = (float) rx;
        vy[vertexCount] = (float) ry;
        vz[vertexCount] = (float) rz;
        vu[vertexCount] = u;
        vv[vertexCount] = v;
        vc[vertexCount] = ((argb >> 16) & 0xFF) | (((argb >> 8) & 0xFF) << 8) | ((argb & 0xFF) << 16) | (argb & 0xFF000000);
        vertexCount++;
    }

    private void item(FxStyle style, FxTex tex, int first, float dist) {
        if (items == itemStyle.length) {
            int n = items * 2;
            itemStyle = Arrays.copyOf(itemStyle, n);
            itemTex = Arrays.copyOf(itemTex, n);
            itemFirst = Arrays.copyOf(itemFirst, n);
            itemCount = Arrays.copyOf(itemCount, n);
            itemDist = Arrays.copyOf(itemDist, n);
        }
        itemStyle[items] = style;
        itemTex[items] = tex;
        itemFirst[items] = first;
        itemCount[items] = vertexCount - first;
        itemDist[items] = dist;
        items++;
    }

    private float distance(double x, double y, double z) {
        return (float) Math.sqrt(sq(x - camX) + sq(y - camY) + sq(z - camZ));
    }

    private static double sq(double v) {
        return v * v;
    }

    private static int alpha(int argb) {
        return argb >>> 24;
    }

    public static int lerpColor(int c0, int c1, float t) {
        t = t < 0 ? 0 : t > 1 ? 1 : t;
        int a = Math.round((c0 >>> 24) + ((c1 >>> 24) - (c0 >>> 24)) * t);
        int r = Math.round(((c0 >> 16) & 0xFF) + (((c1 >> 16) & 0xFF) - ((c0 >> 16) & 0xFF)) * t);
        int g = Math.round(((c0 >> 8) & 0xFF) + (((c1 >> 8) & 0xFF) - ((c0 >> 8) & 0xFF)) * t);
        int b = Math.round((c0 & 0xFF) + ((c1 & 0xFF) - (c0 & 0xFF)) * t);
        return (a << 24) | (r << 16) | (g << 8) | b;
    }

    public static int argb(float a, float r, float g, float b) {
        return (clamp255(a) << 24) | (clamp255(r) << 16) | (clamp255(g) << 8) | clamp255(b);
    }

    public static int withAlpha(int rgb, float a) {
        return (clamp255(a) << 24) | (rgb & 0xFFFFFF);
    }

    private static int clamp255(float v) {
        int i = Math.round(v * 255f);
        return i < 0 ? 0 : i > 255 ? 255 : i;
    }
}
