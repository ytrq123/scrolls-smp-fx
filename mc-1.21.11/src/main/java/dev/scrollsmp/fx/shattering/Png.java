package dev.scrollsmp.fx.shattering;

import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.zip.Inflater;

final class Png {
    final int width, height;
    final int[] argb;

    private Png(int width, int height, int[] argb) {
        this.width = width;
        this.height = height;
        this.argb = argb;
    }

    static Png read(InputStream in) throws IOException {
        DataInputStream d = new DataInputStream(in);
        if (d.readLong() != 0x89504E470D0A1A0AL) {
            throw new IOException("not a PNG");
        }
        int w = 0, h = 0, depth = 0, type = 0, interlace = 0;
        int[] palette = null;
        ByteArrayOutputStream data = new ByteArrayOutputStream();
        while (true) {
            int len = d.readInt();
            int kind = d.readInt();
            byte[] chunk = new byte[len];
            d.readFully(chunk);
            d.readInt();
            if (kind == 0x49484452) {
                w = ((chunk[0] & 0xFF) << 24) | ((chunk[1] & 0xFF) << 16) | ((chunk[2] & 0xFF) << 8) | (chunk[3] & 0xFF);
                h = ((chunk[4] & 0xFF) << 24) | ((chunk[5] & 0xFF) << 16) | ((chunk[6] & 0xFF) << 8) | (chunk[7] & 0xFF);
                depth = chunk[8] & 0xFF;
                type = chunk[9] & 0xFF;
                interlace = chunk[12] & 0xFF;
            } else if (kind == 0x504C5445) {
                palette = new int[len / 3];
                for (int i = 0; i < palette.length; i++) {
                    palette[i] = 0xFF000000 | ((chunk[i * 3] & 0xFF) << 16) | ((chunk[i * 3 + 1] & 0xFF) << 8) | (chunk[i * 3 + 2] & 0xFF);
                }
            } else if (kind == 0x74524E53 && palette != null) {
                for (int i = 0; i < len && i < palette.length; i++) {
                    palette[i] = (palette[i] & 0xFFFFFF) | ((chunk[i] & 0xFF) << 24);
                }
            } else if (kind == 0x49444154) {
                data.write(chunk);
            } else if (kind == 0x49454E44) {
                break;
            }
        }
        boolean packed = depth < 8 && (type == 0 || type == 3);
        if (!(depth == 8 || packed) || interlace != 0) {
            throw new IOException("unsupported PNG (depth " + depth + ", interlace " + interlace + ")");
        }
        int channels = switch (type) {
            case 0 -> 1;
            case 2 -> 3;
            case 3 -> 1;
            case 4 -> 2;
            case 6 -> 4;
            default -> throw new IOException("unsupported PNG colour type " + type);
        };
        int stride = packed ? (w * depth + 7) / 8 : w * channels;
        int bpp = packed ? 1 : channels;
        byte[] raw = new byte[(stride + 1) * h];
        Inflater inflater = new Inflater();
        inflater.setInput(data.toByteArray());
        try {
            int off = 0;
            while (off < raw.length && !inflater.finished()) {
                int n = inflater.inflate(raw, off, raw.length - off);
                if (n == 0 && (inflater.needsInput() || inflater.needsDictionary())) {
                    break;
                }
                off += n;
            }
        } catch (java.util.zip.DataFormatException bad) {
            throw new IOException(bad);
        } finally {
            inflater.end();
        }
        byte[] prev = new byte[stride], cur = new byte[stride];
        int[] out = new int[w * h];
        for (int y = 0; y < h; y++) {
            int filter = raw[y * (stride + 1)] & 0xFF;
            System.arraycopy(raw, y * (stride + 1) + 1, cur, 0, stride);
            for (int i = 0; i < stride; i++) {
                int a = i >= bpp ? cur[i - bpp] & 0xFF : 0, b = prev[i] & 0xFF, c = i >= bpp ? prev[i - bpp] & 0xFF : 0;
                int x = cur[i] & 0xFF;
                int v = switch (filter) {
                    case 1 -> x + a;
                    case 2 -> x + b;
                    case 3 -> x + ((a + b) >> 1);
                    case 4 -> {
                        int p = a + b - c, pa = Math.abs(p - a), pb = Math.abs(p - b), pc = Math.abs(p - c);
                        yield x + (pa <= pb && pa <= pc ? a : pb <= pc ? b : c);
                    }
                    default -> x;
                };
                cur[i] = (byte) v;
            }
            for (int px = 0; px < w; px++) {
                if (packed) {
                    int bit = px * depth;
                    int v = ((cur[bit >> 3] & 0xFF) >> (8 - depth - (bit & 7))) & ((1 << depth) - 1);
                    out[y * w + px] = type == 3 ? (palette == null ? 0 : palette[Math.min(palette.length - 1, v)])
                            : 0xFF000000 | (v * 255 / ((1 << depth) - 1)) * 0x010101;
                    continue;
                }
                int o = px * channels;
                out[y * w + px] = switch (type) {
                    case 0 -> 0xFF000000 | (cur[o] & 0xFF) * 0x010101;
                    case 2 -> 0xFF000000 | ((cur[o] & 0xFF) << 16) | ((cur[o + 1] & 0xFF) << 8) | (cur[o + 2] & 0xFF);
                    case 3 -> palette == null ? 0 : palette[Math.min(palette.length - 1, cur[o] & 0xFF)];
                    case 4 -> ((cur[o + 1] & 0xFF) << 24) | (cur[o] & 0xFF) * 0x010101;
                    default -> ((cur[o + 3] & 0xFF) << 24) | ((cur[o] & 0xFF) << 16) | ((cur[o + 1] & 0xFF) << 8) | (cur[o + 2] & 0xFF);
                };
            }
            byte[] t = prev;
            prev = cur;
            cur = t;
        }
        return new Png(w, h, out);
    }
}
