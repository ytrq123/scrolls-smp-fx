package dev.scrollsmp.fx.shattering;

import dev.scrollsmp.fx.render.FxDepth;
import dev.scrollsmp.fx.render.FxDraw;
import dev.scrollsmp.fx.render.FxStyle;
import dev.scrollsmp.fx.render.FxTex;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

final class Armour {
    static final int LACQUER = 0, EDGE = 1, CRYSTAL = 2, CORE = 3, CRACK = 4, GAP = 5, SHEEN = 6, INNER = 7, BONE = 8, FLAME = 9;
    static final boolean SPIRIT = true;
    static final boolean GLASS = true;
    static final int JADE = 0x3DFFA8, PALE = 0xCFFFEA, WHITE = 0xF4FFFA, DEEP = 0x0B6E48;

    static final class Piece {
        final int part;
        int turnWith;
        final double formFrom, formLen;
        final double[] centre = new double[3];
        float[] pos = new float[0];
        float[] nrm = new float[0];
        byte[] mat = new byte[0];
        float[] along;
        int quads;
        final double spin;
        double fade = 1;
        boolean hilt, rigid;

        Piece(int part, double formFrom, double formLen, double spin) {
            this.part = part;
            this.turnWith = part;
            this.formFrom = formFrom;
            this.formLen = formLen;
            this.spin = spin;
        }

        void add(double[][] c, double nx, double ny, double nz, int material, float[] alongs) {
            if (pos.length < (quads + 1) * 12) {
                int m = Math.max(16, quads * 2);
                pos = Arrays.copyOf(pos, m * 12);
                nrm = Arrays.copyOf(nrm, m * 3);
                mat = Arrays.copyOf(mat, m);
                along = Arrays.copyOf(along == null ? new float[0] : along, m * 4);
            }
            for (int k = 0; k < 4; k++) {
                pos[quads * 12 + k * 3] = (float) c[k][0];
                pos[quads * 12 + k * 3 + 1] = (float) c[k][1];
                pos[quads * 12 + k * 3 + 2] = (float) c[k][2];
                along[quads * 4 + k] = alongs == null ? 0 : alongs[k];
            }
            double l = Math.sqrt(nx * nx + ny * ny + nz * nz) + 1e-12;
            nrm[quads * 3] = (float) (nx / l);
            nrm[quads * 3 + 1] = (float) (ny / l);
            nrm[quads * 3 + 2] = (float) (nz / l);
            mat[quads] = (byte) material;
            quads++;
        }

        void finish() {
            double x = 0, y = 0, z = 0;
            for (int i = 0; i < quads * 4; i++) {
                x += pos[i * 3];
                y += pos[i * 3 + 1];
                z += pos[i * 3 + 2];
            }
            int n = Math.max(1, quads * 4);
            centre[0] = x / n;
            centre[1] = y / n;
            centre[2] = z / n;
        }
    }

    final List<Piece> pieces = new ArrayList<>();
    double sheathed = 1;
    private int maxQuads;

    private double[] xyz = new double[0], depth = new double[0];
    private float[] uv = new float[0];
    private int[] col = new int[0];
    private long[] order = new long[0];
    private double[] sortedXyz = new double[0], softXyz = new double[0];
    private int[] sortedCol = new int[0], softCol = new int[0];
    private final double[] w = new double[3], n = new double[3];

    Armour() {
        build();
        for (Piece p : pieces) {
            p.finish();
            maxQuads += p.quads;
        }
        xyz = new double[maxQuads * 12];
        depth = new double[maxQuads];
        uv = new float[maxQuads * 8];
        col = new int[maxQuads * 4];
        order = new long[maxQuads];
        sortedXyz = new double[maxQuads * 12];
        sortedCol = new int[maxQuads * 4];
        softXyz = new double[maxQuads * 12];
        softCol = new int[maxQuads * 4];
        Arrays.fill(uv, 0.5f);
    }

    private static final double CHEST_RX = 9.3, CHEST_RZ = 5.1, CHEST_Y = 5.7, CHEST_Z = -0.2, PLATE = 0.7;

    private void spirit() {
        int head = BlockyGiant.HEAD, chest = BlockyGiant.CHEST;
        Piece eyes = piece(head, 0.0, 0.05, 1.4);
        for (int side = -1; side <= 1; side += 2) {
            box(eyes, side * 2.3, 6.0, -6.3, 1.7, 0.5, 0.15, 0, -side * 10, side * 22, 0.05, 1, CRACK);
        }
        Piece heart = piece(chest, 0.2, 0.2, 0.6);
        box(heart, 0, 6.3, -4.7, 2.2, 2.9, 0.35, 0, 0, 45, 0.1, 1, CORE);
        box(heart, 0, 6.3, -4.95, 1.2, 1.7, 0.3, 0, 0, 45, 0.1, 1, CRACK);
        for (int side = -1; side <= 1; side += 2) {
            int upper = side > 0 ? BlockyGiant.R_ARM : BlockyGiant.L_ARM;
            int fore = side > 0 ? BlockyGiant.R_FORE : BlockyGiant.L_FORE;
            Piece fist = piece(fore, 0.48, 0.25, 1.0);
            fist.rigid = true;
            box(fist, 0, -6.9, 0, 3.0, 1.7, 3.2, 0, 0, 0, 0.7, 1, FLAME);
            box(fist, 0, -6.0, -2.6, 2.8, 0.7, 1.0, 20, 0, 0, 0.25, 1, FLAME);
            for (int f = 0; f < 4; f++) {
                box(fist, -2.1 + 1.4 * f, -7.1, -3.3, 0.58, 1.25, 0.6, 0, 0, 0, 0.18, 0.9, FLAME);
            }
            box(fist, side * 3.1, -6.7, -1.1, 0.55, 1.1, 1.2, 0, 0, 0, 0.18, 0.9, FLAME);
        }
    }

    private void build() {
        if (SPIRIT && !GLASS) {
            spirit();
            return;
        }
        helmet();
        mask();
        if (GLASS) {
            crest();
        } else {
            horns();
        }
        cuirass();
        skirt();
        for (int side = -1; side <= 1; side += 2) {
            shoulder(side);
            arm(side);
        }
        if (GLASS) {
            return;
        }
        Piece saya = piece(BlockyGiant.SAYA, 0.84, 0.1, 0.9);
        box(saya, 0, 21.9, 1.3, 2.1, 21.9, 2.7, 0, 0, 0, 0.5, 0.8, LACQUER);
        box(saya, 0, 1.2, 1.3, 2.6, 1.2, 3.3, 0, 0, 0, 0.3, 1, LACQUER);
        box(saya, 0, 8.0, 1.3, 2.4, 0.6, 3.1, 0, 0, 0, 0.2, 1, CRYSTAL);
        box(saya, 0, 30.0, 1.3, 2.2, 0.6, 2.8, 0, 0, 0, 0.2, 1, CRYSTAL);
        Piece hilt = piece(BlockyGiant.SAYA, 0.86, 0.1, 0.9);
        hilt.hilt = true;
        box(hilt, 0, -0.7, 1.3, 3.3, 0.45, 4.0, 0, 0, 0, 0.25, 1, CRYSTAL);
        box(hilt, 0, -6.6, 1.3, 1.35, 5.4, 1.7, 0, 0, 0, 0.35, 1, LACQUER);
        for (int k = 0; k < 4; k++) {
            box(hilt, 0, -2.6 - 2.5 * k, 1.3, 1.5, 0.35, 1.85, 0, 0, 0, 0.12, 1, CRYSTAL);
        }
        box(hilt, 0, -12.3, 1.3, 1.6, 0.5, 2.0, 0, 0, 0, 0.2, 1, CRYSTAL);
    }

    private void helmet() {
        int head = BlockyGiant.HEAD;
        Piece bowl = piece(head, 0.26, 0.14, 0.8);
        arc(bowl, 0, 9.9, -0.4, 6.9, 6.6, -180, 180, 12, 1.15, PLATE, -8, LACQUER);
        arc(bowl, 0, 11.9, -0.4, 6.3, 6.0, -180, 180, 12, 1.1, PLATE, -26, LACQUER);
        arc(bowl, 0, 13.7, -0.4, 4.9, 4.7, -180, 180, 10, 1.05, PLATE, -48, LACQUER);
        box(bowl, 0, 14.9, -0.4, 2.9, 0.5, 2.8, 0, 0, 0, 0.4, 0.7, LACQUER);
        box(bowl, 0, 15.7, -0.4, 0.7, 0.45, 0.7, 0, 45, 0, 0.25, 0.6, CRYSTAL);
        Piece visor = piece(head, 0.28, 0.14, 1.1);
        arc(visor, 0, 8.6, -0.9, 7.3, 7.2, -66, 66, 6, 0.6, 0.6, -40, LACQUER);
        box(visor, 0, 11.0, -7.05, 0.75, 0.95, 0.4, -8, 0, 45, 0.22, 1, CRYSTAL);
        for (int side = -1; side <= 1; side += 2) {
            box(visor, side * 8.1, 8.2, -4.6, 0.45, 1.8, 2.1, 0, -side * 34, side * 10, 0.3, 0.9, LACQUER);
        }
        for (int k = 0; k < 3; k++) {
            Piece guard = piece(head, 0.30 + 0.015 * k, 0.14, 0.9 + 0.2 * k);
            double r = 7.3 + 0.75 * k;
            arc(guard, 0, 7.6 - 1.85 * k, 0.6, r, r * 0.92, 58, 302, 11, 0.86, PLATE, 20 + 5 * k, LACQUER);
            if (k > 0) {
                arc(guard, 0, 8.5 - 1.85 * k, 0.6, r - 1.0, r * 0.92 - 1.0, 62, 298, 9, 0.22, 0.3, 0, INNER);
            }
        }
    }

    private void crest() {
        Piece blade = piece(BlockyGiant.HEAD, 0.40, 0.22, 1.6);
        box(blade, 0, 10.6, -6.1, 1.9, 0.9, 0.8, 0, 0, 0, 0.3, 1, CRYSTAL);
        box(blade, 0, 17.4, -6.0, 1.45, 6.6, 0.42, -5, 0, 0, 0.16, 0.1, CRYSTAL);
        box(blade, 0, 13.0, -6.35, 0.5, 2.6, 0.2, -5, 0, 0, 0.08, 0.6, CRACK);
    }

    private void mask() {
        int head = BlockyGiant.HEAD;
        Piece eyes = piece(head, 0.0, 0.05, 1.4);
        for (int side = -1; side <= 1; side += 2) {
            box(eyes, side * 2.2, 5.95, -6.35, 1.4, 0.36, 0.15, 0, -side * 14, side * 20, 0.05, 1, CRACK);
        }
        Piece face = piece(head, 0.12, 0.14, 0.7);
        arc(face, 0, 4.7, -0.5, 4.8, 5.5, -74, 74, 5, 3.6, PLATE, -3, LACQUER);
        box(face, 0, 4.75, -6.8, 0.75, 1.15, 0.8, -14, 0, 0, 0.22, 0.55, LACQUER);
        if (GLASS) {
            box(face, 0, 2.05, -6.25, 3.0, 1.55, 0.4, 4, 0, 0, 0.3, 0.8, LACQUER);
            for (int k = 0; k < 3; k++) {
                box(face, 0, 2.95 - 0.75 * k, -6.7, 2.5 - 0.35 * k, 0.14, 0.2, 4, 0, 0, 0.05, 1, SHEEN);
            }
        } else {
            box(face, 0, 1.95, -6.05, 2.3, 1.0, 0.15, 0, 0, 0, 0.05, 1, INNER);
        }
        box(face, 0, 3.4, -6.6, 2.1, 0.32, 0.5, -6, 0, 0, 0.14, 1, LACQUER);
        for (int side = -1; side <= 1; side += 2) {
            box(face, side * 3.1, 2.5, -5.95, 1.05, 0.8, 0.15, 0, -side * 16, side * 24, 0.05, 1, INNER);
            box(face, side * 3.0, 3.85, -6.45, 1.15, 0.32, 0.5, -6, -side * 16, side * 24, 0.14, 1, LACQUER);
            box(face, side * 3.9, 4.6, -5.3, 0.5, 1.2, 0.5, 0, -side * 34, side * 14, 0.18, 0.9, LACQUER);
            box(face, side * 1.3, 4.4, -6.5, 0.2, 0.9, 0.3, 0, 0, -side * 28, 0.08, 1, LACQUER);
        }
        for (int k = 0; k < (GLASS ? 0 : 8); k++) {
            double x = -2.8 + 0.8 * k, fang = Math.abs(Math.abs(x) - 2.0) < 0.1 ? 1 : 0;
            box(face, x, 2.72 + 0.085 * x * x - 0.3 * fang, -6.5 - 0.1 * fang, 0.3 + 0.12 * fang, 0.42 + 0.5 * fang,
                    0.26 + 0.1 * fang, 0, 0, 180, 0.1, 0.25, BONE);
        }
        Piece brows = piece(head, 0.14, 0.14, 1.3);
        for (int side = -1; side <= 1; side += 2) {
            box(brows, side * 2.25, 7.1, -6.65, 1.85, 0.55, 0.6, 0, -side * 14, side * 21, 0.2, 1, LACQUER);
            box(brows, side * 0.95, 8.0, -6.5, 0.85, 0.45, 0.45, 0, 0, side * 32, 0.18, 0.8, LACQUER);
        }
        box(brows, 0, 8.15, -6.75, 0.5, 0.75, 0.3, 0, 0, 45, 0.15, 1, CRYSTAL);
        Piece jaw = piece(head, 0.16, 0.14, 1.1);
        box(jaw, 0, 0.4, -5.7, 2.9, 0.6, 0.9, 12, 0, 0, 0.3, 0.75, LACQUER);
        for (int k = 0; k < (GLASS ? 0 : 6); k++) {
            double x = -2.0 + 0.8 * k;
            box(jaw, x, 1.2 + 0.1 * x * x, -6.4, 0.28, 0.36, 0.25, 0, 0, 0, 0.1, 0.3, BONE);
        }
        for (int side = -1; side <= 1; side += 2) {
            box(jaw, side * 3.7, 1.3, -4.9, 0.6, 1.3, 1.3, 0, -side * 40, side * 20, 0.25, 0.9, LACQUER);
            if (!GLASS) {
                box(jaw, side * 3.0, 2.1, -6.45, 0.48, 1.25, 0.45, 0, 0, -side * 10, 0.16, 0.12, BONE);
            }
        }
    }

    private void horns() {
        double[][] ctrl = {{3.0, 10.2, -6.3}, {6.0, 10.5, -6.6}, {9.0, 11.9, -6.7}, {11.3, 14.2, -6.4},
                {12.6, 17.2, -6.1}, {12.9, 20.2, -5.7}, {12.2, 22.9, -5.3}};
        int steps = 18;
        for (int side = -1; side <= 1; side += 2) {
            Piece horn = piece(BlockyGiant.HEAD, 0.40, 0.22, 1.6);
            double[][] path = new double[steps + 1][];
            double[] radius = new double[steps + 1];
            for (int i = 0; i <= steps; i++) {
                double u = i / (double) steps;
                path[i] = spline(ctrl, u);
                path[i][0] *= side;
                radius[i] = i == steps ? 0 : 1.95 * Math.pow(1 - u, 0.62) * (0.72 + 0.28 * Math.min(1, u / 0.12));
            }
            crystal(horn, path, radius, 6, 0.74);
        }
    }

    private static double[] spline(double[][] c, double u) {
        double f = u * (c.length - 1);
        int i = Math.min(c.length - 2, (int) f);
        double t = f - i;
        double[] p0 = c[Math.max(0, i - 1)], p1 = c[i], p2 = c[i + 1], p3 = c[Math.min(c.length - 1, i + 2)];
        double[] out = new double[3];
        for (int k = 0; k < 3; k++) {
            out[k] = 0.5 * (2 * p1[k] + (p2[k] - p0[k]) * t + (2 * p0[k] - 5 * p1[k] + 4 * p2[k] - p3[k]) * t * t
                    + (3 * p1[k] - p0[k] - 3 * p2[k] + p3[k]) * t * t * t);
        }
        return out;
    }

    private void cuirass() {
        int chest = BlockyGiant.CHEST;
        Piece plate = piece(chest, 0.80, 0.12, 0.6);
        arc(plate, 0, CHEST_Y, CHEST_Z, CHEST_RX, CHEST_RZ, -108, 108, 7, 2.55, PLATE, -4, LACQUER);
        arc(plate, 0, 8.6, CHEST_Z, 6.4, 4.3, -100, 100, 5, 0.5, 0.6, -18, LACQUER);
        arc(plate, 0, 10.4, 0.2, 4.4, 3.9, -150, 150, 8, 1.5, 0.6, 8, LACQUER);
        arc(plate, 0, 12.6, 0.2, 3.9, 3.5, -150, 150, 8, 1.0, 0.6, 4, LACQUER);
        crack(plate, 0.2, new double[][]{{-4.6, 7.7}, {-3.2, 6.7}, {-3.6, 5.7}, {-2.0, 5.0}, {-2.3, 4.1}, {-0.9, 3.6}});
        crack(plate, 0.17, new double[][]{{-2.0, 5.0}, {-0.6, 5.7}, {0.5, 5.2}, {1.2, 6.1}, {2.6, 5.8}});
        crack(plate, 0.14, new double[][]{{0.5, 5.2}, {0.9, 4.3}, {2.1, 4.0}, {2.5, 3.4}});
        crack(plate, 0.14, new double[][]{{4.9, 7.9}, {4.0, 7.0}, {4.4, 6.3}, {3.3, 5.6}});
        double[] rx = {8.5, 7.7, 7.0, 6.5}, rz = {4.8, 4.5, 4.2, 4.0};
        for (int k = 0; k < 4; k++) {
            Piece lame = piece(chest, 0.81 + 0.01 * k, 0.12, 0.5 + 0.15 * k);
            double y = 2.15 - 1.8 * k;
            arc(lame, 0, y, CHEST_Z, rx[k], rz[k], -112, 112, 7, 1.02, PLATE, 9, LACQUER);
            arc(lame, 0, y + 0.9, CHEST_Z, rx[k] - 0.75, rz[k] - 0.75, -108, 108, 6, 0.24, 0.3, 0, INNER);
        }
        Piece belt = piece(chest, 0.85, 0.1, 0.7);
        arc(belt, 0, -4.35, CHEST_Z, 6.55, 4.05, -115, 115, 7, 0.5, 0.75, 0, LACQUER);
        box(belt, 0, -4.35, CHEST_Z - 4.6, 0.8, 0.8, 0.4, 0, 0, 45, 0.25, 1, CRYSTAL);
    }

    private void skirt() {
        int chest = BlockyGiant.CHEST;
        double[] fade = {1, 0.85, 0.55, 0.25};
        for (int j = -3; j <= 3; j++) {
            double mid = j * 33.0;
            for (int r = 0; r < 4; r++) {
                Piece panel = piece(chest, 0.86, 0.1, 1.0 + 0.1 * Math.abs(j));
                panel.fade = fade[r];
                double y = -5.75 - 1.85 * r;
                double ex = 6.6 + 0.75 * r, ez = 4.3 + 0.7 * r;
                arc(panel, 0, y, CHEST_Z, ex, ez, mid - 14, mid + 14, 2, 1.0, PLATE * 0.9, 10 + 3 * r, LACQUER);
                arc(panel, 0, y + 0.92, CHEST_Z, ex - 0.8, ez - 0.8, mid - 12, mid + 12, 2, 0.22, 0.3, 0, INNER);
            }
        }
    }

    private void shoulder(int side) {
        int arm = side > 0 ? BlockyGiant.R_ARM : BlockyGiant.L_ARM;
        Piece cap = piece(arm, 0.62, 0.12, 1.2);
        cap.turnWith = BlockyGiant.CHEST;
        arc(cap, side * 2.2, 4.4, 0.6, 6.0, 6.6, side * 52 - 70, side * 52 + 70, 6, 0.95, PLATE, -42, LACQUER);
        box(cap, side * 2.4, 5.3, 0, 3.4, 0.45, 5.0, 0, 0, -side * 8, 0.35, 0.8, LACQUER);
        for (int k = 0; k < 5; k++) {
            Piece lame = piece(arm, 0.63 + 0.012 * k, 0.12, 1.0 + 0.15 * k);
            lame.turnWith = BlockyGiant.CHEST;
            double cx = side * (2.6 + 0.3 * k), y = 2.4 - 1.9 * k;
            double rx = 6.2 + 0.12 * k, rz = 6.8 + 0.12 * k;
            arc(lame, cx, y, 0.6, rx, rz, side * 52 - 60, side * 52 + 60, 5, 1.08, PLATE, 8 + 1.5 * k, LACQUER);
            arc(lame, cx, y + 1.0, 0.6, rx - 0.8, rz - 0.8, side * 52 - 54, side * 52 + 54, 4, 0.2, 0.3, 0, INNER);
        }
    }

    private void arm(int side) {
        int upper = side > 0 ? BlockyGiant.R_ARM : BlockyGiant.L_ARM;
        int fore = side > 0 ? BlockyGiant.R_FORE : BlockyGiant.L_FORE;
        Piece guard = piece(upper, 0.72, 0.1, 1.1);
        for (int k = 0; k < 6; k++) {
            arc(guard, 0, -0.6 - 0.9 * k, 0, 3.3 - 0.05 * k, 3.3 - 0.05 * k, -180, 180, 8, 0.5, 0.6, 2, LACQUER);
        }
        Piece kote = piece(fore, 0.74, 0.1, 1.0);
        box(kote, 0, 0.1, -0.4, 2.0, 1.5, 2.8, 0, 0, 0, 0.5, 0.85, LACQUER);
        for (int k = 0; k < 5; k++) {
            arc(kote, 0, -0.7 - 0.88 * k, 0, 3.1 - 0.08 * k, 3.1 - 0.08 * k, -180, 180, 8, 0.5, 0.6, 2, LACQUER);
        }
        arc(kote, 0, -5.05, 0, 3.5, 3.5, -180, 180, 8, 0.45, 0.6, -14, LACQUER);
        arc(kote, 0, -5.6, 0, 2.9, 2.9, -180, 180, 8, 0.2, 0.3, 0, INNER);
        Piece fist = piece(fore, 0.76, 0.1, 1.0);
        fist.rigid = true;
        box(fist, 0, -6.9, 0, 3.0, 1.6, 3.2, 0, 0, 0, 0.55, 1, LACQUER);
        box(fist, 0, -6.0, -2.6, 2.8, 0.65, 1.0, 20, 0, 0, 0.25, 1, LACQUER);
        for (int f = 0; f < 4; f++) {
            box(fist, -2.1 + 1.4 * f, -7.1, -3.3, 0.58, 1.25, 0.6, 0, 0, 0, 0.18, 0.9, LACQUER);
        }
        box(fist, side * 3.1, -6.7, -1.1, 0.55, 1.1, 1.2, 0, 0, 0, 0.18, 0.9, LACQUER);
    }

    private static float growth;

    private static void arc(Piece p, double cx, double cy, double cz, double rx, double rz, double from, double to,
                            int n, double halfH, double thick, double flare, int material) {
        double step = Math.toRadians((to - from) / n);
        for (int i = 0; i < n; i++) {
            double a = Math.toRadians(from) + step * (i + 0.5);
            double sin = Math.sin(a), cos = Math.cos(a);
            double halfW = Math.hypot(rx * cos, rz * sin) * Math.tan(step / 2) * 1.05;
            double yaw = Math.toDegrees(Math.atan2(rz * sin, rx * cos));
            plate(p, cx + rx * sin, cy, cz - rz * cos, halfW, halfH, thick / 2, flare, -yaw, material);
        }
    }

    private static void plate(Piece p, double cx, double cy, double cz, double hx, double hy, double hz, double tilt,
                              double yaw, int material) {
        double c = Math.min(0.3, 0.42 * Math.min(hx, Math.min(hy, hz * 2)));
        double fx = hx - c, fy = hy - c, back = hz, front = -hz, mid = -hz + c;
        int rim = material == LACQUER ? GAP : material;
        int top = material == LACQUER ? SHEEN : material;
        face(p, new double[][]{{-fx, -fy, front}, {fx, -fy, front}, {fx, fy, front}, {-fx, fy, front}}, 0, 0, -1,
                cx, cy, cz, tilt, yaw, material);
        face(p, new double[][]{{-fx, fy, front}, {fx, fy, front}, {fx, hy, mid}, {-fx, hy, mid}}, 0, 1, -1,
                cx, cy, cz, tilt, yaw, top);
        face(p, new double[][]{{-fx, -fy, front}, {fx, -fy, front}, {fx, -hy, mid}, {-fx, -hy, mid}}, 0, -1, -1,
                cx, cy, cz, tilt, yaw, rim);
        face(p, new double[][]{{fx, -fy, front}, {fx, fy, front}, {hx, fy, mid}, {hx, -fy, mid}}, 1, 0, -1,
                cx, cy, cz, tilt, yaw, material);
        face(p, new double[][]{{-fx, -fy, front}, {-fx, fy, front}, {-hx, fy, mid}, {-hx, -fy, mid}}, -1, 0, -1,
                cx, cy, cz, tilt, yaw, material);
        face(p, new double[][]{{-fx, hy, mid}, {fx, hy, mid}, {fx, hy, back}, {-fx, hy, back}}, 0, 1, 0,
                cx, cy, cz, tilt, yaw, material);
        face(p, new double[][]{{-fx, -hy, mid}, {fx, -hy, mid}, {fx, -hy, back}, {-fx, -hy, back}}, 0, -1, 0,
                cx, cy, cz, tilt, yaw, material);
        face(p, new double[][]{{hx, -fy, mid}, {hx, fy, mid}, {hx, fy, back}, {hx, -fy, back}}, 1, 0, 0,
                cx, cy, cz, tilt, yaw, material);
        face(p, new double[][]{{-hx, -fy, mid}, {-hx, fy, mid}, {-hx, fy, back}, {-hx, -fy, back}}, -1, 0, 0,
                cx, cy, cz, tilt, yaw, material);
    }

    private static void face(Piece p, double[][] q, double ox, double oy, double oz, double cx, double cy, double cz,
                             double tilt, double yaw, int material) {
        double[] n = normal(q);
        if (n[0] * ox + n[1] * oy + n[2] * oz < 0) {
            double[] t = q[1];
            q[1] = q[3];
            q[3] = t;
        }
        emit(p, q, cx, cy, cz, 1, tilt, yaw, 0, 1, material);
    }

    private Piece piece(int part, double formFrom, double formLen, double spin) {
        Piece p = new Piece(part, formFrom, formLen, spin);
        pieces.add(p);
        return p;
    }

    private static void box(Piece p, double cx, double cy, double cz, double hx, double hy, double hz, double rx,
                            double ry, double rz, double c, double taper, int material) {
        c = Math.min(c, 0.45 * Math.min(hx, Math.min(hy, hz)));
        int edge = material == LACQUER ? SHEEN : material;
        double[][] q = new double[4][];
        for (int axis = 0; axis < 3; axis++) {
            for (int sign = -1; sign <= 1; sign += 2) {
                int a1 = (axis + 1) % 3, a2 = (axis + 2) % 3;
                double[] h = {hx, hy, hz};
                int[][] uvs = {{-1, -1}, {1, -1}, {1, 1}, {-1, 1}};
                for (int k = 0; k < 4; k++) {
                    double[] v = new double[3];
                    v[axis] = sign * h[axis];
                    v[a1] = uvs[k][0] * (h[a1] - c);
                    v[a2] = uvs[k][1] * (h[a2] - c);
                    q[sign > 0 ? k : 3 - k] = v;
                }
                emit(p, q, cx, cy, cz, hy, rx, ry, rz, taper, material);
            }
        }
        double[] h = {hx, hy, hz};
        for (int axis = 0; axis < 3; axis++) {
            int a1 = (axis + 1) % 3, a2 = (axis + 2) % 3;
            for (int s1 = -1; s1 <= 1; s1 += 2) {
                for (int s2 = -1; s2 <= 1; s2 += 2) {
                    double[] v0 = new double[3], v1 = new double[3], v2 = new double[3], v3 = new double[3];
                    v0[axis] = -(h[axis] - c);
                    v1[axis] = h[axis] - c;
                    v2[axis] = h[axis] - c;
                    v3[axis] = -(h[axis] - c);
                    v0[a1] = v1[a1] = s1 * h[a1];
                    v0[a2] = v1[a2] = s2 * (h[a2] - c);
                    v2[a1] = v3[a1] = s1 * (h[a1] - c);
                    v2[a2] = v3[a2] = s2 * h[a2];
                    boolean flip = s1 * s2 < 0;
                    q[0] = flip ? v3 : v0;
                    q[1] = flip ? v2 : v1;
                    q[2] = flip ? v1 : v2;
                    q[3] = flip ? v0 : v3;
                    emit(p, q, cx, cy, cz, hy, rx, ry, rz, taper, edge);
                }
            }
        }
        for (int sx = -1; sx <= 1; sx += 2) {
            for (int sy = -1; sy <= 1; sy += 2) {
                for (int sz = -1; sz <= 1; sz += 2) {
                    double[] a = {sx * hx, sy * (hy - c), sz * (hz - c)}, b = {sx * (hx - c), sy * hy, sz * (hz - c)},
                            d = {sx * (hx - c), sy * (hy - c), sz * hz};
                    boolean flip = sx * sy * sz < 0;
                    q[0] = a;
                    q[1] = flip ? d : b;
                    q[2] = flip ? b : d;
                    q[3] = q[2];
                    emit(p, q, cx, cy, cz, hy, rx, ry, rz, taper, edge);
                }
            }
        }
    }

    private static void emit(Piece p, double[][] q, double cx, double cy, double cz, double hy, double rx, double ry,
                             double rz, double taper, int material) {
        double[][] out = new double[4][3];
        for (int k = 0; k < 4; k++) {
            double x = q[k][0], y = q[k][1], z = q[k][2];
            double s = 1 + (taper - 1) * (y + hy) / (2 * hy);
            x *= s;
            z *= s;
            double[] v = rotate(x, y, z, rx, ry, rz);
            out[k][0] = v[0] + cx;
            out[k][1] = v[1] + cy;
            out[k][2] = v[2] + cz;
        }
        double[] nrm = normal(out);
        p.add(out, nrm[0], nrm[1], nrm[2], material, material == CRYSTAL ? new float[]{growth, growth, growth, growth} : null);
    }

    private static double[] normal(double[][] c) {
        double ax = c[2][0] - c[0][0], ay = c[2][1] - c[0][1], az = c[2][2] - c[0][2];
        double bx = c[3][0] - c[1][0], by = c[3][1] - c[1][1], bz = c[3][2] - c[1][2];
        double nx = ay * bz - az * by, ny = az * bx - ax * bz, nz = ax * by - ay * bx;
        if (nx * nx + ny * ny + nz * nz < 1e-10) {
            ax = c[1][0] - c[0][0];
            ay = c[1][1] - c[0][1];
            az = c[1][2] - c[0][2];
            bx = c[2][0] - c[0][0];
            by = c[2][1] - c[0][1];
            bz = c[2][2] - c[0][2];
            nx = ay * bz - az * by;
            ny = az * bx - ax * bz;
            nz = ax * by - ay * bx;
        }
        return new double[]{nx, ny, nz};
    }

    private static double[] rotate(double x, double y, double z, double rxDeg, double ryDeg, double rzDeg) {
        double a = Math.toRadians(rxDeg), b = Math.toRadians(ryDeg), c = Math.toRadians(rzDeg);
        double y1 = y * Math.cos(a) - z * Math.sin(a), z1 = y * Math.sin(a) + z * Math.cos(a);
        double x2 = x * Math.cos(b) + z1 * Math.sin(b), z2 = -x * Math.sin(b) + z1 * Math.cos(b);
        double x3 = x2 * Math.cos(c) - y1 * Math.sin(c), y3 = x2 * Math.sin(c) + y1 * Math.cos(c);
        return new double[]{x3, y3, z2};
    }

    private static void crystal(Piece p, double[][] path, double[] radius, int sides, double flat) {
        int m = path.length;
        double[][][] ring = new double[m][sides][];
        double[] ux = new double[3], uy = new double[3];
        for (int i = 0; i < m; i++) {
            double[] a = path[Math.max(0, i - 1)], b = path[Math.min(m - 1, i + 1)];
            double tx = b[0] - a[0], ty = b[1] - a[1], tz = b[2] - a[2];
            double tl = Math.sqrt(tx * tx + ty * ty + tz * tz) + 1e-12;
            tx /= tl;
            ty /= tl;
            tz /= tl;
            double fx = 0, fy = 0, fz = -1, d = fx * tx + fy * ty + fz * tz;
            ux[0] = fx - d * tx;
            ux[1] = fy - d * ty;
            ux[2] = fz - d * tz;
            double ul = Math.sqrt(ux[0] * ux[0] + ux[1] * ux[1] + ux[2] * ux[2]) + 1e-12;
            ux[0] /= ul;
            ux[1] /= ul;
            ux[2] /= ul;
            uy[0] = ty * ux[2] - tz * ux[1];
            uy[1] = tz * ux[0] - tx * ux[2];
            uy[2] = tx * ux[1] - ty * ux[0];
            for (int k = 0; k < sides; k++) {
                double ang = 2 * Math.PI * (k + 0.5) / sides;
                double cu = Math.cos(ang) * radius[i] * flat, cv = Math.sin(ang) * radius[i];
                ring[i][k] = new double[]{path[i][0] + ux[0] * cu + uy[0] * cv, path[i][1] + ux[1] * cu + uy[1] * cv,
                        path[i][2] + ux[2] * cu + uy[2] * cv};
            }
        }
        double total = 0;
        double[] at = new double[m];
        for (int i = 1; i < m; i++) {
            total += dist(path[i], path[i - 1]);
            at[i] = total;
        }
        double[][] q = new double[4][];
        for (int i = 0; i + 1 < m; i++) {
            float a0 = (float) (at[i] / total), a1 = (float) (at[i + 1] / total);
            for (int k = 0; k < sides; k++) {
                int k2 = (k + 1) % sides;
                q[0] = ring[i][k];
                q[1] = ring[i][k2];
                q[2] = ring[i + 1][k2];
                q[3] = ring[i + 1][k];
                double[] nrm = normal(q);
                double ox = (q[0][0] + q[2][0]) / 2 - (path[i][0] + path[i + 1][0]) / 2,
                        oy = (q[0][1] + q[2][1]) / 2 - (path[i][1] + path[i + 1][1]) / 2,
                        oz = (q[0][2] + q[2][2]) / 2 - (path[i][2] + path[i + 1][2]) / 2;
                if (nrm[0] * ox + nrm[1] * oy + nrm[2] * oz < 0) {
                    double[] t = q[1];
                    q[1] = q[3];
                    q[3] = t;
                    nrm[0] = -nrm[0];
                    nrm[1] = -nrm[1];
                    nrm[2] = -nrm[2];
                }
                float[] al = new float[4];
                for (int c = 0; c < 4; c++) {
                    al[c] = isRing(q[c], ring[i]) ? a0 : a1;
                }
                p.add(q, nrm[0], nrm[1], nrm[2], CRYSTAL, al);
            }
        }
        double[] c0 = path[0];
        for (int k = 0; k < sides; k++) {
            q[0] = c0;
            q[1] = ring[0][(k + 1) % sides];
            q[2] = ring[0][k];
            q[3] = q[2];
            double[] nrm = normal(q);
            p.add(q, nrm[0], nrm[1], nrm[2], CRYSTAL, new float[4]);
        }
    }

    private static boolean isRing(double[] v, double[][] ring) {
        for (double[] r : ring) {
            if (r == v) {
                return true;
            }
        }
        return false;
    }

    private static double dist(double[] a, double[] b) {
        return Math.sqrt(Stage.sq(a[0] - b[0]) + Stage.sq(a[1] - b[1]) + Stage.sq(a[2] - b[2]));
    }

    private static void crack(Piece p, double width, double[][] line) {
        double[][] q = new double[4][];
        for (int i = 0; i + 1 < line.length; i++) {
            double x0 = line[i][0], y0 = line[i][1], x1 = line[i + 1][0], y1 = line[i + 1][1];
            double dx = x1 - x0, dy = y1 - y0, l = Math.hypot(dx, dy) + 1e-9;
            double w0 = width * (1 - i / (double) (line.length - 1)) + 0.04, w1 = width * (1 - (i + 1) / (double) (line.length - 1)) + 0.04;
            double nx = -dy / l, ny = dx / l;
            q[0] = new double[]{x0 - nx * w0, y0 - ny * w0, plateFront(x0 - nx * w0)};
            q[1] = new double[]{x1 - nx * w1, y1 - ny * w1, plateFront(x1 - nx * w1)};
            q[2] = new double[]{x1 + nx * w1, y1 + ny * w1, plateFront(x1 + nx * w1)};
            q[3] = new double[]{x0 + nx * w0, y0 + ny * w0, plateFront(x0 + nx * w0)};
            p.add(q, 0, 0, -1, CORE, null);
        }
    }

    private static double plateFront(double x) {
        double share = Math.min(0.98, Math.abs(x) / CHEST_RX);
        return CHEST_Z - CHEST_RZ * Math.sqrt(1 - share * share) - PLATE / 2 - 0.3;
    }

    void draw(Stage s, double[][] frame, double unit, double form, double burstAge, double[] blast, double glow,
              double flash, double sec, int layer) {
        int quads = 0;
        double bx = s.fx, bz = s.fz;
        for (int pi = 0; pi < pieces.size(); pi++) {
            Piece p = pieces.get(pi);
            double[] f = frame[p.part], r = frame[p.turnWith];
            if (f == null || r == null) {
                continue;
            }
            double grown = Stage.clamp01((form - p.formFrom) / p.formLen);
            if (grown <= 0) {
                continue;
            }
            double cool = Stage.smooth((form - p.formFrom - p.formLen * 0.5) / 0.1);
            double alpha = Stage.smooth(grown / 0.8) * p.fade * (p.hilt ? sheathed : 1);
            if (SPIRIT && burstAge >= 0) {
                alpha *= Math.exp(-burstAge / 0.18);
            }
            if (alpha <= 0.003) {
                continue;
            }
            double ox = 0, oy = 0, oz = 0, spinA = 0, sax = 0, say = 1, saz = 0, hot = 0;
            if (burstAge >= 0) {
                double fade = 1 - Stage.smooth((burstAge - 2.2) / 1.3);
                if (fade <= 0.003) {
                    continue;
                }
                alpha *= fade;
                hot = 0.7 * Math.exp(-burstAge * 1.6);
                double[] wc = p.turnWith == p.part ? toFigure(f, p.centre, new double[3]) : joint(f, r, p.centre, new double[3]);
                double dx = wc[0] - blast[0], dy = wc[1] - blast[1], dz = wc[2] - blast[2];
                double dl = Math.sqrt(dx * dx + dy * dy + dz * dz) + 1e-6;
                double h = Stage.hash(pi * 31 + 7);
                double speed = 9 + 9 * h;
                double travel = speed * (1 - Math.exp(-burstAge * 1.4)) / 1.4;
                ox = dx / dl * travel;
                oy = dy / dl * travel + 6 * burstAge - 6 * burstAge * burstAge;
                oz = dz / dl * travel;
                spinA = p.spin * burstAge * (2 + 2 * h);
                sax = Stage.hash(pi * 31 + 8) - 0.5;
                say = Stage.hash(pi * 31 + 9) - 0.5;
                saz = Stage.hash(pi * 31 + 10) - 0.5;
                double sl = Math.sqrt(sax * sax + say * say + saz * saz) + 1e-9;
                sax /= sl;
                say /= sl;
                saz /= sl;
            }
            double[] cf = p.turnWith == p.part ? toFigure(f, p.centre, new double[3]) : joint(f, r, p.centre, new double[3]);
            if (burstAge < 0) {
                alpha *= Stage.smooth((cf[1] - (s.levelPx - 5)) / 7.0);
                if (alpha <= 0.003) {
                    continue;
                }
            }
            if (burstAge >= 0) {
                toWorld(s, unit, cf[0] + ox, cf[1] + oy, cf[2] + oz, w, 0);
                float size = (float) (unit * (5 + 4 * hot));
                s.d.billboard(FxTex.GLOW_SOFT, w[0], w[1], w[2], size, size, 0, Stage.argb(JADE, 0.45 * alpha * (0.35 + hot)),
                        FxStyle.GLOW.layer(layer - 1));
            }
            for (int q = 0; q < p.quads; q++) {
                int material = p.mat[q];
                rotN(r, p.nrm[q * 3], p.nrm[q * 3 + 1], p.nrm[q * 3 + 2], n);
                if (spinA != 0) {
                    turn(n, sax, say, saz, spinA);
                }
                figDir(s, n);
                double mx = 0, my = 0, mz = 0;
                int base = quads * 12;
                if (material == CRYSTAL) {
                    float lo = Math.min(Math.min(p.along[q * 4], p.along[q * 4 + 1]), Math.min(p.along[q * 4 + 2], p.along[q * 4 + 3]));
                    if (lo > grown * 1.02) {
                        continue;
                    }
                }
                for (int k = 0; k < 4; k++) {
                    int o = q * 12 + k * 3;
                    double lx = p.pos[o] - p.centre[0], ly = p.pos[o + 1] - p.centre[1], lz = p.pos[o + 2] - p.centre[2];
                    if (p.rigid) {
                        rotN(r, lx * f[12], ly * f[12], lz * f[14], w);
                    } else if (p.turnWith == p.part) {
                        rotN(r, lx * f[12], ly * f[13], lz * f[14], w);
                    } else {
                        rotN(r, lx, ly, lz, w);
                    }
                    if (spinA != 0) {
                        turn(w, sax, say, saz, spinA);
                    }
                    double fx = cf[0] + w[0] + ox, fy = cf[1] + w[1] + oy, fz = cf[2] + w[2] + oz;
                    toWorld(s, unit, fx, fy, fz, xyz, base + k * 3);
                    mx += xyz[base + k * 3];
                    my += xyz[base + k * 3 + 1];
                    mz += xyz[base + k * 3 + 2];
                }
                mx /= 4;
                my /= 4;
                mz /= 4;
                double ex = s.camX - mx, ey = s.camY - my, ez = s.camZ - mz;
                double el = Math.sqrt(ex * ex + ey * ey + ez * ez) + 1e-9;
                ex /= el;
                ey /= el;
                ez /= el;
                double ndv = n[0] * ex + n[1] * ey + n[2] * ez;
                if (ndv < -0.02 && material != CRACK && material != CORE) {
                    continue;
                }
                ndv = Math.max(0, ndv);
                int argb = shade(material, ndv, n, ex, ey, ez, bx, bz, alpha, cool, glow, flash, hot, sec, q, grown,
                        material == CRYSTAL && p.along != null ? p.along[q * 4] : 0);
                if ((argb >>> 24) == 0) {
                    continue;
                }
                for (int k = 0; k < 4; k++) {
                    col[quads * 4 + k] = argb;
                }
                depth[quads] = material == CRACK || material == CORE ? el - 2 * unit : el;
                quads++;
            }
        }
        if (quads == 0) {
            return;
        }
        for (int i = 0; i < quads; i++) {
            order[i] = ((long) Math.max(0, depth[i] * 1000) << 16) | i;
        }
        Arrays.sort(order, 0, quads);
        int solid = 0, soft = 0;
        for (int i = 0; i < quads; i++) {
            int src = (int) (order[quads - 1 - i] & 0xFFFF);
            if ((col[src * 4] >>> 24) >= 250) {
                System.arraycopy(xyz, src * 12, sortedXyz, solid * 12, 12);
                System.arraycopy(col, src * 4, sortedCol, solid * 4, 4);
                solid++;
            } else {
                System.arraycopy(xyz, src * 12, softXyz, soft * 12, 12);
                System.arraycopy(col, src * 4, softCol, soft * 4, 4);
                soft++;
            }
        }
        FxStyle style = FxStyle.EMISSIVE.layer(layer).bloom(true);
        if (solid > 0) {
            s.d.quads(FxTex.WHITE, sortedXyz, uv, sortedCol, solid, style.depth(FxDepth.TEST_WRITE));
        }
        if (soft > 0) {
            s.d.quads(FxTex.WHITE, softXyz, uv, softCol, soft, style);
        }
    }

    private static int shade(int material, double ndv, double[] n, double ex, double ey, double ez, double bx, double bz,
                             double alpha, double cool, double glow, double flash, double hot, double sec, int q,
                             double grown, double along) {
        double edge = 1 - ndv;
        double r, g, b, a = alpha;
        double white = flash * (0.012 + 0.04 * ndv);
        switch (material) {
            case LACQUER, SHEEN -> {
                if (GLASS) {
                    double fres = edge * edge;
                    double k = 0.26 + 0.5 * fres + (material == SHEEN ? 0.26 : 0) + 0.22 * glow
                            + 0.05 * Math.sin(sec * 2.1 + q * 0.7) + 0.1 * Math.max(0, n[1]);
                    r = 0.1 * k + 0.4 * Math.max(0, k - 0.8);
                    g = 0.94 * k;
                    b = 0.6 * k + 0.25 * Math.max(0, k - 0.8);
                    a = alpha * (material == SHEEN ? 0.9 : 0.46 + 0.42 * fres);
                    break;
                }
                double key = 0.085 + 0.17 * Math.max(0, n[1] * 0.45 + ndv * 0.55);
                if (material == SHEEN) {
                    key += 0.13;
                }
                double rim = edge * edge * edge * 0.3 * (0.6 + 0.4 * Math.max(0, -(n[0] * bx + n[2] * bz)))
                        * (1 - 0.6 * Math.max(0, n[1]));
                double hx = ex, hy = ey + 1.4, hz = ez;
                double hl = Math.sqrt(hx * hx + hy * hy + hz * hz);
                double spec = Stage.ipow(Math.max(0, (n[0] * hx + n[1] * hy + n[2] * hz) / hl), 22) * 0.2;
                double under = Math.max(0, -n[1]) * 0.07 * (1 + glow);
                r = key * 0.7 + rim * 0.2 + spec * 0.6 + under * 0.2;
                g = key * 1.0 + rim * 1.0 + spec * 0.9 + under;
                b = key * 0.9 + rim * 0.66 + spec * 0.8 + under * 0.66;
            }
            case GAP -> {
                double k = (GLASS ? 0.75 : 0.24) + 0.12 * glow + (GLASS ? 0.12 : 0.02) * Math.sin(sec * 1.6 + q * 0.21);
                r = 0.14 * k;
                g = 0.86 * k;
                b = 0.56 * k;
            }
            case BONE -> {
                double k = 0.46 + 0.42 * Math.max(0, n[1] * 0.3 + ndv * 0.7) + 0.2 * glow;
                r = 0.74 * k;
                g = 0.92 * k;
                b = 0.8 * k;
            }
            case INNER -> {
                double k = 0.17 + 0.62 * glow + 0.03 * Math.sin(sec * 1.3 + q * 0.11);
                r = 0.16 * k;
                g = 0.9 * k;
                b = 0.6 * k;
            }
            case EDGE -> {
                double k = 0.42 + 0.3 * glow + 0.06 * Math.sin(sec * 2.1 + q * 0.37);
                r = 0.16 * k;
                g = 0.92 * k;
                b = 0.6 * k;
            }
            case CRYSTAL -> {
                double fres = 0.86 + 0.34 * edge * edge;
                double hx = ex, hy = ey + 1.2, hz = ez;
                double hl = Math.sqrt(hx * hx + hy * hy + hz * hz);
                double glint = Stage.ipow(Math.max(0, (n[0] * hx + n[1] * hy + n[2] * hz) / hl), 16) * 0.8;
                double facet = 0.84 + 0.16 * Math.sin(q * 2.3);
                double k = (0.5 + 0.3 * glow) * fres * facet + 0.22 * along;
                r = 0.12 * k + glint * 0.8;
                g = 0.95 * k + glint;
                b = 0.62 * k + glint * 0.9;
                a = alpha * 0.94;
            }
            case FLAME -> {
                double inner = ndv * ndv;
                double lick = 0.5 + 0.5 * Math.sin(sec * 2.6 + q * 1.7 + bx * 0.6);
                double k = 0.2 + 0.62 * inner + 0.12 * lick + 0.3 * glow;
                r = 0.06 * k + 0.5 * Math.max(0, k - 0.8);
                g = 0.9 * k + 0.25 * Math.max(0, k - 0.8);
                b = 0.5 * k + 0.3 * Math.max(0, k - 0.8);
            }
            case CORE -> {
                double k = 0.55 + 0.45 * glow + 0.12 * Math.sin(sec * 1.7);
                r = 0.3 * k;
                g = 1.0 * k;
                b = 0.7 * k;
            }
            default -> {
                double k = 0.9 + 0.6 * glow + 0.15 * Math.sin(sec * 3.3 + q);
                r = 0.55 * k;
                g = 1.0 * k;
                b = 0.82 * k;
            }
        }
        if ((material == LACQUER || material == SHEEN || material == GAP) && cool < 1) {
            double h = 1 - cool;
            r += 0.12 * h;
            g += 0.55 * h;
            b += 0.36 * h;
            a *= 0.45 + 0.55 * cool;
        }
        if (hot > 0) {
            double k = material == LACQUER || material == SHEEN ? 0.06 : 1;
            r += 0.4 * hot * k;
            g += 0.9 * hot * k;
            b += 0.7 * hot * k;
        }
        r += white;
        g += white;
        b += white;
        return FxDraw.argb((float) a, (float) Math.min(1, r * a), (float) Math.min(1, g * a), (float) Math.min(1, b * a));
    }

    private static double[] toFigure(double[] f, double[] p, double[] out) {
        double mx = p[0] * f[12], my = p[1] * f[13], mz = p[2] * f[14];
        out[0] = f[9] + f[0] * mx + f[1] * my + f[2] * mz;
        out[1] = f[10] + f[3] * mx + f[4] * my + f[5] * mz;
        out[2] = f[11] + f[6] * mx + f[7] * my + f[8] * mz;
        return out;
    }

    private static double[] joint(double[] f, double[] r, double[] p, double[] out) {
        out[0] = f[9] + r[0] * p[0] + r[1] * p[1] + r[2] * p[2];
        out[1] = f[10] + r[3] * p[0] + r[4] * p[1] + r[5] * p[2];
        out[2] = f[11] + r[6] * p[0] + r[7] * p[1] + r[8] * p[2];
        return out;
    }

    private static void rotN(double[] f, double x, double y, double z, double[] out) {
        out[0] = f[0] * x + f[1] * y + f[2] * z;
        out[1] = f[3] * x + f[4] * y + f[5] * z;
        out[2] = f[6] * x + f[7] * y + f[8] * z;
    }

    private static void figDir(Stage s, double[] v) {
        double tx = v[0] * s.tc + v[2] * s.ts, tz = v[2] * s.tc - v[0] * s.ts;
        double x = s.fx * tz - s.rx * tx, z = s.fz * tz - s.rz * tx;
        v[0] = x;
        v[2] = z;
    }

    private static void toWorld(Stage s, double unit, double x, double y, double z, double[] out, int o) {
        double sz = (z * s.tc - x * s.ts) * unit, sx = (x * s.tc + z * s.ts) * unit;
        out[o] = s.ax + s.fx * (s.dist + sz) - s.rx * sx;
        out[o + 1] = s.ay + (y - s.levelPx) * unit;
        out[o + 2] = s.az + s.fz * (s.dist + sz) - s.rz * sx;
    }

    private static void turn(double[] v, double ax, double ay, double az, double angle) {
        double c = Math.cos(angle), sn = Math.sin(angle), d = ax * v[0] + ay * v[1] + az * v[2];
        double cx = ay * v[2] - az * v[1], cy = az * v[0] - ax * v[2], cz = ax * v[1] - ay * v[0];
        double x = v[0] * c + cx * sn + ax * d * (1 - c), y = v[1] * c + cy * sn + ay * d * (1 - c),
                z = v[2] * c + cz * sn + az * d * (1 - c);
        v[0] = x;
        v[1] = y;
        v[2] = z;
    }
}
