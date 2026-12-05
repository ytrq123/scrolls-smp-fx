package dev.scrollsmp.fx.proto;

import java.io.ByteArrayOutputStream;
import java.nio.BufferUnderflowException;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

public final class FxCodec {
    private FxCodec() {
    }

    public static FxMessage decode(byte[] data) throws FxFormatException {
        if (data == null || data.length < 2) {
            throw new FxFormatException("message shorter than its header");
        }
        if (data.length > FxProtocol.MAX_MESSAGE_BYTES) {
            throw new FxFormatException("message too large: " + data.length);
        }
        ByteBuffer in = ByteBuffer.wrap(data);
        int protocol = in.get() & 0xFF;
        int type = in.get() & 0xFF;
        if (type == FxProtocol.HELLO_REQUEST) {
            return new FxMessage.HelloRequest();
        }
        if (protocol != FxProtocol.VERSION) {
            return new FxMessage.Unsupported(protocol);
        }
        try {
            return switch (type) {
                case FxProtocol.SHOW_START -> showStart(in);
                case FxProtocol.SHOW_SYNC -> new FxMessage.ShowSync(string(in), in.getInt(), bearing(in));
                case FxProtocol.SHOW_STOP -> new FxMessage.ShowStop(string(in));
                case FxProtocol.SHOW_IMPACTS -> showImpacts(in);
                case FxProtocol.EFFECT -> effect(in);
                default -> new FxMessage.Unknown(type);
            };
        } catch (BufferUnderflowException truncated) {
            throw new FxFormatException("message of type " + type + " is truncated");
        }
    }

    public static byte[] encodeHello(String modVersion, int capabilities) {
        byte[] text = modVersion.getBytes(StandardCharsets.UTF_8);
        int length = Math.min(text.length, FxProtocol.MAX_STRING_BYTES);
        ByteArrayOutputStream out = new ByteArrayOutputStream(8 + length);
        out.write(FxProtocol.VERSION);
        out.write(FxProtocol.HELLO);
        out.write((length >>> 8) & 0xFF);
        out.write(length & 0xFF);
        out.write(text, 0, length);
        out.write((capabilities >>> 24) & 0xFF);
        out.write((capabilities >>> 16) & 0xFF);
        out.write((capabilities >>> 8) & 0xFF);
        out.write(capabilities & 0xFF);
        return out.toByteArray();
    }

    public static byte[] encodeHello(String modVersion) {
        return encodeHello(modVersion, FxProtocol.CAP_SHATTERING);
    }

    private static FxMessage showStart(ByteBuffer in) throws FxFormatException {
        String showId = string(in);
        int tick = in.getInt();
        int timelineVersion = in.getShort() & 0xFFFF;
        float pagoda = bearing(in);
        int count = in.get() & 0xFF;
        if (count > FxProtocol.MAX_PHASES) {
            throw new FxFormatException("too many phases: " + count);
        }
        Map<String, Integer> phases = new LinkedHashMap<>();
        for (int i = 0; i < count; i++) {
            phases.put(string(in), in.getInt());
        }
        return new FxMessage.ShowStart(showId, tick, timelineVersion, pagoda, Collections.unmodifiableMap(phases));
    }

    private static FxMessage showImpacts(ByteBuffer in) throws FxFormatException {
        String showId = string(in);
        int count = in.get() & 0xFF;
        if (count > FxProtocol.MAX_BEARINGS) {
            throw new FxFormatException("too many bearings: " + count);
        }
        float[] bearings = new float[count];
        for (int i = 0; i < count; i++) {
            bearings[i] = bearing(in);
        }
        return new FxMessage.ShowImpacts(showId, bearings);
    }

    private static FxMessage effect(ByteBuffer in) throws FxFormatException {
        String id = string(in);
        int floatCount = in.get() & 0xFF;
        if (floatCount > FxProtocol.MAX_PARAMS) {
            throw new FxFormatException("too many float parameters: " + floatCount);
        }
        float[] floats = new float[floatCount];
        for (int i = 0; i < floatCount; i++) {
            floats[i] = in.getFloat();
        }
        int intCount = in.get() & 0xFF;
        if (intCount > FxProtocol.MAX_PARAMS) {
            throw new FxFormatException("too many int parameters: " + intCount);
        }
        int[] ints = new int[intCount];
        for (int i = 0; i < intCount; i++) {
            ints[i] = in.getInt();
        }
        return new FxMessage.Effect(id, floats, ints);
    }

    private static String string(ByteBuffer in) throws FxFormatException {
        int length = in.getShort() & 0xFFFF;
        if (length > FxProtocol.MAX_STRING_BYTES) {
            throw new FxFormatException("string too long: " + length);
        }
        byte[] text = new byte[length];
        in.get(text);
        return new String(text, StandardCharsets.UTF_8);
    }

    private static float bearing(ByteBuffer in) throws FxFormatException {
        float degrees = in.getFloat();
        if (!Float.isFinite(degrees) || degrees < 0f || degrees >= 360f) {
            throw new FxFormatException("bearing out of range: " + degrees);
        }
        return degrees;
    }
}
