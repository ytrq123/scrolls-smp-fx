package dev.scrollsmp.fx.shattering;

import dev.scrollsmp.fx.render.FxBlend;
import dev.scrollsmp.fx.render.FxDepth;
import dev.scrollsmp.fx.render.FxDraw;
import dev.scrollsmp.fx.render.FxStyle;
import dev.scrollsmp.fx.render.FxTex;
import java.util.Arrays;
import java.util.Random;

final class GhostPart {
    static final int JADE = 0x3DFFA8, PALE = 0xCFFFEA, WHITE = 0xF4FFFA, FLAME = 0x38F58C, MID = 0x12C46C, DEEP = 0x045C32;
    static final int SMOKE_DARK = 0x03120C, SMOKE_MID = 0x0D4634, SMOKE_GREEN = 0x0B5230, SMOKE_LIT = 0x2A9C72;
    static final FxTex NOISE = new FxTex("show/ghost_noise", true);
    static final double KATANA = 1.8;
    static final double HEAD = 1.3;
    static final double[] EYE_R = {2.2, 5.95, -7.0}, EYE_L = {-2.2, 5.95, -7.0};
    static final double[] MOUTH = {0, 2.1, -5.7}, CREST_TIP = {6.11, 23.6, -7.26};

    static final int L_SOLID = -83, L_BACK = -82, L_FIRE_BACK = -78, L_SMOKE = -76, L_SHELL = -70, L_FIRE = -68,
            L_ARMOUR = -67, L_MASK = -66, L_SPARK = -64, L_EYES = -62;
    private static final FxStyle FIRE_BACK = new FxStyle(FxBlend.FIRE, FxDepth.TEST, L_FIRE_BACK, true, 1, 1, 1, 1);
    private static final FxStyle FIRE_FRONT = new FxStyle(FxBlend.FIRE, FxDepth.TEST, L_FIRE, true, 1, 1, 1, 1);
    private static final FxStyle SHELL = new FxStyle(FxBlend.FIRE, FxDepth.TEST, L_SHELL, true, 1, 1, 1, 1);
    private static final FxStyle SMOKE = new FxStyle(FxBlend.SMOKE, FxDepth.TEST, L_SMOKE, false, 1, 1, 1, 1);
    private static final FxStyle FIRE_TOP = new FxStyle(FxBlend.FIRE, FxDepth.TEST, L_EYES, true, 1, 1, 1, 1);

    static final int FIRE_HIGH = 3000, SMOKE_HIGH = 600, SPARKS_HIGH = 1600;
    private static final int MAX_FIRE = FIRE_HIGH * 3 / 2, MAX_SMOKE = SMOKE_HIGH * 3 / 2, MAX_SPARKS = SPARKS_HIGH * 3 / 2;

    private static final int K_BODY = 0, K_CREST = 1, K_HELM = 2, K_SHOULDER = 3, K_HAND = 4, K_BEARD = 5, K_TAIL = 6,
            K_EYE = 7, K_BLADE = 8, K_ARM = 9, K_HIP = 10, K_CAPE = 11, K_PLUME = 12, K_BREATH = 13;
    private static final double[] SHARE = {0.24, 0.0, 0.03, 0.12, 0.09, 0.02, 0.19, 0.0, 0.03, 0.17, 0.06, 0.05, 0.0, 0.0};
    private static final double[] UP = {2.2, 1.3, 3.0, 3.6, 2.6, 0.8, 0.5, 4.2, 2.0, 2.6, 1.6, 2.4, 5.5, 1.0};
    private static final double[] LIFE0 = {0.9, 0.45, 1.0, 1.0, 0.9, 0.9, 1.2, 0.45, 0.5, 0.9, 1.0, 1.1, 0.8, 0.45};
    private static final double[] LIFE1 = {1.8, 1.05, 2.0, 2.1, 1.8, 1.7, 2.4, 0.95, 1.1, 1.9, 2.0, 2.4, 1.7, 1.0};
    private static final double[] WIDE = {1.0, 1.05, 1.0, 1.15, 0.9, 0.75, 1.25, 0.42, 0.55, 1.0, 1.15, 1.3, 1.25, 1.0};
    private static final double[] GLOW = {0.26, 0.3, 0.17, 0.26, 0.3, 0.17, 0.3, 0.5, 0.3, 0.32, 0.26, 0.22, 0.3, 0.26};
    private static final double SET_OUT_SPREAD = 0.6;
    private static final double VORTEX_Y = 24, VORTEX_R = 22;
    private static final int VORTEX_ARMS = 5;

    private final BlockyGiant g;
    private final GiantMesh mesh;

    private final byte[] aPart = new byte[MAX_FIRE], aKind = new byte[MAX_FIRE];
    private final float[] aLoc = new float[MAX_FIRE * 3], aNrm = new float[MAX_FIRE * 3], aArrive = new float[MAX_FIRE],
            aRnd = new float[MAX_FIRE];
    private final byte[] sPart = new byte[MAX_SMOKE];
    private final float[] sLoc = new float[MAX_SMOKE * 3], sArrive = new float[MAX_SMOKE], sRnd = new float[MAX_SMOKE],
            sLit = new float[MAX_SMOKE];
    private final float[] fPos = new float[MAX_FIRE * 3], fNrm = new float[MAX_FIRE * 3], qPos = new float[MAX_SMOKE * 3];
    private final double[][] frame = new double[BlockyGiant.PARTS.length][];

    private final float[] px = new float[MAX_FIRE], py = new float[MAX_FIRE], pz = new float[MAX_FIRE];
    private final float[] vx = new float[MAX_FIRE], vy = new float[MAX_FIRE], vz = new float[MAX_FIRE];
    private final float[] age = new float[MAX_FIRE], life = new float[MAX_FIRE];
    private final boolean[] alive = new boolean[MAX_FIRE], back = new boolean[MAX_FIRE], stream = new boolean[MAX_FIRE],
            blown = new boolean[MAX_FIRE];
    private final float[] ux = new float[MAX_SMOKE], uy = new float[MAX_SMOKE], uz = new float[MAX_SMOKE];
    private final float[] uvx = new float[MAX_SMOKE], uvy = new float[MAX_SMOKE], uvz = new float[MAX_SMOKE];
    private final float[] uAge = new float[MAX_SMOKE], uLife = new float[MAX_SMOKE];
    private final boolean[] uFree = new boolean[MAX_SMOKE];
    private final float[] kx = new float[MAX_SPARKS], ky = new float[MAX_SPARKS], kz = new float[MAX_SPARKS];
    private final float[] kvx = new float[MAX_SPARKS], kvy = new float[MAX_SPARKS], kvz = new float[MAX_SPARKS];
    private final float[] kAge = new float[MAX_SPARKS], kLife = new float[MAX_SPARKS];
    private int sparks;

    private int fire, smoke;
    private float lead;
    private static final double STEP_TICKS = 1.0;
    private double lastAt = Double.NaN;
    private boolean burst;
    private double burstAge;
    private final double[] blast = new double[3];
    private final Random rng = new Random(101);

    private double cV0 = -0.5, cVortex, cStorm, cLit;
    private double cForm, cEyes, cMask, cBlade, cRaise, cCharge, cSec, cRiseSec = 26, cRoar, cHits, cStroke;
    private boolean cStrike;
    private double cTurnC = 1, cTurnS;
    private final double[] bladeFig = new double[8 * 3];

    private float katanaLo = -6, katanaHi = 19;
    private final double bladeMid = 0, bladeHalf = 0.95;
    private int[] maskPiece, maskQuads, katanaQuads;
    private float[] pieceCentre, pieceSpin;
    private static final int PIECES = 72;

    private final Quads backQ = new Quads(), frontQ = new Quads(), smokeQ = new Quads(), sparkQ = new Quads(), auraQ = new Quads(), topQ = new Quads(), mistQ = new Quads(), stormQ = new Quads();
    private final Tris solidT = new Tris(), glowT = new Tris(), maskT = new Tris();
    private final Quads skinQ = new Quads();
    private final Bolts bolts = new Bolts();
    private final Armour armour = new Armour();
    private double[] wp = new double[0];
    private float[] wn = new float[0];
    private final double[] t1 = new double[3], t2 = new double[3], t3 = new double[3];

    GhostPart(BlockyGiant g, GiantMesh mesh) {
        this.g = g;
        this.mesh = mesh;
        scatter();
        maskPieces();
        maskQuads = quadsOf(mesh.mask);
        katanaQuads = quadsOf(mesh.katanaGhost);
        GiantMesh.Part k = mesh.katanaGhost;
        if (k != null) {
            katanaLo = Float.MAX_VALUE;
            katanaHi = -Float.MAX_VALUE;
            for (int i = 0; i < k.vertices; i++) {
                katanaLo = Math.min(katanaLo, k.pos[i * 3 + 1]);
                katanaHi = Math.max(katanaHi, k.pos[i * 3 + 1]);
            }
        }
    }

    static java.util.List<FxTex> textures(GiantMesh mesh) {
        java.util.List<FxTex> all = new java.util.ArrayList<>(java.util.List.of(NOISE));
        all.add(ClimaxPart.RING);
        return all;
    }

    private void scatter() {
        Random r = new Random(20261204L);
        int kinds = SHARE.length;
        java.util.List<int[]>[] tris = new java.util.List[kinds];
        java.util.List<Double>[] areas = new java.util.List[kinds];
        for (int k = 0; k < kinds; k++) {
            tris[k] = new java.util.ArrayList<>();
            areas[k] = new java.util.ArrayList<>();
        }
        int[] parts = {BlockyGiant.HEAD, BlockyGiant.CHEST, BlockyGiant.R_ARM, BlockyGiant.L_ARM, BlockyGiant.R_FORE,
                BlockyGiant.L_FORE, BlockyGiant.HIP};
        for (int part : parts) {
            GiantMesh.Part m = mesh.parts[part];
            if (m == null) {
                continue;
            }
            for (int t = 0; t < m.triangles; t++) {
                int kind = kindOf(part, m.centre[t * 3], m.centre[t * 3 + 1], m.centre[t * 3 + 2]);
                if (kind < 0) {
                    continue;
                }
                double area = area(m, t);
                if (kind == K_HIP) {
                    area *= Stage.clamp01((m.centre[t * 3 + 1] + 3.0) / 6.0);
                }
                if (area > 1e-7) {
                    tris[kind].add(new int[]{part, t});
                    areas[kind].add((areas[kind].isEmpty() ? 0 : areas[kind].get(areas[kind].size() - 1)) + area);
                }
            }
        }
        double[] cumulative = new double[kinds];
        double sum = 0;
        for (int k = 0; k < kinds; k++) {
            boolean has = k == K_TAIL || k == K_EYE || k == K_BLADE || k >= K_CAPE || !tris[k].isEmpty();
            sum += has ? SHARE[k] : 0;
            cumulative[k] = sum;
        }
        for (int i = 0; i < MAX_FIRE; i++) {
            double pick = r.nextDouble() * sum;
            int kind = 0;
            while (kind < kinds - 1 && cumulative[kind] < pick) {
                kind++;
            }
            aKind[i] = (byte) kind;
            aRnd[i] = r.nextFloat();
            double height;
            if (kind == K_TAIL) {
                aPart[i] = -1;
                float v = (float) Math.pow(r.nextDouble(), 0.8);
                aLoc[i * 3] = (float) (r.nextDouble() * Math.PI * 2);
                aLoc[i * 3 + 1] = v;
                aLoc[i * 3 + 2] = r.nextFloat();
                height = 13.5 - 22.5 * v;
            } else if (kind == K_EYE) {
                aPart[i] = BlockyGiant.HEAD;
                double[] e = r.nextBoolean() ? EYE_R : EYE_L;
                aLoc[i * 3] = (float) (e[0] + (r.nextDouble() - 0.5) * 2.2);
                aLoc[i * 3 + 1] = (float) (e[1] + (r.nextDouble() - 0.5) * 0.3 + 0.2 * Math.signum(e[0]) * (aLoc[i * 3] - e[0]));
                aLoc[i * 3 + 2] = (float) (e[2] - 0.2);
                aNrm[i * 3] = (float) (Math.signum(e[0]) * 0.55);
                aNrm[i * 3 + 1] = 0.35f;
                aNrm[i * 3 + 2] = -0.75f;
                height = 30;
            } else if (kind == K_BLADE) {
                aPart[i] = BlockyGiant.KATANA;
                aLoc[i * 3] = r.nextFloat() - 0.5f;
                aLoc[i * 3 + 1] = r.nextFloat();
                aLoc[i * 3 + 2] = r.nextFloat() - 0.5f;
                height = 30;
            } else if (kind == K_CAPE) {
                aPart[i] = -2;
                aLoc[i * 3] = r.nextFloat() * 2 - 1;
                aLoc[i * 3 + 1] = (float) Math.pow(r.nextDouble(), 1.3);
                aLoc[i * 3 + 2] = r.nextFloat();
                height = 25 - 16 * aLoc[i * 3 + 1];
            } else if (kind == K_PLUME || kind == K_BREATH) {
                aPart[i] = BlockyGiant.HEAD;
                double side = r.nextBoolean() ? 1 : -1;
                double[] at = kind == K_PLUME ? CREST_TIP : MOUTH;
                double spread = kind == K_PLUME ? 0.7 : 3.0;
                aLoc[i * 3] = (float) (at[0] * side + (r.nextDouble() - 0.5) * spread);
                aLoc[i * 3 + 1] = (float) (at[1] + (r.nextDouble() - 0.5) * 0.8);
                aLoc[i * 3 + 2] = (float) (at[2] + (r.nextDouble() - 0.5) * 0.5);
                aNrm[i * 3] = (float) (kind == K_PLUME ? 0.2 * side : (r.nextDouble() - 0.5) * 0.5);
                aNrm[i * 3 + 1] = kind == K_PLUME ? 1f : -0.8f;
                aNrm[i * 3 + 2] = kind == K_PLUME ? 0f : -0.6f;
                height = kind == K_PLUME ? 47 : 30;
            } else {
                int[] pt = null;
                for (int tries = 0; tries < 8; tries++) {
                    pt = tris[kind].get(search(areas[kind], r.nextDouble() * areas[kind].get(areas[kind].size() - 1)));
                    sample(mesh.parts[pt[0]], pt[1], r, aLoc, i, aNrm, i * 3, 0);
                    if (aNrm[i * 3 + 1] > -0.2) {
                        break;
                    }
                }
                aPart[i] = (byte) pt[0];
                height = standY(pt[0], aLoc[i * 3 + 1]);
            }
            aArrive[i] = (float) (0.30 + 0.50 * Stage.clamp01((height + 9) / 56.0) + 0.06 * r.nextDouble());
        }
        int[] smokeKinds = {K_BODY, K_BODY, K_SHOULDER, K_ARM, K_HAND, K_HIP, K_TAIL, K_BODY, K_CAPE};
        double[] smokeShare = {0.18, 0.20, 0.15, 0.11, 0.08, 0.04, 0.09, 0.03, 0.12};
        float[] n = new float[3];
        for (int i = 0; i < MAX_SMOKE; i++) {
            double pick = r.nextDouble();
            int k = 0;
            while (k < smokeKinds.length - 1 && pick > smokeShare[k]) {
                pick -= smokeShare[k];
                k++;
            }
            int kind = smokeKinds[k];
            if (kind != K_TAIL && kind != K_CAPE && tris[kind].isEmpty()) {
                kind = K_TAIL;
            }
            sRnd[i] = r.nextFloat();
            double height;
            if (kind == K_CAPE) {
                sPart[i] = -2;
                sLoc[i * 3] = r.nextFloat() * 2 - 1;
                sLoc[i * 3 + 1] = r.nextFloat();
                sLoc[i * 3 + 2] = r.nextFloat();
                sLit[i] = 0.5f + 0.4f * r.nextFloat();
                height = 25 - 16 * sLoc[i * 3 + 1];
            } else if (kind == K_TAIL) {
                sPart[i] = -1;
                float v = (float) Math.pow(r.nextDouble(), 0.9);
                sLoc[i * 3] = (float) (r.nextDouble() * Math.PI * 2);
                sLoc[i * 3 + 1] = v;
                sLoc[i * 3 + 2] = r.nextFloat() * 0.7f;
                sLit[i] = 0.25f + 0.3f * r.nextFloat();
                height = 13.5 - 22.5 * v;
            } else {
                int[] pt = tris[kind].get(search(areas[kind], r.nextDouble() * areas[kind].get(areas[kind].size() - 1)));
                GiantMesh.Part m = mesh.parts[pt[0]];
                sPart[i] = (byte) pt[0];
                sample(m, pt[1], r, sLoc, i, n, 0, 0.3 + 0.9 * r.nextDouble());
                height = standY(pt[0], sLoc[i * 3 + 1]);
                sLit[i] = (float) Stage.clamp01(0.3 + 0.3 * n[2] + 0.6 * n[1]);
            }
            sArrive[i] = (float) (0.30 + 0.50 * Stage.clamp01((height + 9) / 56.0) + 0.05 * r.nextDouble());
        }
    }

    private static int kindOf(int part, double x, double y, double z) {
        if (part == BlockyGiant.HEAD) {
            if (Armour.SPIRIT && !Armour.GLASS) {
                return y > 8.0 ? K_PLUME : y > 2.5 && z < -3.0 ? -1 : K_HELM;
            }
            if (z < -6.6 && y > 8.6) {
                return Armour.GLASS ? -1 : K_CREST;
            }
            double blob = Stage.sq(x / 5.3) + Stage.sq((y - 4.6) / 4.1) + Stage.sq((z - 0.4) / 5.1);
            if (blob > 0.88 && blob < 1.12 || Math.hypot(x, z - 0.1) < 2.9 && y < 2.0) {
                return -1;
            }
            if (z < -3.4 && y < 0.9 && Math.abs(x) < 3.8) {
                return K_BEARD;
            }
            if (z < -3.0 && Math.abs(x) < 4.9 && y >= 0.9 && y < 7.5 && !(y > 6.7 && z < -6.3)) {
                return -1;
            }
            return K_HELM;
        }
        if (part == BlockyGiant.CHEST) {
            return Math.abs(x) > 5.6 ? K_SHOULDER : K_BODY;
        }
        if (part == BlockyGiant.R_ARM || part == BlockyGiant.L_ARM) {
            return K_ARM;
        }
        if (part == BlockyGiant.R_FORE || part == BlockyGiant.L_FORE) {
            return K_HAND;
        }
        return y > -3.0 ? K_HIP : -1;
    }

    private double standY(int part, double localY) {
        float[] f = g.stand[part];
        return (f == null ? 20 : f[1]) + localY;
    }

    private static double area(GiantMesh.Part m, int t) {
        int a = m.tri[t * 3] * 3, b = m.tri[t * 3 + 1] * 3, c = m.tri[t * 3 + 2] * 3;
        double e1x = m.pos[b] - m.pos[a], e1y = m.pos[b + 1] - m.pos[a + 1], e1z = m.pos[b + 2] - m.pos[a + 2];
        double e2x = m.pos[c] - m.pos[a], e2y = m.pos[c + 1] - m.pos[a + 1], e2z = m.pos[c + 2] - m.pos[a + 2];
        double nx = e1y * e2z - e1z * e2y, ny = e1z * e2x - e1x * e2z, nz = e1x * e2y - e1y * e2x;
        return 0.5 * Math.sqrt(nx * nx + ny * ny + nz * nz);
    }

    private static int search(java.util.List<Double> cumulative, double value) {
        int lo = 0, hi = cumulative.size() - 1;
        while (lo < hi) {
            int mid = (lo + hi) >>> 1;
            if (cumulative.get(mid) < value) {
                lo = mid + 1;
            } else {
                hi = mid;
            }
        }
        return lo;
    }

    private static void sample(GiantMesh.Part m, int t, Random r, float[] loc, int i, float[] nrm, int o, double inset) {
        double u = r.nextDouble(), v = r.nextDouble();
        if (u + v > 1) {
            u = 1 - u;
            v = 1 - v;
        }
        double w = 1 - u - v;
        int a = m.tri[t * 3] * 3, b = m.tri[t * 3 + 1] * 3, c = m.tri[t * 3 + 2] * 3;
        double nx = m.nrm[a] * w + m.nrm[b] * u + m.nrm[c] * v, ny = m.nrm[a + 1] * w + m.nrm[b + 1] * u + m.nrm[c + 1] * v,
                nz = m.nrm[a + 2] * w + m.nrm[b + 2] * u + m.nrm[c + 2] * v;
        double nl = Math.sqrt(nx * nx + ny * ny + nz * nz) + 1e-9;
        nrm[o] = (float) (nx / nl);
        nrm[o + 1] = (float) (ny / nl);
        nrm[o + 2] = (float) (nz / nl);
        loc[i * 3] = (float) (m.pos[a] * w + m.pos[b] * u + m.pos[c] * v - nrm[o] * inset);
        loc[i * 3 + 1] = (float) (m.pos[a + 1] * w + m.pos[b + 1] * u + m.pos[c + 1] * v - nrm[o + 1] * inset);
        loc[i * 3 + 2] = (float) (m.pos[a + 2] * w + m.pos[b + 2] * u + m.pos[c + 2] * v - nrm[o + 2] * inset);
    }

    private static int[] quadsOf(GiantMesh.Part m) {
        if (m == null || m.triangles % 2 != 0) {
            return null;
        }
        int[] out = new int[m.triangles * 2];
        for (int q = 0; q < m.triangles / 2; q++) {
            int o = q * 6;
            int a = -1, d = -1;
            for (int k = 0; k < 3; k++) {
                int v = m.tri[o + k], w = m.tri[o + 3 + k];
                if (v != m.tri[o + 3] && v != m.tri[o + 4] && v != m.tri[o + 5]) {
                    a = k;
                }
                if (w != m.tri[o] && w != m.tri[o + 1] && w != m.tri[o + 2]) {
                    d = k;
                }
            }
            if (a < 0 || d < 0) {
                return null;
            }
            out[q * 4] = m.tri[o + a];
            out[q * 4 + 1] = m.tri[o + (a + 1) % 3];
            out[q * 4 + 2] = m.tri[o + 3 + d];
            out[q * 4 + 3] = m.tri[o + (a + 2) % 3];
        }
        return out;
    }

    private void maskPieces() {
        GiantMesh.Part m = mesh.mask;
        if (m == null) {
            return;
        }
        Random r = new Random(77);
        pieceCentre = new float[PIECES * 3];
        pieceSpin = new float[PIECES * 4];
        for (int k = 0; k < PIECES; k++) {
            pieceCentre[k * 3] = (float) ((r.nextDouble() - 0.5) * 9.4);
            pieceCentre[k * 3 + 1] = (float) (0.2 + r.nextDouble() * 7.2);
            pieceCentre[k * 3 + 2] = -5f;
            double ax = r.nextDouble() - 0.5, ay = r.nextDouble() - 0.5, az = r.nextDouble() - 0.5;
            double al = Math.sqrt(ax * ax + ay * ay + az * az) + 1e-9;
            pieceSpin[k * 4] = (float) (ax / al);
            pieceSpin[k * 4 + 1] = (float) (ay / al);
            pieceSpin[k * 4 + 2] = (float) (az / al);
            pieceSpin[k * 4 + 3] = (float) (1.5 + 4.5 * r.nextDouble());
        }
        maskPiece = new int[m.triangles];
        for (int t = 0; t < m.triangles; t++) {
            double best = Double.MAX_VALUE;
            for (int k = 0; k < PIECES; k++) {
                double d = Stage.sq(m.centre[t * 3] - pieceCentre[k * 3]) + Stage.sq(m.centre[t * 3 + 1] - pieceCentre[k * 3 + 1]);
                if (d < best) {
                    best = d;
                    maskPiece[t] = k;
                }
            }
        }
    }

    private void context(Stage s, double t, double at) {
        Phases p = s.p;
        cSec = at / 20.0;
        cTurnC = s.tc;
        cTurnS = s.ts;
        cForm = (t - p.riseFrom) / (double) p.rise;
        cRiseSec = Math.max(1, p.rise) / 20.0;
        cEyes = Stage.smooth((t - p.riseFrom) / 16.0);
        cLit = Stage.smooth((cForm - 0.93) / 0.07);
        cMask = Stage.smooth((t - (p.riseFrom + 0.52 * p.rise)) / (0.2 * p.rise));
        cV0 = (p.vortexFrom - p.riseFrom) / (double) Math.max(1, p.rise);
        cVortex = Stage.smooth((t - p.vortexFrom) / Math.max(1.0, p.vortexIn));
        double from = p.drawFrom + p.draw * 0.10, free = p.drawFrom + p.draw * g.drawFree;
        cBlade = t < from ? 0 : 1.04 * Stage.smooth((t - from) / Math.max(1, free - from));
        armour.sheathed = 1 - Stage.smooth((t - from) / 8.0);
        cRaise = t >= p.raiseFrom && t < p.chargeFrom ? Math.sin(Math.PI * Stage.clamp01((t - p.raiseFrom) / p.raise)) : 0;
        cCharge = t >= p.chargeFrom && t < p.shatter ? Stage.clamp01((t - p.chargeFrom) / Math.max(1.0, p.strike - p.chargeFrom)) : 0;
        cStrike = t >= p.strike && t < p.shatter;
        double gather = p.raiseFrom + 0.55 * p.raise;
        cStorm = t >= p.shatter ? 0 : Stage.clamp01((t - gather) / Math.max(1.0, p.strike + 60 - gather));
        cRoar = GiantPart.roarAt(p, t);
        cHits = t >= p.strike && t < p.shatter ? ClimaxPart.struck(Math.min(t, p.freeze) - p.strike) : 0;
        cStroke = t >= p.strike && t < p.freeze ? ClimaxPart.strokeLight(t - p.strike) : 0;
    }

    private void frames(float[][] pose) {
        for (int part = 0; part < frame.length; part++) {
            float[] f = pose[part];
            if (f == null) {
                frame[part] = null;
                continue;
            }
            double[] m = frame[part] == null ? new double[15] : frame[part];
            double qx = f[3], qy = f[4], qz = f[5], qw = f[6];
            m[0] = 1 - 2 * (qy * qy + qz * qz);
            m[1] = 2 * (qx * qy - qz * qw);
            m[2] = 2 * (qx * qz + qy * qw);
            m[3] = 2 * (qx * qy + qz * qw);
            m[4] = 1 - 2 * (qx * qx + qz * qz);
            m[5] = 2 * (qy * qz - qx * qw);
            m[6] = 2 * (qx * qz - qy * qw);
            m[7] = 2 * (qy * qz + qx * qw);
            m[8] = 1 - 2 * (qx * qx + qy * qy);
            m[9] = f[0];
            m[10] = f[1];
            m[11] = f[2];
            boolean sword = part >= BlockyGiant.SAYA;
            double k = part == BlockyGiant.KATANA ? KATANA : 1;
            m[12] = (sword ? g.swordX : 1) * k;
            m[13] = (sword ? g.swordY : 1) * k;
            m[14] = (sword ? g.swordZ : 1) * k;
            if (part == BlockyGiant.KATANA && mesh.katanaGhost != null) {
                m[12] = m[13] = m[14] = KATANA;
            }
            if (part == BlockyGiant.HEAD) {
                m[12] = m[13] = m[14] = HEAD;
            }
            if (f.length > 7) {
                m[13] *= f[7];
            }
            frame[part] = m;
        }
    }

    private void bladePoint(double u, double[] out) {
        double[] m = frame[BlockyGiant.KATANA];
        if (m == null) {
            out[0] = 0;
            out[1] = 40;
            out[2] = 0;
            return;
        }
        double y = (g.guardY + (g.tipY - g.guardY) * u) * KATANA, z = g.tipZ * u * u * KATANA;
        out[0] = m[9] + m[1] * y + m[2] * z;
        out[1] = m[10] + m[4] * y + m[5] * z;
        out[2] = m[11] + m[7] * y + m[8] * z;
    }

    private void tail(double theta0, double v, double jitter, double[] out, double[] normal) {
        double[] hip = frame[BlockyGiant.HIP];
        double hx = hip == null ? 0 : hip[9], hy = hip == null ? 12 : hip[10], hz = hip == null ? 0.4 : hip[11];
        double y = hy + 1.5 - 11.5 * v;
        double r = (6.6 * Math.pow(1 - v, 1.5) + 0.5) * (0.72 + 0.28 * jitter);
        double twist = theta0 + 3.2 * v * v + cSec * (0.28 + 0.5 * v);
        double cx = hx + Math.sin(cSec * 0.5 + v * 2.2) * 1.4 * v, cz = hz + Math.cos(cSec * 0.37 + v * 1.7) * 1.0 * v;
        out[0] = cx + Math.cos(twist) * r;
        out[1] = y;
        out[2] = cz + Math.sin(twist) * r * 0.85;
        if (normal != null) {
            normal[0] = Math.cos(twist);
            normal[1] = -0.25;
            normal[2] = Math.sin(twist);
        }
    }

    private void cape(double across, double down, double[] out, double[] normal) {
        double[] chest = frame[BlockyGiant.CHEST];
        double cx = chest == null ? 0 : chest[9], cy = chest == null ? 17 : chest[10], cz = chest == null ? 0.4 : chest[11];
        out[0] = cx + across * (12.5 + 6.5 * down) + 0.9 * Math.sin(cSec * 0.7 + down * 2.5 + across) * down;
        out[1] = cy + 8.6 - 13.5 * down - 1.2 * across * across * (1 - down) + 0.5 * Math.sin(cSec * 0.9 + across * 3) * down;
        out[2] = cz + 2.6 + 4.2 * down + 1.3 * Math.sin(cSec * 1.1 + across * 2.6 + down * 3.1) * down;
        if (normal != null) {
            normal[0] = 0.35 * across;
            normal[1] = 0.25;
            normal[2] = 1;
        }
    }

    private static double broad(double x) {
        return 1 + (GiantPart.SHOULDERS / 8.7) * Stage.smooth((Math.abs(x) - 2.5) / 5.0);
    }

    private void anchors() {
        for (int i = 0; i < fire; i++) {
            int part = aPart[i];
            if (part < 0) {
                if (part == -2) {
                    cape(aLoc[i * 3], aLoc[i * 3 + 1], t1, t2);
                } else {
                    tail(aLoc[i * 3], aLoc[i * 3 + 1], aLoc[i * 3 + 2], t1, t2);
                }
                fPos[i * 3] = (float) t1[0];
                fPos[i * 3 + 1] = (float) t1[1];
                fPos[i * 3 + 2] = (float) t1[2];
                fNrm[i * 3] = (float) t2[0];
                fNrm[i * 3 + 1] = (float) t2[1];
                fNrm[i * 3 + 2] = (float) t2[2];
                continue;
            }
            double[] m = frame[part];
            if (m == null) {
                fPos[i * 3 + 1] = -999;
                continue;
            }
            if (aKind[i] == K_BLADE) {
                bladePoint(aLoc[i * 3 + 1], t1);
                double side = bladeMid + (aLoc[i * 3] < 0 ? -1 : 1) * bladeHalf * (0.9 + 0.5 * Math.abs(aLoc[i * 3 + 2]));
                fPos[i * 3] = (float) (t1[0] + m[2] * side);
                fPos[i * 3 + 1] = (float) (t1[1] + m[5] * side);
                fPos[i * 3 + 2] = (float) (t1[2] + m[8] * side);
                fNrm[i * 3] = (float) m[1];
                fNrm[i * 3 + 1] = (float) m[4];
                fNrm[i * 3 + 2] = (float) m[7];
                continue;
            }
            double x = aLoc[i * 3] * m[12], y = aLoc[i * 3 + 1] * m[13], z = aLoc[i * 3 + 2] * m[14];
            if (part == BlockyGiant.CHEST) {
                x *= broad(x);
            }
            fPos[i * 3] = (float) (m[9] + m[0] * x + m[1] * y + m[2] * z);
            fPos[i * 3 + 1] = (float) (m[10] + m[3] * x + m[4] * y + m[5] * z);
            fPos[i * 3 + 2] = (float) (m[11] + m[6] * x + m[7] * y + m[8] * z);
            double nx = aNrm[i * 3], ny = aNrm[i * 3 + 1], nz = aNrm[i * 3 + 2];
            fNrm[i * 3] = (float) (m[0] * nx + m[1] * ny + m[2] * nz);
            fNrm[i * 3 + 1] = (float) (m[3] * nx + m[4] * ny + m[5] * nz);
            fNrm[i * 3 + 2] = (float) (m[6] * nx + m[7] * ny + m[8] * nz);
        }
        for (int i = 0; i < smoke; i++) {
            int part = sPart[i];
            if (part < 0) {
                if (part == -2) {
                    cape(sLoc[i * 3], sLoc[i * 3 + 1], t1, null);
                    t1[2] += 0.8;
                } else {
                    tail(sLoc[i * 3], sLoc[i * 3 + 1], sLoc[i * 3 + 2], t1, null);
                }
                qPos[i * 3] = (float) t1[0];
                qPos[i * 3 + 1] = (float) t1[1];
                qPos[i * 3 + 2] = (float) t1[2];
                continue;
            }
            double[] m = frame[part];
            if (m == null) {
                qPos[i * 3 + 1] = -999;
                continue;
            }
            double x = sLoc[i * 3] * m[12], y = sLoc[i * 3 + 1] * m[13], z = sLoc[i * 3 + 2] * m[14];
            if (part == BlockyGiant.CHEST) {
                x *= broad(x);
            }
            qPos[i * 3] = (float) (m[9] + m[0] * x + m[1] * y + m[2] * z);
            qPos[i * 3 + 1] = (float) (m[10] + m[3] * x + m[4] * y + m[5] * z);
            qPos[i * 3 + 2] = (float) (m[11] + m[6] * x + m[7] * y + m[8] * z);
        }
        for (int k = 0; k < 8; k++) {
            bladePoint(0.08 + 0.92 * k / 7.0, t1);
            bladeFig[k * 3] = t1[0];
            bladeFig[k * 3 + 1] = t1[1];
            bladeFig[k * 3 + 2] = t1[2];
        }
    }

    private void reset() {
        Arrays.fill(alive, false);
        Arrays.fill(blown, false);
        Arrays.fill(uFree, false);
        for (int i = 0; i < MAX_FIRE; i++) {
            age[i] = 0;
            life[i] = rng.nextFloat() * 1.6f;
        }
        for (int i = 0; i < MAX_SMOKE; i++) {
            ux[i] = Float.NaN;
            uAge[i] = 0;
        }
        sparks = 0;
        burst = false;
        burstAge = 0;
    }

    private void step(Stage s, GiantPart gp, double t, double at, double dt) {
        context(s, t, at);
        frames(gp.poseAt(s, t, at));
        anchors();
        if (!burst && t >= s.p.shatter) {
            blowApart();
        }
        if (burst) {
            burstAge += dt;
        }
        float fdt = (float) dt;
        double drag = Math.exp(-(burst ? 1.25 : 0.9) * dt);
        double sec = cSec;
        for (int i = 0; i < fire; i++) {
            age[i] += fdt;
            if (age[i] >= life[i]) {
                if (burst) {
                    alive[i] = false;
                    continue;
                }
                spawn(i);
                continue;
            }
            if (!alive[i]) {
                continue;
            }
            double x = px[i], y = py[i], z = pz[i];
            double share = age[i] / life[i];
            int kind = aKind[i];
            double r6 = aRnd[i] * 6.283;
            double amp = blown[i] ? 9 + 8 * aRnd[i] : stream[i] ? 1.2 : 2.2 + 3.6 * share;
            double ax = Math.sin(y * 0.42 + sec * 1.3 + r6) + Math.cos(z * 0.55 - sec * 0.9) + 0.6 * Math.sin(y * 1.1 - sec * 2.1 + r6);
            double ay = Math.sin(z * 0.38 + sec * 1.1) + Math.cos(x * 0.47 + sec * 0.7 + r6) * 0.7;
            double az = Math.sin(x * 0.40 - sec * 1.0 + r6) + Math.cos(y * 0.50 + sec * 0.8) + 0.6 * Math.sin(x * 1.0 + sec * 1.7);
            ax *= amp;
            ay = ay * amp * 0.6 + (blown[i] ? 1.5 : stream[i] ? 0 : kind == K_TAIL ? 0.8 : 3.2);
            az *= amp;
            if (!blown[i] && cCharge > 0 && (kind == K_HAND || kind == K_ARM || kind == K_SHOULDER || kind == K_BLADE
                    || kind == K_BODY && aRnd[i] < 0.5)) {
                int k = (int) (aRnd[i] * 7.99) * 3;
                double pull = cCharge * (kind == K_BODY ? 3.0 : 7.0);
                ax += (bladeFig[k] - x) * pull;
                ay += (bladeFig[k + 1] - y) * pull;
                az += (bladeFig[k + 2] - z) * pull;
            }
            vx[i] = (float) ((vx[i] + ax * dt) * drag);
            vy[i] = (float) ((vy[i] + ay * dt) * drag);
            vz[i] = (float) ((vz[i] + az * dt) * drag);
            px[i] += vx[i] * fdt;
            py[i] += vy[i] * fdt;
            pz[i] += vz[i] * fdt;
        }
        double follow = 1 - Math.exp(-dt / 0.32);
        for (int i = 0; i < smoke; i++) {
            if (uFree[i]) {
                uAge[i] += fdt;
                double d = Math.exp(-0.9 * dt);
                uvx[i] *= d;
                uvy[i] = (float) (uvy[i] * d + 0.6 * dt);
                uvz[i] *= d;
                ux[i] += uvx[i] * fdt;
                uy[i] += uvy[i] * fdt;
                uz[i] += uvz[i] * fdt;
                continue;
            }
            double r6 = sRnd[i] * 6.283;
            double tx = qPos[i * 3] + Math.sin(sec * 0.7 + r6) * 0.7, ty = qPos[i * 3 + 1] + Math.sin(sec * 0.53 + r6 * 2) * 0.6 + 0.3,
                    tz = qPos[i * 3 + 2] + Math.cos(sec * 0.61 + r6 * 3) * 0.7;
            if (Float.isNaN(ux[i])) {
                ux[i] = (float) tx;
                uy[i] = (float) ty;
                uz[i] = (float) tz;
            } else {
                ux[i] += (tx - ux[i]) * follow;
                uy[i] += (ty - uy[i]) * follow;
                uz[i] += (tz - uz[i]) * follow;
            }
        }
        double sd = Math.exp(-1.5 * dt);
        for (int i = 0; i < sparks; i++) {
            kAge[i] += fdt;
            if (kAge[i] >= kLife[i]) {
                continue;
            }
            double r6 = (i * 0.61803) % 1.0 * 6.283;
            kvx[i] = (float) ((kvx[i] + Math.sin(ky[i] * 0.3 + r6 + sec * 2) * 14 * dt) * sd);
            kvy[i] = (float) ((kvy[i] - 5.0 * dt) * sd);
            kvz[i] = (float) ((kvz[i] + Math.cos(kx[i] * 0.3 + r6 - sec * 2) * 14 * dt) * sd);
            kx[i] += kvx[i] * fdt;
            ky[i] += kvy[i] * fdt;
            kz[i] += kvz[i] * fdt;
        }
    }

    private void spawn(int i) {
        int kind = aKind[i];
        float r1 = rng.nextFloat(), r2 = rng.nextFloat(), r3 = rng.nextFloat();
        age[i] = 0;
        blown[i] = false;
        stream[i] = false;
        double arrive = aArrive[i];
        boolean there = cForm >= arrive;
        double setOut = cV0 * (1 - SET_OUT_SPREAD * aRnd[i]);
        if (fPos[i * 3 + 1] < -900 || cForm < setOut || kind == K_EYE && cEyes < 0.05 || kind == K_BREATH && cRoar < 0.1
                || kind == K_BLADE && (cBlade <= 0.01 || aLoc[i * 3 + 1] > cBlade + 0.12 && cBlade < 1)) {
            alive[i] = false;
            life[i] = 0.04f + 0.1f * r1;
            return;
        }
        alive[i] = true;
        double ax = fPos[i * 3], ay = fPos[i * 3 + 1], az = fPos[i * 3 + 2];
        double nx = fNrm[i * 3], ny = fNrm[i * 3 + 1], nz = fNrm[i * 3 + 2];
        if (!there) {
            double transit = Math.max(0.05, arrive - setOut);
            double u = (cForm - setOut) / transit;
            streamAt(i, ax, ay, az, u, t1);
            streamAt(i, ax, ay, az, Math.min(1, u + 0.02), t2);
            double per = 0.02 * transit * cRiseSec;
            px[i] = (float) (t1[0] + (r1 - 0.5) * 0.9);
            py[i] = (float) (t1[1] + (r2 - 0.5) * 0.9);
            pz[i] = (float) (t1[2] + (r3 - 0.5) * 0.9);
            vx[i] = (float) ((t2[0] - t1[0]) / per);
            vy[i] = (float) ((t2[1] - t1[1]) / per);
            vz[i] = (float) ((t2[2] - t1[2]) / per);
            life[i] = 0.8f + 0.7f * r1;
            stream[i] = true;
            back[i] = t1[2] * cTurnC - t1[0] * cTurnS > 0.4;
            return;
        }
        double flare = 1 + 0.55 * cRaise + 0.5 * cCharge + (cStrike ? 0.8 : 0);
        double out = 0.5 + 1.3 * r1, up = UP[kind] * (0.6 + 0.8 * r2) * flare;
        px[i] = (float) (ax + nx * 0.15 + (r3 - 0.5) * 0.5);
        py[i] = (float) (ay + ny * 0.15 + (r1 - 0.5) * 0.5);
        pz[i] = (float) (az + nz * 0.15 + (r2 - 0.5) * 0.5);
        vx[i] = (float) (nx * out);
        vy[i] = (float) (ny * out * 0.6 + up);
        vz[i] = (float) (nz * out);
        if (kind == K_TAIL) {
            vx[i] += (float) (-nz * 3.4);
            vz[i] += (float) (nx * 3.4);
        } else if (kind == K_BLADE) {
            double speed = 3 + 9 * cCharge;
            vx[i] = (float) (nx * speed + (r1 - 0.5) * 1.5);
            vy[i] = (float) (ny * speed + (r2 - 0.5) * 1.5);
            vz[i] = (float) (nz * speed + (r3 - 0.5) * 1.5);
        } else if (kind == K_BREATH) {
            double speed = (14 + 20 * r1) * (0.5 + 0.5 * cRoar);
            vx[i] = (float) (nx * speed + (r2 - 0.5) * 7);
            vy[i] = (float) (ny * speed + (r3 - 0.5) * 5);
            vz[i] = (float) (nz * speed);
        }
        life[i] = (float) ((LIFE0[kind] + (LIFE1[kind] - LIFE0[kind]) * r3) / (0.7 + 0.3 * flare));
        back[i] = kind == K_CAPE || kind != K_EYE && kind != K_BLADE && kind != K_BREATH && kind != K_PLUME
                && nz * cTurnC - nx * cTurnS > 0.12;
    }

    private void streamAt(int i, double ax, double ay, double az, double u, double[] out) {
        u = Stage.clamp01(u);
        int arm = i % VORTEX_ARMS;
        double ring = 0.15 + 0.85 * Math.sqrt(aRnd[(i * 7 + 3) % aRnd.length]);
        double radius = VORTEX_R * (0.35 + 0.65 * cVortex) * ring;
        double th = arm * (Math.PI * 2 / VORTEX_ARMS) + 2.6 * Math.log(ring) + 0.35 * (aRnd[(i * 13 + 5) % aRnd.length] - 0.5)
                + cSec * 0.8;
        double ox = Math.cos(th) * radius, oy = VORTEX_Y + Math.sin(th) * radius * 0.7, oz = 0.4 + 3.5 * (1 - ring);
        double close = Stage.smooth((u - 0.6) / 0.4);
        out[0] = ox + (ax - ox) * close;
        out[1] = oy + (ay - oy) * close;
        out[2] = oz + (az - oz) * close;
    }

    private void blowApart() {
        burst = true;
        burstAge = 0;
        double[] chest = frame[BlockyGiant.CHEST];
        double hx = chest == null ? 0 : chest[9], hy = chest == null ? 20 : chest[10] + 4, hz = chest == null ? 0 : chest[11];
        blast[0] = hx + (bladeFig[9] - hx) * 0.4;
        blast[1] = hy + (bladeFig[10] - hy) * 0.4;
        blast[2] = hz + (bladeFig[11] - hz) * 0.4;
        for (int i = 0; i < fire; i++) {
            if (!alive[i]) {
                continue;
            }
            float r1 = rng.nextFloat(), r2 = rng.nextFloat();
            double dx = px[i] - blast[0], dy = py[i] - blast[1], dz = pz[i] - blast[2];
            double dl = Math.sqrt(dx * dx + dy * dy + dz * dz) + 0.5;
            double speed = (16 + 44 * r1 * r1) * (0.6 + 6.0 / (6.0 + dl));
            vx[i] += (float) (dx / dl * speed + (r2 - 0.5) * 8);
            vy[i] += (float) (dy / dl * speed + 5 + (r1 - 0.5) * 8);
            vz[i] += (float) (dz / dl * speed * 0.8 + (rng.nextFloat() - 0.5) * 8);
            age[i] = 0;
            life[i] = 0.5f + 1.2f * r2 * r2;
            blown[i] = true;
            stream[i] = false;
        }
        for (int i = 0; i < smoke; i++) {
            if (Float.isNaN(ux[i])) {
                continue;
            }
            float r1 = rng.nextFloat(), r2 = rng.nextFloat();
            double dx = ux[i] - blast[0], dy = uy[i] - blast[1], dz = uz[i] - blast[2];
            double dl = Math.sqrt(dx * dx + dy * dy + dz * dz) + 0.5;
            double speed = 6 + 18 * r1;
            uvx[i] = (float) (dx / dl * speed);
            uvy[i] = (float) (dy / dl * speed + 2);
            uvz[i] = (float) (dz / dl * speed * 0.7);
            uFree[i] = true;
            uAge[i] = 0;
            uLife[i] = 0.5f + 0.7f * r2;
        }
        sparks = Math.min(MAX_SPARKS, fire == 0 ? 0 : fire * SPARKS_HIGH / FIRE_HIGH);
        for (int i = 0; i < sparks; i++) {
            int from = rng.nextInt(fire);
            float r1 = rng.nextFloat(), r2 = rng.nextFloat();
            double x = fPos[from * 3], y = fPos[from * 3 + 1], z = fPos[from * 3 + 2];
            if (y < -900) {
                x = blast[0];
                y = blast[1];
                z = blast[2];
            }
            double dx = x - blast[0] + (rng.nextFloat() - 0.5) * 6, dy = y - blast[1] + (rng.nextFloat() - 0.5) * 6 + 2,
                    dz = z - blast[2] + (rng.nextFloat() - 0.5) * 6;
            double dl = Math.sqrt(dx * dx + dy * dy + dz * dz) + 0.01;
            double speed = 26 + 120 * r1 * r1 * r1 + 30 * r2;
            kx[i] = (float) x;
            ky[i] = (float) y;
            kz[i] = (float) z;
            kvx[i] = (float) (dx / dl * speed);
            kvy[i] = (float) (dy / dl * speed);
            kvz[i] = (float) (dz / dl * speed * 0.8);
            kAge[i] = -0.02f * rng.nextFloat();
            kLife[i] = 0.7f + 1.8f * r2 * r2;
        }
    }

    void draw(Stage s, GiantPart gp, float[][] pose, double grow) {
        Phases p = s.p;
        fire = Math.min(MAX_FIRE, s.count(FIRE_HIGH));
        smoke = Math.min(MAX_SMOKE, s.count(SMOKE_HIGH));
        double dAt = s.at - lastAt;
        boolean still = s.t >= p.freeze && s.t < p.shatter;
        if (Double.isNaN(lastAt) || dAt < -0.01 || dAt > 12) {
            reset();
            double from = Math.max(p.vortexFrom, s.at - 90);
            for (double at = from; at < s.at - 0.5; at += 1.0) {
                step(s, gp, at <= p.freeze ? at : at + (p.shatter - p.freeze), at, 0.05);
            }
            step(s, gp, s.t, s.at, 0.02);
        } else if (dAt >= STEP_TICKS || dAt > 0 && still) {
            int n = Math.max(1, (int) Math.ceil(dAt / 1.0));
            for (int k = 1; k <= n; k++) {
                double at = lastAt + dAt * k / n;
                step(s, gp, k == n ? s.t : at <= p.freeze ? at : at + (p.shatter - p.freeze), at, dAt / n / 20.0);
            }
        }
        if (dAt >= STEP_TICKS || dAt <= 0 || still || Double.isNaN(lastAt)) {
            lastAt = s.at;
        }
        lead = (float) Math.max(0, (s.at - lastAt) / 20.0);
        context(s, s.t, s.at);
        if (Armour.SPIRIT) {
            cBlade = gp.pulled <= 0 ? 0 : Math.min(1.04, 0.045 + (gp.pulled / KATANA - katanaLo) / Math.max(1e-3, katanaHi - katanaLo));
            cLit = Stage.smooth(cForm / 0.55);
        }
        frames(pose);
        double unit = s.scale * grow;
        s.d.flow(s.ax, s.ay, s.az, 1.0 / s.scale, s.at / 20.0);
        double flash = Math.max(gp.flash * 0.5, gp.white);
        backlight(s, gp, grow);
        storm(s, gp);
        katana(s, gp, unit, flash);
        if (cLit > 0 || burst) {
            if (Armour.SPIRIT) {
                double[] head = frame[BlockyGiant.HEAD];
                if (head != null) {
                    eyeAt[0] = head[9];
                    eyeAt[1] = head[10] + 6.0;
                    eyeAt[2] = head[11] - 5.0;
                }
            }
            fire(s, unit, flash);
            if (!Armour.SPIRIT) {
                smoke(s, unit);
            }
        }
        heart(s, gp, grow);
        double glow = Math.min(1.5, 0.25 * cEyes + 0.6 * cCharge + 0.5 * cHits + 0.6 * cStroke);
        armour.draw(s, frame, unit, cForm, burst ? burstAge : -1, blast, glow, flash, cSec, L_ARMOUR);
        mist(s, grow);
        eyes(s, gp, grow);
        arcs(s, unit);
        roarRing(s, gp, grow);
        sparkQ.n = 0;
        tipSparks(s, unit);
        sparks(s, unit);
        gp.present = burst ? Math.exp(-burstAge / 0.7) : Stage.clamp01((cForm - 0.1) / 0.8);
        gp.eyeVis = burst ? 0 : 1;
    }

    private void vortexEye(Stage s, double unit) {
        double level = cVortex * (1 - Stage.smooth((cForm - 0.35) / 0.4)) * s.master;
        if (level <= 0.005 || burst) {
            return;
        }
        world(s, unit, 0, VORTEX_Y, 2.5, t1);
        double pulse = 0.85 + 0.15 * Math.sin(cSec * 2.3);
        float big = (float) (unit * VORTEX_R * 1.3), core = (float) (unit * 4.5 * pulse);
        FxStyle st = FxStyle.GLOW.layer(L_BACK);
        s.d.billboard(FxTex.GLOW_SOFT, t1[0], t1[1], t1[2], big, big * 0.8f, 0, Stage.argb(JADE, 0.22 * level), st);
        s.d.billboard(FxTex.GLOW_SOFT, t1[0], t1[1], t1[2], core * 2.5f, core * 2.5f, 0, Stage.argb(JADE, 0.55 * level), st);
        s.d.billboard(FxTex.GLOW_CORE, t1[0], t1[1], t1[2], core, core, 0, Stage.argb(PALE, 0.8 * level), st.intensity(1.4f));
    }

    private void world(Stage s, double unit, double x, double y, double z, double[] out) {
        double sz = (z * s.tc - x * s.ts) * unit, sx = (x * s.tc + z * s.ts) * unit;
        out[0] = s.ax + s.fx * (s.dist + sz) - s.rx * sx;
        out[1] = s.ay + (y - s.levelPx) * unit;
        out[2] = s.az + s.fz * (s.dist + sz) - s.rz * sx;
    }

    private void backlight(Stage s, GiantPart gp, double grow) {
        if (Armour.SPIRIT) {
            double[] chest = frame[BlockyGiant.CHEST];
            double thin = gp.backLevel(s) * s.master * cLit;
            if (chest != null && thin > 0.01 && !burst) {
                s.figure(chest[9], chest[10] + 7.0, chest[11] + 4.0, grow, t2);
                float u = (float) s.scale;
                s.d.billboard(FxTex.GLOW_SOFT, t2[0], t2[1], t2[2], u * 46, u * 44, 0, Stage.argb(MID, Math.min(1, 0.16 * thin)),
                        FxStyle.GLOW.layer(L_BACK).bloom(false));
            }
            return;
        }
        if (burst) {
            return;
        }
        double level = gp.backLevel(s) * s.master * cLit * (Armour.SPIRIT ? 0.3 : 1);
        if (level <= 0.003) {
            return;
        }
        double sec = cSec;
        double flare = (cStrike ? 0.45 * gp.strikePulse(s) : 0) + 0.35 * cRaise + 0.4 * cCharge;
        double pulse = 0.93 + 0.07 * Math.sin(sec * 1.3);
        FxStyle st = FxStyle.GLOW.layer(L_BACK);
        double[] head = frame[BlockyGiant.HEAD];
        double hx = head == null ? 0 : head[9], hy = head == null ? 24 : head[10];
        float u = (float) s.scale;
        auraQ.n = 0;
        double ax = -s.rx * u, az = -s.rz * u;
        s.figure(hx * 0.5, hy + 2, 20, grow, t1);
        auraQ.quad(t1[0], t1[1], t1[2], ax * 46, 0, az * 46, 0, u * 40, 0, 2, 0, Stage.argb(MID, 0.5 * pulse));
        s.figure(hx * 0.5, hy + 5, 19, grow, t1);
        auraQ.quad(t1[0], t1[1], t1[2], ax * 27, 0, az * 27, 0, u * 26, 0, 2, 0, Stage.argb(JADE, 0.42 * pulse));
        double[] chest = frame[BlockyGiant.CHEST];
        double cx = chest == null ? 0 : chest[9], cy = chest == null ? hy - 12 : chest[10];
        double[][] flames = {{hx, hy + 27, 2.2, 10}, {hx - 5, hy + 23, 1.7, 7}, {hx + 5, hy + 23, 1.7, 7},
                {cx - 17, cy + 17, 2.0, 9}, {cx + 17, cy + 17, 2.0, 9}, {cx - 21, cy + 14, 1.6, 6}, {cx + 21, cy + 14, 1.6, 6}};
        double[][] glowBehind = {{hx, hy + 9, 21, 19}, {cx - 16, cy + 3, 15, 15}, {cx + 16, cy + 3, 15, 15}, {cx, cy - 2, 17, 15}};
        for (double[] g2 : glowBehind) {
            s.figure(g2[0], g2[1], 19, grow, t1);
            auraQ.quad(t1[0], t1[1], t1[2], ax * g2[2], 0, az * g2[2], 0, u * g2[3], 0, 2, 0, Stage.argb(MID, 0.5 * pulse));
        }
        for (int k = 0; k < flames.length; k++) {
            double lick = 1 + 0.22 * Math.sin(sec * (2.3 + 0.4 * k) + k * 1.7);
            s.figure(flames[k][0], flames[k][1] + flames[k][3] * (lick - 1), 6, grow, t1);
            auraQ.quad(t1[0], t1[1], t1[2], ax * flames[k][2], 0, az * flames[k][2], 0, u * flames[k][3] * lick, 0, 2, 1,
                    Stage.argb(JADE, 0.85));
        }
        s.figure(hx * 0.5, hy + 7, 18, grow, t1);
        auraQ.quad(t1[0], t1[1], t1[2], ax * 15, 0, az * 15, 0, u * 15, 0, 2, 1, Stage.argb(JADE, 0.5));
        s.d.quads(NOISE, auraQ.xyz, auraQ.uv, auraQ.col, auraQ.n, new FxStyle(FxBlend.FIRE, FxDepth.TEST, L_BACK, false, 1, 1, 1, 1)
                .intensity((float) (0.8 * level * (1 + 0.5 * flare))));
        s.figure(hx * 0.5, hy + 7, 17, grow, t2);
        s.d.billboard(FxTex.GLOW_SOFT, t2[0], t2[1], t2[2], u * 22, u * 19, 0,
                Stage.argb(JADE, Math.min(1, 0.5 * level * pulse * (1 + flare))), st.bloom(false));
        s.d.billboard(FxTex.GLOW_CORE, t2[0], t2[1], t2[2], u * 12, u * 10, 0,
                Stage.argb(PALE, Math.min(1, 0.34 * level * (1 + flare))), st.intensity(1.2f));
        double[][] halo = {{hx, hy + 9, 40, 40, 0.42}, {cx - 16, cy + 5, 34, 36, 0.36}, {cx + 16, cy + 5, 34, 36, 0.36},
                {cx, cy + 1, 40, 36, 0.34}, {cx, cy - 9, 28, 28, 0.24}};
        for (double[] h : halo) {
            s.figure(h[0], h[1], 18, grow, t2);
            s.d.billboard(FxTex.GLOW_SOFT, t2[0], t2[1], t2[2], (float) (u * h[2]), (float) (u * h[3]), 0,
                    Stage.argb(JADE, Math.min(1, h[4] * level * pulse * (1 + flare))), st.bloom(false));
        }
        int shafts = s.quality == dev.scrollsmp.fx.config.FxConfig.Quality.LOW ? 5 : 8;
        double[] pts = new double[5 * 3];
        float[] wide = new float[5];
        int[] col = new int[5];
        for (int k = 0; k < shafts; k++) {
            double h1 = Stage.hash(k * 31 + 5), h2 = Stage.hash(k * 31 + 6);
            double ang = Math.toRadians(-126 + 252.0 * (k + 0.5) / shafts + 6 * Math.sin(sec * 0.11 + k * 1.9) + 5 * (h1 - 0.5));
            double len = (50 + 40 * h1) * (1 + 0.25 * flare), w0 = 7 + 6 * h2;
            double beat = 0.5 + 0.5 * Math.sin(sec * (0.35 + 0.3 * h2) + k * 2.4);
            for (int j = 0; j < 5; j++) {
                double f = j / 4.0, r = 4 + len * f;
                s.figure(hx * 0.5 + Math.sin(ang) * r, hy + 6 + Math.cos(ang) * r, 21 + 6 * f, grow, t1);
                pts[j * 3] = t1[0];
                pts[j * 3 + 1] = t1[1];
                pts[j * 3 + 2] = t1[2];
                wide[j] = (float) (u * w0 * (1 + 2.6 * f));
                col[j] = Stage.argb(MID, Math.min(1, 0.075 * level * (0.4 + 0.6 * beat) * (1 + flare)) * Math.sin(Math.PI * Math.pow(f, 0.6)));
            }
            s.d.ribbon(FxTex.STREAK_SOFT, pts, 5, wide, col, 0f, 0f, st.bloom(false));
        }
    }

    private void storm(Stage s, GiantPart gp) {
        double level = cStorm * s.master;
        if (burst || level <= 0.004) {
            return;
        }
        float u = (float) s.scale;
        double ax = -s.rx * u, az = -s.rz * u;
        double grown = Stage.smooth(level), spiral = Stage.smooth((level - 0.35) / 0.5);
        double inner = level * level * (0.8 + 0.2 * Math.sin(cSec * 7.3) * (cStrike ? 1 : 0.3));
        FxStyle glow = FxStyle.GLOW.layer(L_BACK).bloom(false);
        s.d.billboard(FxTex.GLOW_SOFT, gp.tip[0], gp.tip[1] - u * 6, gp.tip[2], (float) (u * (20 + 62 * grown)),
                (float) (u * (12 + 30 * grown)), 0, Stage.argb(MID, Math.min(1, 0.75 * inner)), glow);
        s.d.billboard(FxTex.GLOW_SOFT, gp.tip[0], gp.tip[1] - u * 6, gp.tip[2], (float) (u * (10 + 26 * grown)),
                (float) (u * (7 + 13 * grown)), 0, Stage.argb(JADE, Math.min(1, 0.5 * inner)), glow);
        int count = 5 + (int) (40 * grown);
        stormQ.n = 0;
        for (int k = 0; k < count; k++) {
            double h1 = Stage.hash(k * 13 + 1), h2 = Stage.hash(k * 13 + 2), h3 = Stage.hash(k * 13 + 3);
            double born = Stage.smooth((grown * 46 - k) / 3.0);
            double ring = (4 + 6 * h1) + (6 + 34 * h1) * grown;
            double a = k * 2.399 + cSec * (0.1 + 0.8 * spiral) * (1.35 - 0.7 * h1);
            double x = Math.cos(a) * ring * 1.45, y = Math.sin(a) * ring * 0.42 + (12 * grown + 3) * (h2 - 0.5) - 6;
            double size = (3.5 + 3 * h3) + (8 + 9 * h3) * grown;
            double depth = Math.sin(a) * 8 * u;
            double wx = gp.tip[0] + ax * x + s.fx * depth, wy = gp.tip[1] + u * y, wz = gp.tip[2] + az * x + s.fz * depth;
            double lit = Stage.clamp01(0.15 + 0.5 * inner * (1 - h1) + 0.2 * h3);
            int rgb = Stage.mix(SMOKE_DARK, lit > 0.5 ? SMOKE_GREEN : SMOKE_MID, lit);
            stormQ.quad(wx, wy, wz, ax * size, 0, az * size, 0, u * size * 0.72, 0, 0, 3 + (int) (5 * h3),
                    Stage.argb(rgb, (0.5 + 0.35 * grown) * born));
        }
        s.d.quads(NOISE, stormQ.xyz, stormQ.uv, stormQ.col, stormQ.n, SMOKE.layer(L_BACK + 1));
    }

    private void mist(Stage s, double grow) {
        double[] chest = frame[BlockyGiant.CHEST];
        double level = cLit * s.master;
        if (chest == null || burst || level <= 0.01) {
            return;
        }
        float u = (float) s.scale;
        double ax = -s.rx * u, az = -s.rz * u;
        mistQ.n = 0;
        for (int k = 0; k < 22; k++) {
            double h1 = Stage.hash(k * 17 + 3), h2 = Stage.hash(k * 17 + 4), h3 = Stage.hash(k * 17 + 5);
            double drift = Math.sin(cSec * (0.21 + 0.2 * h3) + k * 2.1);
            double x = chest[9] + (h1 - 0.5) * 56 + 2.2 * drift, y = s.levelPx + 1 + 7 * h2 * (1 - Math.abs(h1 - 0.5)) + 0.8 * Math.cos(cSec * 0.3 + k);
            double size = 6.5 + 4 * h3;
            s.figure(x, y, chest[11] - 6 - 4 * h1, grow, t1);
            int rgb = Stage.mix(SMOKE_DARK, SMOKE_MID, 0.25 * h2);
            mistQ.quad(t1[0], t1[1], t1[2], ax * size, 0, az * size, 0, u * size * 0.8, 0, 0, 4 + (int) (5 * h1),
                    Stage.argb(rgb, (0.5 + 0.25 * h2) * level));
        }
        s.d.quads(NOISE, mistQ.xyz, mistQ.uv, mistQ.col, mistQ.n, SMOKE.layer(L_MASK));
        FxStyle glow = FxStyle.GLOW.layer(L_MASK).bloom(false);
        for (int k = 0; k < 3; k++) {
            s.figure(chest[9] + (k - 1) * 18, s.levelPx + 3 + 1.5 * Math.sin(cSec * 0.5 + k * 2), chest[11] - 7, grow, t2);
            s.d.billboard(FxTex.GLOW_SOFT, t2[0], t2[1], t2[2], u * 34, u * 14, 0, Stage.argb(JADE, 0.2 * level), glow);
        }
    }

    private void heart(Stage s, GiantPart gp, double grow) {
        double[] chest = frame[BlockyGiant.CHEST];
        if (chest == null || burst) {
            return;
        }
        double level = Stage.clamp01((cForm - (Armour.SPIRIT ? 0.26 : 0.82)) / 0.1) * s.master;
        if (level <= 0.01) {
            return;
        }
        double rate = 0.62 + 0.9 * cCharge;
        double ph = (cSec * rate) % 1.0;
        double beat = Math.exp(-Stage.sq((ph - 0.12) / 0.07)) + 0.7 * Math.exp(-Stage.sq((ph - 0.34) / 0.08));
        s.figure(chest[9], chest[10] + 5.4, chest[11] - 7.0, grow, t1);
        float u = (float) s.scale;
        FxStyle st = FxStyle.GLOW.layer(L_MASK);
        s.d.billboard(FxTex.GLOW_SOFT, t1[0], t1[1], t1[2], u * (9f + 2f * (float) beat), u * (8f + 2f * (float) beat), 0,
                Stage.argb(JADE, (0.13 + 0.16 * beat) * level), st.bloom(false));
    }

    private final double[] eyeAt = new double[3];

    private void crown(Stage s, double unit, double level) {
        double hx = eyeAt[0], hy = eyeAt[1] + 0.5, hz = eyeAt[2] + 2.6;
        double shown = reveal(hx, hy, hz) * level;
        if (shown <= 0.01) {
            return;
        }
        for (int k = 0; k < 64; k++) {
            double h1 = Stage.hash(k * 13 + 5), h2 = Stage.hash(k * 29 + 11), h3 = Stage.hash(k * 7 + 3);
            boolean hair = k >= 36;
            double phase = (cSec * (0.45 + 0.4 * h1) + h2) % 1.0;
            double x, y, z, wide, tall;
            if (hair) {
                x = (h1 - 0.5) * 8.0;
                z = (h3 - 0.5) * 6.0;
                y = 3.6 + 1.5 * h2 + phase * (5.0 + 5.0 * h3) * (1 - 0.5 * Math.abs(h1 - 0.5) * 2);
                wide = 2.3 + 1.2 * h3;
                tall = 6.5 + 4.5 * h1;
            } else {
                double turn = k * 2.399963;
                double side = Math.cos(turn), depth = Math.sin(turn);
                y = -4.2 + 8.6 * h3 + phase * 2.6;
                if (depth < -0.45 && y > -2.2 && y < 2.8) {
                    continue;
                }
                x = 4.9 * side;
                z = 4.2 * depth;
                wide = 2.6 + 1.0 * h1;
                tall = 5.2 + 2.0 * h2;
            }
            world(s, unit, hx + x, hy + y, hz + z, t1);
            double w = wide * unit, l = tall * unit;
            double a = Math.sin(Math.PI * phase) * (hair ? 0.2 : 0.15) * shown;
            double tone = hair ? 0.1 + 0.75 * phase : 0.2 + 0.7 * phase;
            int rgb = tone < 0.24 ? Stage.mix(PALE, FLAME, tone / 0.24)
                    : tone < 0.55 ? Stage.mix(FLAME, MID, (tone - 0.24) / 0.31) : Stage.mix(MID, DEEP, (tone - 0.55) / 0.45);
            int erosion = (int) Math.min(15, (0.08 + 0.6 * Math.pow(phase, 1.3)) * 16);
            (z > 0 ? backQ : frontQ).quad(t1[0], t1[1], t1[2], s.rx * w, 0, s.rz * w, 0, l, 0, 0, erosion, Stage.argb(rgb, Math.min(1, a)));
        }
    }

    private double reveal(double x, double y, double z) {
        if (!Armour.SPIRIT || burst) {
            return 1;
        }
        double d = Math.sqrt(Stage.sq(x - eyeAt[0]) + Stage.sq(y - eyeAt[1]) + Stage.sq(z - eyeAt[2]));
        return Stage.smooth((cForm * 90 - d) / 14.0);
    }

    private void fire(Stage s, double unit, double flash) {
        backQ.n = frontQ.n = topQ.n = 0;
        double level = s.master;
        double cx = s.camX, cy = s.camY, cz = s.camZ;
        for (int i = 0; i < fire; i++) {
            if (!alive[i]) {
                continue;
            }
            int kind = aKind[i];
            double shown = 1;
            if (Armour.SPIRIT && !blown[i]) {
                if (stream[i]) {
                    continue;
                }
                shown = 1.4 * reveal(px[i], py[i], pz[i]);
                if (shown <= 0.01) {
                    continue;
                }
            }
            double share = Math.min(1, age[i] / life[i]);
            world(s, unit, px[i] + vx[i] * lead, py[i] + vy[i] * lead, pz[i] + vz[i] * lead, t1);
            double tvx = vx[i] * s.tc + vz[i] * s.ts, tvz = vz[i] * s.tc - vx[i] * s.ts;
            double dx = s.fx * tvz - s.rx * tvx, dy = vy[i], dz = s.fz * tvz - s.rz * tvx;
            double speed = Math.sqrt(dx * dx + dy * dy + dz * dz);
            if (speed < 0.15) {
                dx = 0;
                dy = 1;
                dz = 0;
            } else {
                dx /= speed;
                dy /= speed;
                dz /= speed;
            }
            double ex = t1[0] - cx, ey = t1[1] - cy, ez = t1[2] - cz;
            double sx = dy * ez - dz * ey, sy = dz * ex - dx * ez, sz = dx * ey - dy * ex;
            double sl = Math.sqrt(sx * sx + sy * sy + sz * sz);
            if (sl < 1e-6) {
                continue;
            }
            double grown = blown[i] ? 0.8 + 1.5 * share : kind == K_CREST ? 1.0 + 0.3 * share
                    : 0.55 + 0.85 * Math.min(1, share * 2.2);
            double w = (Armour.SPIRIT ? 0.85 : 0.65) * WIDE[kind] * (0.75 + 0.5 * aRnd[i]) * grown * (stream[i] ? 0.8 : 1) * unit;
            double l = w * (stream[i] ? 2.5 + Math.min(9, speed * 0.6) : 1.7 + Math.min(4.5, speed * (blown[i] ? 0.09 : 0.26)));
            sx *= w / sl;
            sy *= w / sl;
            sz *= w / sl;
            dx *= l;
            dy *= l;
            dz *= l;
            double in = Stage.smooth(share / (blown[i] ? 0.02 : 0.1)), out = 1 - Stage.smooth((share - 0.4) / 0.6);
            boolean bright = kind == K_CREST || kind == K_EYE || kind == K_BLADE || kind == K_PLUME || kind == K_BREATH;
            double a = in * out * GLOW[kind] / 0.2 * (stream[i] ? 1.1 : 1) * (back[i] ? 0.075 : 0.055)
                    * (bright ? 1.6 : 1) * (kind == K_EYE || kind == K_BLADE || kind == K_BREATH ? 2.2 : 1) * level
                    * (1 + 0.4 * flash) * (kind == K_BLADE ? 1 + 1.5 * cHits : 1);
            if (Armour.SPIRIT && (kind == K_HELM || kind == K_PLUME)) {
                a *= 1.7;
            } else if (kind == K_HELM && aLoc[i * 3 + 2] < -3.5) {
                a *= 0.35;
            }
            if (!blown[i]) {
                a *= shown * Stage.smooth((py[i] - (s.levelPx - 5.0)) / 5.5);
            }
            if (blown[i]) {
                a = in * Stage.ipow(1 - share, 3) * GLOW[kind] / 0.2 * 0.2 * level;
            }
            double tone = aRnd[i] < 0.2 ? share * 0.55 : aRnd[i] > 0.72 ? Math.min(1, share * 1.5 + 0.12) : share;
            int rgb = tone < 0.08 ? Stage.mix(WHITE, PALE, tone / 0.08)
                    : tone < 0.24 ? Stage.mix(PALE, FLAME, (tone - 0.08) / 0.16)
                    : tone < 0.55 ? Stage.mix(FLAME, MID, (tone - 0.24) / 0.31) : Stage.mix(MID, DEEP, (tone - 0.55) / 0.45);
            if (blown[i]) {
                rgb = share < 0.08 ? Stage.mix(PALE, JADE, share / 0.08) : Stage.mix(JADE, MID, (share - 0.08) / 0.92);
            } else if (flash > 0.02) {
                rgb = Stage.mix(rgb, PALE, 0.4 * Math.min(1, flash));
            }
            int erosion = (int) Math.min(15, (0.05 + 0.5 * Math.pow(share, 1.4)) * 16);
            Quads to = kind == K_EYE || kind == K_BLADE || kind == K_BREATH ? topQ : back[i] ? backQ : frontQ;
            to.quad(t1[0], t1[1], t1[2], sx, sy, sz, dx, dy, dz, 0, erosion, Stage.argb(rgb, Math.min(1, a)));
        }
        if (Armour.SPIRIT && !Armour.GLASS && !burst) {
            crown(s, unit, level);
        }
        if (backQ.n > 0) {
            s.d.quads(NOISE, backQ.xyz, backQ.uv, backQ.col, backQ.n, FIRE_BACK);
        }
        if (frontQ.n > 0) {
            s.d.quads(NOISE, frontQ.xyz, frontQ.uv, frontQ.col, frontQ.n, FIRE_FRONT);
        }
        if (topQ.n > 0) {
            s.d.quads(NOISE, topQ.xyz, topQ.uv, topQ.col, topQ.n, FIRE_TOP);
        }
    }

    private void smoke(Stage s, double unit) {
        smokeQ.n = 0;
        for (int i = 0; i < smoke; i++) {
            if (Float.isNaN(ux[i]) || !uFree[i] && (burst || qPos[i * 3 + 1] < -900)) {
                continue;
            }
            double a = 0.7 * Stage.smooth((cForm - sArrive[i]) / 0.1) * s.master;
            double size = 1.75 + 1.6 * sRnd[i];
            int erosion = 0;
            double freeLit = 0;
            if (uFree[i]) {
                double share = uAge[i] / uLife[i];
                if (share >= 1) {
                    continue;
                }
                a *= Math.pow(1 - Stage.smooth(share), 1.6) * 0.4;
                size *= 1 + 2.2 * Math.sqrt(share);
                erosion = (int) Math.min(15, 2 + share * 12);
                freeLit = 0.9;
            }
            if (a <= 0.004) {
                continue;
            }
            world(s, unit, ux[i], uy[i], uz[i], t1);
            double ex = t1[0] - s.camX, ey = t1[1] - s.camY, ez = t1[2] - s.camZ;
            double rl = Math.sqrt(ex * ex + ez * ez) + 1e-9;
            double rx = -ez / rl, rz = ex / rl;
            double el = Math.sqrt(ex * ex + ey * ey + ez * ez) + 1e-9;
            double upx = (ey * rz) / el, upy = (ez * rx - ex * rz) / el, upz = (-ey * rx) / el;
            double h = size * unit;
            double light = uFree[i] ? Math.max(0.75, sLit[i]) : sLit[i];
            int rgb = light < 0.5 ? Stage.mix(SMOKE_DARK, sRnd[i] > 0.6 ? SMOKE_GREEN : SMOKE_MID, light * 2)
                    : Stage.mix(sRnd[i] > 0.6 ? SMOKE_GREEN : SMOKE_MID, SMOKE_LIT, (light - 0.5) * 2);
            rgb = Stage.mix(rgb, 0x2FB98A, freeLit);
            if (!uFree[i]) {
                a *= Stage.smooth((uy[i] - (s.levelPx - 6.0)) / 6.0);
            }
            smokeQ.quad(t1[0], t1[1], t1[2], rx * h, 0, rz * h, upx * h, upy * h, upz * h, 0, erosion,
                    Stage.argb(rgb, Math.min(1, (0.46 + 0.2 * sRnd[i]) * a)));
        }
        if (smokeQ.n > 0) {
            s.d.quads(NOISE, smokeQ.xyz, smokeQ.uv, smokeQ.col, smokeQ.n, SMOKE);
        }
    }

    private void sparks(Stage s, double unit) {
        for (int i = 0; i < sparks; i++) {
            if (kAge[i] < 0 || kAge[i] >= kLife[i]) {
                continue;
            }
            double share = kAge[i] / kLife[i];
            world(s, unit, kx[i] + kvx[i] * lead, ky[i] + kvy[i] * lead, kz[i] + kvz[i] * lead, t1);
            double tvx = kvx[i] * s.tc + kvz[i] * s.ts, tvz = kvz[i] * s.tc - kvx[i] * s.ts;
            double dx = s.fx * tvz - s.rx * tvx, dy = kvy[i], dz = s.fz * tvz - s.rz * tvx;
            double speed = Math.sqrt(dx * dx + dy * dy + dz * dz) + 1e-6;
            dx /= speed;
            dy /= speed;
            dz /= speed;
            double ex = t1[0] - s.camX, ey = t1[1] - s.camY, ez = t1[2] - s.camZ;
            double sx = dy * ez - dz * ey, sy = dz * ex - dx * ez, sz = dx * ey - dy * ex;
            double sl = Math.sqrt(sx * sx + sy * sy + sz * sz);
            if (sl < 1e-6) {
                continue;
            }
            double h = Stage.hash(i * 3 + 17);
            double w = (0.12 + 0.16 * h) * unit, l = w * (3.0 + Math.min(30, speed * 0.16));
            double a = Stage.smooth(share / 0.05) * (1 - share * share) * s.master;
            int rgb = share < 0.1 ? Stage.mix(WHITE, PALE, share / 0.1) : Stage.mix(PALE, JADE, Math.min(1, (share - 0.1) / 0.3));
            sparkQ.quad(t1[0], t1[1], t1[2], sx * w / sl, sy * w / sl, sz * w / sl, dx * l, dy * l, dz * l, 3, 0, Stage.argb(rgb, a));
        }
        if (sparkQ.n > 0) {
            s.d.quads(NOISE, sparkQ.xyz, sparkQ.uv, sparkQ.col, sparkQ.n,
                    new FxStyle(FxBlend.FIRE, FxDepth.TEST, L_SPARK, true, 1, 1, 1, 1).intensity(1.8f));
        }
    }

    private boolean place(Stage s, GiantMesh.Part m, int part, double unit, GiantMesh.Part blend, double blendShare) {
        double[] f = frame[part];
        if (f == null) {
            return false;
        }
        if (wp.length < m.vertices * 3) {
            wp = new double[m.vertices * 3];
            wn = new float[m.vertices * 3];
        }
        double tc = s.tc, ts = s.ts;
        double jfx = f[9] * tc + f[11] * ts, jfz = f[11] * tc - f[9] * ts;
        double jx = s.ax + s.fx * (s.dist + jfz * unit) - s.rx * jfx * unit, jy = s.ay + (f[10] - s.levelPx) * unit,
                jz = s.az + s.fz * (s.dist + jfz * unit) - s.rz * jfx * unit;
        for (int i = 0; i < m.vertices; i++) {
            double mx = m.pos[i * 3], my = m.pos[i * 3 + 1], mz = m.pos[i * 3 + 2];
            double nx0 = m.nrm[i * 3], ny0 = m.nrm[i * 3 + 1], nz0 = m.nrm[i * 3 + 2];
            if (blend != null) {
                mx += (blend.pos[i * 3] - mx) * blendShare;
                my += (blend.pos[i * 3 + 1] - my) * blendShare;
                mz += (blend.pos[i * 3 + 2] - mz) * blendShare;
                nx0 += (blend.nrm[i * 3] - nx0) * blendShare;
                ny0 += (blend.nrm[i * 3 + 1] - ny0) * blendShare;
                nz0 += (blend.nrm[i * 3 + 2] - nz0) * blendShare;
            }
            mx *= f[12];
            my *= f[13];
            mz *= f[14];
            double rx0 = f[0] * mx + f[1] * my + f[2] * mz, ry = f[3] * mx + f[4] * my + f[5] * mz, rz0 = f[6] * mx + f[7] * my + f[8] * mz;
            double rx = rx0 * tc + rz0 * ts, rz = rz0 * tc - rx0 * ts;
            wp[i * 3] = jx + (-s.rx * rx + s.fx * rz) * unit;
            wp[i * 3 + 1] = jy + ry * unit;
            wp[i * 3 + 2] = jz + (-s.rz * rx + s.fz * rz) * unit;
            double nrx0 = f[0] * nx0 + f[1] * ny0 + f[2] * nz0, nry = f[3] * nx0 + f[4] * ny0 + f[5] * nz0, nrz0 = f[6] * nx0 + f[7] * ny0 + f[8] * nz0;
            double nrx = nrx0 * tc + nrz0 * ts, nrz = nrz0 * tc - nrx0 * ts;
            double nx = -s.rx * nrx + s.fx * nrz, nz = -s.rz * nrx + s.fz * nrz;
            double nl = Math.sqrt(nx * nx + nry * nry + nz * nz) + 1e-12;
            wn[i * 3] = (float) (nx / nl);
            wn[i * 3 + 1] = (float) (nry / nl);
            wn[i * 3 + 2] = (float) (nz / nl);
        }
        return true;
    }

    private void skin(Stage s, double unit, double flash) {
        skinQ.n = 0;
        double level = 0.6 * (burst ? Math.exp(-burstAge / 0.15) : 1) * s.master * (1 + 0.3 * cCharge + 0.6 * flash);
        if (level <= 0.01) {
            return;
        }
        for (int i = 0; i < fire; i += 3) {
            int kind = aKind[i];
            if (kind == K_TAIL || kind == K_EYE || kind == K_BLADE || kind == K_BREATH || kind == K_CAPE || fPos[i * 3 + 1] < -900
                    || cForm < aArrive[i]) {
                continue;
            }
            double facing = fNrm[i * 3 + 2] * cTurnC - fNrm[i * 3] * cTurnS;
            double edge = 1 - Math.abs(facing);
            double rim = edge * edge * (facing > 0.3 ? 0.55 : 1);
            if (rim < 0.04) {
                continue;
            }
            double y = fPos[i * 3 + 1];
            double a = rim * level * 0.15 * (kind == K_CREST || kind == K_PLUME ? 1.8 : kind == K_HAND || kind == K_ARM ? 1.3 : 1)
                    * Stage.smooth((y - (s.levelPx - 5.0)) / 5.5) * reveal(fPos[i * 3], y, fPos[i * 3 + 2]);
            if (a < 0.004) {
                continue;
            }
            world(s, unit, fPos[i * 3], y, fPos[i * 3 + 2], t1);
            double ex = t1[0] - s.camX, ey = t1[1] - s.camY, ez = t1[2] - s.camZ;
            double rl = Math.sqrt(ex * ex + ez * ez) + 1e-9;
            double rx = -ez / rl, rz = ex / rl;
            double el = Math.sqrt(ex * ex + ey * ey + ez * ez) + 1e-9;
            double upx = (ey * rz) / el, upy = (ez * rx - ex * rz) / el, upz = (-ey * rx) / el;
            double h = (1.3 + 0.9 * aRnd[i]) * unit;
            skinQ.quad(t1[0], t1[1], t1[2], rx * h, 0, rz * h, upx * h, upy * h, upz * h, 4, 2,
                    Stage.argb(Stage.mix(MID, PALE, rim * 0.6), Math.min(1, a)));
        }
        if (skinQ.n > 0) {
            s.d.quads(NOISE, skinQ.xyz, skinQ.uv, skinQ.col, skinQ.n, SHELL);
        }
    }

    private void katana(Stage s, GiantPart gp, double unit, double flash) {
        GiantMesh.Part m = mesh.katanaGhost;
        if (m == null || cBlade <= 0.001 || s.t >= s.p.shatter || !place(s, m, BlockyGiant.KATANA, unit, null, 0)) {
            return;
        }
        solidT.n = glowT.n = 0;
        double glow = gp.bladeLevel(s);
        double heat = cCharge * cCharge + 0.7 * cHits + flash;
        double span = Math.max(1e-3, katanaHi - katanaLo);
        int[] col = colBuf(m.vertices);
        int[] lit = glowBuf(m.vertices);
        if (facing.length < m.vertices) {
            facing = new boolean[m.vertices];
        }
        double gem = 0.6 + 0.4 * Math.sin(cSec * 2.4);
        for (int i = 0; i < m.vertices; i++) {
            double nx = wn[i * 3], ny = wn[i * 3 + 1], nz = wn[i * 3 + 2];
            double ex = s.camX - wp[i * 3], ey = s.camY - wp[i * 3 + 1], ez = s.camZ - wp[i * 3 + 2];
            double el = Math.sqrt(ex * ex + ey * ey + ez * ez) + 1e-9;
            ex /= el;
            ey /= el;
            ez /= el;
            double ndv = nx * ex + ny * ey + nz * ez;
            facing[i] = ndv > -0.08;
            if (ndv < 0) {
                ndv = -ndv;
                nx = -nx;
                ny = -ny;
                nz = -nz;
            }
            double kx = ex * 0.55, ky = ey * 0.55 + 0.75, kz = ez * 0.55;
            double kl = Math.sqrt(kx * kx + ky * ky + kz * kz) + 1e-9;
            double dif = 0.3 + 0.7 * Math.max(0, (nx * kx + ny * ky + nz * kz) / kl);
            double hx = kx / kl + ex, hy = ky / kl + ey, hz = kz / kl + ez;
            double hl = Math.sqrt(hx * hx + hy * hy + hz * hz) + 1e-9;
            double spec = Stage.ipow(Math.max(0, (nx * hx + ny * hy + nz * hz) / hl), 36);
            double rim = (1 - ndv) * (1 - ndv);
            int material = (int) (m.uv[i * 2] * 8);
            double value = 1 - m.uv[i * 2 + 1];
            double r, g, b, gr = 0, gg = 0, gb = 0;
            switch (material) {
                case 0 -> {
                    double zone = Math.min(1, value / 0.55), line = Stage.clamp01((value - 0.55) / 0.45);
                    r = (0.05 + 0.07 * zone) * dif + spec * 0.6 + rim * 0.08;
                    g = (0.17 + 0.23 * zone) * dif + spec * 0.95 + rim * 0.5;
                    b = (0.135 + 0.18 * zone) * dif + spec * 0.8 + rim * 0.34;
                    double edge = line * (0.5 + 0.9 * glow) + zone * 0.1 * glow;
                    r += line * 0.45;
                    g += line * 0.8;
                    b += line * 0.65;
                    gr = edge * 0.6 + heat * (0.75 + 0.25 * zone);
                    gg = edge + heat * (0.95 + 0.05 * zone);
                    gb = edge * 0.8 + heat * (0.85 + 0.15 * zone);
                }
                case 2 -> {
                    r = 0.07 * dif + spec * 0.5 + rim * 0.1;
                    g = 0.2 * dif + spec * 0.8 + rim * 0.5;
                    b = 0.16 * dif + spec * 0.7 + rim * 0.34;
                }
                case 3, 7 -> {
                    double base = material == 3 ? 0.3 : 0.45;
                    r = base * 0.9 * dif + spec * 0.8 + rim * 0.1;
                    g = base * dif + spec * 0.9 + rim * 0.4;
                    b = base * 0.98 * dif + spec * 0.85 + rim * 0.28;
                }
                case 4 -> {
                    r = (0.03 + 0.14 * value) * (0.35 + dif) + spec * 0.2 * value;
                    g = (0.12 + 0.72 * value) * (0.35 + dif) + spec * 0.35 * value;
                    b = (0.08 + 0.42 * value) * (0.35 + dif) + spec * 0.3 * value;
                    gg = 0.18 * value * (0.4 + glow);
                    gr = gg * 0.3;
                    gb = gg * 0.6;
                }
                case 6 -> {
                    r = 0.18 * dif + spec;
                    g = 0.9 * dif + spec;
                    b = 0.55 * dif + spec;
                    gr = 0.25 * gem;
                    gg = 0.9 * gem;
                    gb = 0.6 * gem;
                }
                default -> {
                    r = 0.16 * dif + spec * 0.6;
                    g = 0.19 * dif + spec * 0.7;
                    b = 0.2 * dif + spec * 0.7;
                }
            }
            double white = 0.85 * flash * (0.4 + 0.6 * ndv);
            col[i] = FxDraw.argb(1f, (float) Math.min(1, r + white), (float) Math.min(1, g + white), (float) Math.min(1, b + white));
            lit[i] = FxDraw.argb(1f, (float) Math.min(1, gr), (float) Math.min(1, gg), (float) Math.min(1, gb));
        }
        int[] quad = katanaQuads;
        int pieces = quad != null ? quad.length / 4 : m.triangles;
        for (int t = 0; t < pieces; t++) {
            int a, b, c, d;
            if (quad != null) {
                a = quad[t * 4];
                b = quad[t * 4 + 1];
                c = quad[t * 4 + 2];
                d = quad[t * 4 + 3];
            } else {
                a = m.tri[t * 3];
                b = m.tri[t * 3 + 1];
                c = d = m.tri[t * 3 + 2];
            }
            double along = ((m.pos[a * 3 + 1] + m.pos[c * 3 + 1]) * 0.5 - katanaLo) / span;
            double seen = Stage.clamp01((cBlade - along) / 0.04);
            if (seen <= 0 || !facing[a] && !facing[b] && !facing[c] && !facing[d]) {
                continue;
            }
            solidT.quad(wp, a, b, c, d, 0.5f, 0.5f, col[a], col[b], col[c], col[d]);
            int fresh = seen < 1 ? FxDraw.argb(1f, (float) (0.6 * (1 - seen)), (float) (1 - seen), (float) (0.8 * (1 - seen))) : 0;
            if (((lit[a] | lit[b] | lit[c] | lit[d] | fresh) & 0xFFFFFF) != 0) {
                glowT.quad(wp, a, b, c, d, 0.5f, 0.5f, lit[a] | fresh, lit[b] | fresh, lit[c] | fresh, lit[d] | fresh);
            }
        }
        if (solidT.n > 0) {
            s.d.quads(FxTex.WHITE, solidT.xyz, solidT.uv, solidT.col, solidT.n,
                    FxStyle.EMISSIVE.depth(FxDepth.TEST_WRITE).layer(L_SOLID).bloom(true));
        }
        if (glowT.n > 0) {
            s.d.quads(FxTex.WHITE, glowT.xyz, glowT.uv, glowT.col, glowT.n,
                    FxStyle.GLOW.layer(L_SOLID + 1).intensity((float) (1.0 + 1.6 * cCharge + 1.4 * cHits + 1.5 * flash)));
        }
        if (cBlade > 0.01 && cBlade < 1.0) {
            double u = (cBlade * span + katanaLo - g.guardY) / Math.max(0.1, g.tipY - g.guardY);
            if (u >= 0) {
                bladePoint(Stage.clamp01(u), t1);
            } else {
                double[] f = frame[BlockyGiant.KATANA];
                double y = (cBlade * span + katanaLo) * KATANA;
                t1[0] = f[9] + f[1] * y;
                t1[1] = f[10] + f[4] * y;
                t1[2] = f[11] + f[7] * y;
            }
            world(s, unit, t1[0], t1[1], t1[2], t2);
            float size = (float) (s.scale * (1.3 + 0.3 * Math.sin(cSec * 9)));
            FxStyle st = FxStyle.GLOW.layer(L_FIRE + 1);
            s.d.billboard(FxTex.GLOW_SOFT, t2[0], t2[1], t2[2], size * 3.2f, size * 3.2f, 0, Stage.argb(JADE, 0.6 * s.master), st);
            s.d.billboard(FxTex.GLOW_CORE, t2[0], t2[1], t2[2], size, size, 0, Stage.argb(WHITE, 0.95 * s.master), st.intensity(1.8f));
        }
    }

    private int[] glowBuffer = new int[0];
    private boolean[] facing = new boolean[0];

    private int[] glowBuf(int vertices) {
        if (glowBuffer.length < vertices) {
            glowBuffer = new int[vertices];
        }
        return glowBuffer;
    }

    private void arcs(Stage s, double unit) {
        if (cStroke <= 0.15 || burst) {
            return;
        }
        Random r = new Random((long) Math.floor(s.t / 1.5) * 7741L);
        double[] chest = frame[BlockyGiant.CHEST];
        double[][] way = new double[5][3];
        for (int arm = 0; arm < 2; arm++) {
            double[] fore = frame[arm == 0 ? BlockyGiant.R_FORE : BlockyGiant.L_FORE], upper = frame[arm == 0 ? BlockyGiant.R_ARM : BlockyGiant.L_ARM];
            if (fore == null || upper == null || chest == null) {
                continue;
            }
            world(s, unit, bladeFig[15], bladeFig[16], bladeFig[17], way[0]);
            world(s, unit, bladeFig[0], bladeFig[1], bladeFig[2], way[1]);
            world(s, unit, fore[9], fore[10], fore[11], way[2]);
            world(s, unit, upper[9], upper[10], upper[11], way[3]);
            world(s, unit, chest[9], chest[10] + 3.7, chest[11] - 1.5, way[4]);
            for (int k = 0; k < 4; k++) {
                if (r.nextDouble() > 0.8) {
                    continue;
                }
                int n = bolts.path(r, way[k], way[k + 1], 16, 0.17);
                bolts.draw(s, n, unit * 0.55, cStroke * 0.9, false, L_EYES + 2);
            }
        }
        for (int j = 0; j < 9 && fire > 8; j++) {
            int i = r.nextInt(fire), k = r.nextInt(fire);
            int ka = aKind[i], kb = aKind[k];
            if (ka == K_TAIL || ka == K_EYE || ka == K_BLADE || ka == K_BREATH || ka == K_CAPE || kb == K_TAIL || kb == K_EYE
                    || kb == K_BLADE || kb == K_BREATH || kb == K_CAPE || fPos[i * 3 + 1] < s.levelPx || fPos[k * 3 + 1] < s.levelPx) {
                continue;
            }
            double d = Math.sqrt(Stage.sq(fPos[i * 3] - fPos[k * 3]) + Stage.sq(fPos[i * 3 + 1] - fPos[k * 3 + 1]) + Stage.sq(fPos[i * 3 + 2] - fPos[k * 3 + 2]));
            if (d < 3 || d > 12) {
                continue;
            }
            world(s, unit, fPos[i * 3], fPos[i * 3 + 1], fPos[i * 3 + 2] - 0.6, way[0]);
            world(s, unit, fPos[k * 3], fPos[k * 3 + 1], fPos[k * 3 + 2] - 0.6, way[1]);
            int n = bolts.path(r, way[0], way[1], 8, 0.24);
            bolts.draw(s, n, unit * 0.34, cStroke * 0.8, false, L_EYES + 2);
        }
    }

    private void roarRing(Stage s, GiantPart gp, double grow) {
        Phases p = s.p;
        for (int which = 0; which < 2; which++) {
            double age = (s.t - (which == 0 ? p.eyes + 4 : p.strike)) / 20.0;
            if (age < 0 || age > 1.2 || burst) {
                continue;
            }
            double fade = Math.exp(-age * 2.4) * Math.min(1, age * 14) * s.master;
            float reach = (float) (s.scale * (2.5 + 52 * Stage.smooth(age / 1.2)));
            double[] m = gp.mouth;
            s.d.billboard(ClimaxPart.RING, m[0], m[1], m[2], reach, reach, 0, Stage.argb(PALE, 0.4 * fade), FxStyle.GLOW.layer(L_EYES + 3));
            s.d.billboard(FxTex.GLOW_SOFT, m[0], m[1], m[2], (float) (s.scale * 7), (float) (s.scale * 5), 0,
                    Stage.argb(JADE, 0.22 * Math.exp(-age * 5) * s.master), FxStyle.GLOW.layer(L_EYES + 3));
        }
    }

    private void tipSparks(Stage s, double unit) {
        Phases p = s.p;
        if (s.t < p.strike || s.t >= p.shatter || burst) {
            return;
        }
        double age = Math.min(s.t, p.freeze) - p.strike;
        bladePoint(1.0, t3);
        int each = s.count(70);
        for (int k = 0; k <= ClimaxPart.STROKES.length; k++) {
            double since = (age - (k < ClimaxPart.STROKES.length ? ClimaxPart.STROKES[k] : ClimaxPart.ALL_AT)) / 20.0;
            if (since < 0 || since > 1.7) {
                continue;
            }
            for (int j = 0; j < each; j++) {
                long h = k * 1000L + j * 3L;
                double h1 = Stage.hash(h + 11), h2 = Stage.hash(h + 12), h3 = Stage.hash(h + 13);
                double life = 0.5 + 1.2 * h2;
                if (since > life) {
                    continue;
                }
                double th = h1 * Math.PI * 2, up = (h2 - 0.2) * 1.7, speed = 9 + 30 * h3 * h3;
                double sx0 = Math.cos(th) * Math.cos(up) * speed, sy0 = Math.sin(up) * speed, sz0 = Math.sin(th) * Math.cos(up) * speed;
                double far = (1 - Math.exp(-since * 1.8)) / 1.8;
                double x = t3[0] + sx0 * far, y = t3[1] + sy0 * far - 7.0 * since * since, z = t3[2] + sz0 * far;
                double vx0 = sx0 * Math.exp(-since * 1.8), vy0 = sy0 * Math.exp(-since * 1.8) - 14.0 * since, vz0 = sz0 * Math.exp(-since * 1.8);
                world(s, unit, x, y, z, t1);
                double tvx = vx0 * s.tc + vz0 * s.ts, tvz = vz0 * s.tc - vx0 * s.ts;
                double dx = s.fx * tvz - s.rx * tvx, dy = vy0, dz = s.fz * tvz - s.rz * tvx;
                double sp = Math.sqrt(dx * dx + dy * dy + dz * dz) + 1e-6;
                dx /= sp;
                dy /= sp;
                dz /= sp;
                double ex = t1[0] - s.camX, ey = t1[1] - s.camY, ez = t1[2] - s.camZ;
                double qx = dy * ez - dz * ey, qy = dz * ex - dx * ez, qz = dx * ey - dy * ex;
                double ql = Math.sqrt(qx * qx + qy * qy + qz * qz);
                if (ql < 1e-6) {
                    continue;
                }
                double share = since / life;
                double w = (0.11 + 0.13 * h1) * unit, l = w * (3.0 + Math.min(24, sp * 0.2));
                int rgb = share < 0.3 ? Stage.mix(WHITE, PALE, share / 0.3) : Stage.mix(PALE, JADE, (share - 0.3) / 0.7);
                sparkQ.quad(t1[0], t1[1], t1[2], qx * w / ql, qy * w / ql, qz * w / ql, dx * l, dy * l, dz * l, 3, 0,
                        Stage.argb(rgb, (1 - share * share) * s.master));
            }
        }
    }

    private void mask(Stage s, GiantPart gp, double unit, double flash) {
        GiantMesh.Part m = mesh.mask;
        if (m == null || cMask <= 0.001 || burst && burstAge > 0.9) {
            return;
        }
        double jaw = mesh.maskRoar == null ? 0 : jaw(s);
        if (!place(s, m, BlockyGiant.HEAD, unit, jaw > 0.001 ? mesh.maskRoar : null, jaw)) {
            return;
        }
        maskT.n = 0;
        double sec = cSec;
        double eyes = 1.3 * cEyes * (1 + 0.5 * cCharge) * (0.95 + 0.08 * Math.sin(sec * 3.1));
        double mouth = (0.15 + 0.07 * Math.sin(sec * 5.3) * Math.sin(sec * 1.7 + 1) + 0.75 * jaw + 0.2 * cCharge) * Math.max(cEyes, 0.25 * cMask);
        double back = gp.backLevel(s);
        int[] col = colBuf(m.vertices);
        double bx = s.fx, by = 0.5, bz = s.fz;
        double bl = Math.sqrt(bx * bx + by * by + bz * bz);
        for (int i = 0; i < m.vertices; i++) {
            double nx = wn[i * 3], ny = wn[i * 3 + 1], nz = wn[i * 3 + 2];
            double ex = s.camX - wp[i * 3], ey = s.camY - wp[i * 3 + 1], ez = s.camZ - wp[i * 3 + 2];
            double el = Math.sqrt(ex * ex + ey * ey + ez * ez) + 1e-9;
            ex /= el;
            ey /= el;
            ez /= el;
            double ndv = nx * ex + ny * ey + nz * ez;
            if (ndv < 0) {
                ndv = -ndv;
                nx = -nx;
                ny = -ny;
                nz = -nz;
            }
            double edge = 1 - ndv;
            double what = m.uv[i * 2], shade = 1 - m.uv[i * 2 + 1];
            boolean tooth = what > 1.5 && what < 2.5, horn = what > 2.5;
            double glowW = what <= 1.2 ? what : 0;
            double rim = edge * edge * (0.5 + 0.5 * Math.max(0, (nx * bx + ny * by + nz * bz) / bl + 0.6)) * (0.4 + 0.6 * back)
                    * (0.45 + 0.55 * shade);
            double hx = ex * 0.6, hy = ey * 0.6 + 0.8, hz = ez * 0.6;
            double hl = Math.sqrt(hx * hx + hy * hy + hz * hz) + 1e-9;
            double spec = Stage.ipow(Math.max(0, (nx * hx + ny * hy + nz * hz) / hl), 22) * 1.2 * shade;
            double under = Math.max(0, -ny) * 0.3 * shade;
            double key = (0.03 + 0.12 * Math.max(0, ny * 0.8 + ndv * 0.35) + 0.04 * ndv) * shade * shade;
            boolean eye = m.pos[i * 3 + 1] > 4.4;
            double lit = glowW * (eye ? eyes : mouth);
            double white = 0.3 * flash * (0.3 + 0.7 * ndv) * shade;
            double r = key * 0.75 + rim * 0.25 + spec * 0.75 + under * 0.3 + lit * 0.82 + white;
            double gg = key + rim + spec + under + lit + white;
            double b = key * 0.9 + rim * 0.66 + spec * 0.9 + under * 0.7 + lit * 0.9 + white;
            if (tooth) {
                double tone = 0.22 + 0.5 * Math.max(0, ny * 0.5 + ndv * 0.6) + 0.5 * mouth;
                r = 0.52 * tone + rim * 0.2 + white;
                gg = 0.70 * tone + rim * 0.6 + white;
                b = 0.58 * tone + rim * 0.4 + white;
            }
            double mx = m.pos[i * 3], my = m.pos[i * 3 + 1];
            double formed = 1;
            if (!burst && cMask < 1) {
                double order = 0.55 * Math.sqrt(mx * mx + (my - 4.2) * (my - 4.2)) / 5.5
                        + 0.3 * (0.5 + 0.5 * Math.sin(mx * 1.9 + my * 1.3)) * (0.5 + 0.5 * Math.cos(my * 2.3 - mx * 0.7));
                formed = Stage.smooth((cMask * 1.25 - order) / 0.3);
            }
            double a = formed * (tooth || horn ? 1 : Stage.smooth((7.72 - my) / 0.8));
            double fresh = 4 * a * (1 - a);
            col[i] = FxDraw.argb((float) a, (float) Math.min(1, r + fresh * 0.25), (float) Math.min(1, gg + fresh),
                    (float) Math.min(1, b + fresh * 0.66));
        }
        if (!burst && maskQuads != null) {
            for (int q = 0; q < maskQuads.length; q += 4) {
                int a = maskQuads[q], b = maskQuads[q + 1], c = maskQuads[q + 2], d = maskQuads[q + 3];
                if ((col[a] >>> 24) + (col[b] >>> 24) + (col[c] >>> 24) + (col[d] >>> 24) == 0) {
                    continue;
                }
                maskT.quad(wp, a, b, c, d, 0.5f, 0.5f, col[a], col[b], col[c], col[d]);
            }
        } else if (!burst) {
            for (int t = 0; t < m.triangles; t++) {
                int a = m.tri[t * 3], b = m.tri[t * 3 + 1], c = m.tri[t * 3 + 2];
                if ((col[a] >>> 24) + (col[b] >>> 24) + (col[c] >>> 24) == 0) {
                    continue;
                }
                maskT.tri(wp, a, b, c, 0.5f, 0.5f, col[a], col[b], col[c]);
            }
        } else {
            maskBroken(s, m, unit, col);
        }
        if (maskT.n > 0) {
            s.d.quads(FxTex.WHITE, maskT.xyz, maskT.uv, maskT.col, maskT.n, FxStyle.EMISSIVE.layer(L_MASK).bloom(true));
        }
    }

    private void maskBroken(Stage s, GiantMesh.Part m, double unit, int[] col) {
        double[] f = frame[BlockyGiant.HEAD];
        double age = burstAge;
        double fade = 1 - Stage.smooth(age / 0.85);
        if (fade <= 0.004 || f == null) {
            return;
        }
        double[] mid = new double[PIECES * 6];
        double[] turn = new double[PIECES * 2];
        for (int k = 0; k < PIECES; k++) {
            double h = Stage.hash(k * 5L + 1);
            double cxm = pieceCentre[k * 3], cym = pieceCentre[k * 3 + 1], czm = pieceCentre[k * 3 + 2];
            double rx = f[0] * cxm + f[1] * cym + f[2] * czm, ry = f[3] * cxm + f[4] * cym + f[5] * czm, rz = f[6] * cxm + f[7] * cym + f[8] * czm;
            world(s, unit, f[9] + rx, f[10] + ry, f[11] + rz, t1);
            double ox = cxm, oy = cym - 3.8, oz = -0.8 + 1.2 * (h - 0.5);
            double ol = Math.sqrt(ox * ox + oy * oy + oz * oz) + 1e-9;
            double travel = (3.5 + 8 * h) * (1 - Math.exp(-age * 2.4)) * unit;
            mid[k * 6] = t1[0];
            mid[k * 6 + 1] = t1[1];
            mid[k * 6 + 2] = t1[2];
            double tox = ox * s.tc + oz * s.ts, toz = oz * s.tc - ox * s.ts;
            mid[k * 6 + 3] = (-s.rx * tox + s.fx * toz) / ol * travel;
            mid[k * 6 + 4] = oy / ol * travel - 1.2 * age * age * unit;
            mid[k * 6 + 5] = (-s.rz * tox + s.fz * toz) / ol * travel;
            double ang = pieceSpin[k * 4 + 3] * (1 - Math.exp(-age * 1.2));
            turn[k * 2] = Math.cos(ang);
            turn[k * 2 + 1] = Math.sin(ang);
        }
        double[] v = new double[9];
        for (int t = 0; t < m.triangles; t++) {
            int k = maskPiece[t];
            double axx = pieceSpin[k * 4], axy = pieceSpin[k * 4 + 1], axz = pieceSpin[k * 4 + 2];
            double ca = turn[k * 2], sa = turn[k * 2 + 1];
            for (int q = 0; q < 3; q++) {
                int i = m.tri[t * 3 + q];
                double px0 = wp[i * 3] - mid[k * 6], py0 = wp[i * 3 + 1] - mid[k * 6 + 1], pz0 = wp[i * 3 + 2] - mid[k * 6 + 2];
                double dot = axx * px0 + axy * py0 + axz * pz0;
                double crx = axy * pz0 - axz * py0, cry = axz * px0 - axx * pz0, crz = axx * py0 - axy * px0;
                v[q * 3] = mid[k * 6] + mid[k * 6 + 3] + px0 * ca + crx * sa + axx * dot * (1 - ca);
                v[q * 3 + 1] = mid[k * 6 + 1] + mid[k * 6 + 4] + py0 * ca + cry * sa + axy * dot * (1 - ca);
                v[q * 3 + 2] = mid[k * 6 + 2] + mid[k * 6 + 5] + pz0 * ca + crz * sa + axz * dot * (1 - ca);
            }
            int a = m.tri[t * 3], b = m.tri[t * 3 + 1], c = m.tri[t * 3 + 2];
            float fa = (float) fade;
            maskT.triAt(v, 0.5f, 0.5f, hot(col[a], fa, age), hot(col[b], fa, age), hot(col[c], fa, age));
        }
    }

    private static int hot(int argb, float fade, double age) {
        float heat = (float) Math.exp(-age / 0.25);
        float r = Math.min(1f, ((argb >> 16) & 0xFF) / 255f + heat * 0.8f), gg = Math.min(1f, ((argb >> 8) & 0xFF) / 255f + heat),
                b = Math.min(1f, (argb & 0xFF) / 255f + heat * 0.9f);
        return FxDraw.argb(fade, r, gg, b);
    }

    private int[] colBuffer = new int[0];

    private int[] colBuf(int vertices) {
        if (colBuffer.length < vertices) {
            colBuffer = new int[vertices];
        }
        return colBuffer;
    }

    private double jaw(Stage s) {
        Phases p = s.p;
        double held = s.t >= p.strike + 24 && s.t < p.shatter + 30 ? 0.55 + 0.25 * cStroke : 0;
        return Math.max(cRoar, held);
    }

    private void eyes(Stage s, GiantPart gp, double grow) {
        double ignite = gp.eyeLevel(s) * s.master * (burst ? Math.exp(-burstAge / 0.2) : 1);
        if (ignite <= 0.01) {
            return;
        }
        FxStyle st = FxStyle.GLOW.layer(L_EYES);
        double pulse = 0.9 + 0.1 * Math.sin(cSec * 2.1);
        double hot = 1 + 0.35 * cCharge + (cStrike ? 0.25 : 0);
        float u = (float) s.scale;
        for (double[] e : new double[][]{gp.eyeR, gp.eyeL}) {
            s.d.billboard(FxTex.GLOW_SOFT, e[0], e[1], e[2], u * 4.4f, u * 2.6f, 0, Stage.argb(JADE, 0.5 * ignite * pulse), st);
            s.d.billboard(FxTex.GLOW_CORE, e[0], e[1], e[2], u * 1.5f, u * 0.62f, 0,
                    Stage.argb(WHITE, Math.min(1, 0.95 * ignite * hot)), st.intensity(1.7f));
            s.d.billboard(GiantPart.FLARE, e[0], e[1], e[2], u * 4.2f * (float) hot, u * 0.3f, 0,
                    Stage.argb(PALE, Math.min(1, 0.18 * ignite * hot)), st);
            s.d.glowPoint(e[0], e[1], e[2], 1.6f, Stage.argb(JADE, Math.min(1, 0.8 * ignite)));
        }
    }

    static final class Quads {
        double[] xyz = new double[2048 * 12];
        float[] uv = new float[2048 * 8];
        int[] col = new int[2048 * 4];
        int n;

        private void room() {
            if (col.length < (n + 1) * 4) {
                int m = col.length * 2;
                xyz = Arrays.copyOf(xyz, m * 3);
                uv = Arrays.copyOf(uv, m * 2);
                col = Arrays.copyOf(col, m);
            }
        }

        void quad(double x, double y, double z, double sx, double sy, double sz, double dx, double dy, double dz, int kind,
                  int erosion, int argb) {
            put(x, y, z, sx, sy, sz, dx, dy, dz, kind + 0.02f, kind + 0.98f, erosion + 0.02f, erosion + 0.98f, argb);
        }

        private void put(double x, double y, double z, double sx, double sy, double sz, double dx, double dy, double dz,
                         float u0, float u1, float v0, float v1, int argb) {
            room();
            int o = n * 12;
            xyz[o] = x - sx - dx;
            xyz[o + 1] = y - sy - dy;
            xyz[o + 2] = z - sz - dz;
            xyz[o + 3] = x + sx - dx;
            xyz[o + 4] = y + sy - dy;
            xyz[o + 5] = z + sz - dz;
            xyz[o + 6] = x + sx + dx;
            xyz[o + 7] = y + sy + dy;
            xyz[o + 8] = z + sz + dz;
            xyz[o + 9] = x - sx + dx;
            xyz[o + 10] = y - sy + dy;
            xyz[o + 11] = z - sz + dz;
            int u = n * 8;
            uv[u] = u0;
            uv[u + 1] = v0;
            uv[u + 2] = u1;
            uv[u + 3] = v0;
            uv[u + 4] = u1;
            uv[u + 5] = v1;
            uv[u + 6] = u0;
            uv[u + 7] = v1;
            int c = n * 4;
            col[c] = col[c + 1] = col[c + 2] = col[c + 3] = argb;
            n++;
        }
    }

    private static final class Tris {
        double[] xyz = new double[4096 * 12];
        float[] uv = new float[4096 * 8];
        int[] col = new int[4096 * 4];
        int n;

        private void room() {
            if (col.length < (n + 1) * 4) {
                int m = col.length * 2;
                xyz = Arrays.copyOf(xyz, m * 3);
                uv = Arrays.copyOf(uv, m * 2);
                col = Arrays.copyOf(col, m);
            }
        }

        void tri(double[] wp, int a, int b, int c, float u, float v, int ca, int cb, int cc) {
            room();
            corners(wp, a * 3, b * 3, c * 3);
            int o = n * 8;
            for (int k = 0; k < 4; k++) {
                uv[o + k * 2] = u;
                uv[o + k * 2 + 1] = v;
            }
            colours(ca, cb, cc);
        }

        void quad(double[] wp, int a, int b, int c, int d, float u, float v, int ca, int cb, int cc, int cd) {
            room();
            int o = n * 12;
            System.arraycopy(wp, a * 3, xyz, o, 3);
            System.arraycopy(wp, b * 3, xyz, o + 3, 3);
            System.arraycopy(wp, c * 3, xyz, o + 6, 3);
            System.arraycopy(wp, d * 3, xyz, o + 9, 3);
            int t = n * 8;
            for (int k = 0; k < 4; k++) {
                uv[t + k * 2] = u;
                uv[t + k * 2 + 1] = v;
            }
            col[n * 4] = ca;
            col[n * 4 + 1] = cb;
            col[n * 4 + 2] = cc;
            col[n * 4 + 3] = cd;
            n++;
        }

        void triAt(double[] v, float u, float vv, int ca, int cb, int cc) {
            room();
            corners(v, 0, 3, 6);
            int o = n * 8;
            for (int k = 0; k < 4; k++) {
                uv[o + k * 2] = u;
                uv[o + k * 2 + 1] = vv;
            }
            colours(ca, cb, cc);
        }

        private void corners(double[] wp, int a, int b, int c) {
            int o = n * 12;
            System.arraycopy(wp, a, xyz, o, 3);
            System.arraycopy(wp, b, xyz, o + 3, 3);
            System.arraycopy(wp, c, xyz, o + 6, 3);
            System.arraycopy(wp, c, xyz, o + 9, 3);
        }

        private void colours(int ca, int cb, int cc) {
            col[n * 4] = ca;
            col[n * 4 + 1] = cb;
            col[n * 4 + 2] = cc;
            col[n * 4 + 3] = cc;
            n++;
        }
    }
}
