package dev.scrollsmp.fx.test;

import dev.scrollsmp.fx.FxCore;
import dev.scrollsmp.fx.config.FxConfig;
import dev.scrollsmp.fx.proto.FxCodec;
import dev.scrollsmp.fx.proto.FxFormatException;
import dev.scrollsmp.fx.proto.FxMessage;
import dev.scrollsmp.fx.proto.FxProtocol;
import dev.scrollsmp.fx.show.ShowClock;
import dev.scrollsmp.scrolls.f98.FxWire;
import dev.scrollsmp.scrolls.f98.KatanaWire;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Random;

public final class ProtocolRoundTrip {
    private static int checks;

    public static void main(String[] args) throws Exception {
        constants();
        showStart();
        showSyncStopImpactsEffect();
        hello();
        helloRequestAnyVersion();
        malformed();
        clock();
        effectsWithoutHandler();
        System.out.println("ProtocolRoundTrip: all " + checks + " checks passed");
    }

    private static void constants() {
        check(FxWire.PROTOCOL == FxProtocol.VERSION, "protocol version");
        check(FxWire.CHANNEL.equals(FxProtocol.NAMESPACE + ":" + FxProtocol.SHOW_PATH), "show channel");
        check(FxWire.HELLO_CHANNEL.equals(FxProtocol.NAMESPACE + ":" + FxProtocol.HELLO_PATH), "hello channel");
        check(FxWire.HELLO_REQUEST == FxProtocol.HELLO_REQUEST && FxWire.SHOW_START == FxProtocol.SHOW_START
                && FxWire.SHOW_SYNC == FxProtocol.SHOW_SYNC && FxWire.SHOW_STOP == FxProtocol.SHOW_STOP
                && FxWire.SHOW_IMPACTS == FxProtocol.SHOW_IMPACTS && FxWire.EFFECT == FxProtocol.EFFECT
                && FxWire.HELLO == FxProtocol.HELLO, "type ids");
        check(FxWire.CAP_SHATTERING == FxProtocol.CAP_SHATTERING, "capability bit shattering");
        check(FxWire.capabilityOf("shattering") == FxProtocol.CAP_SHATTERING && FxWire.capabilityOf("other") == 0,
                "capability of a show id");
        check((FxProtocol.CAP_SHATTERING & FxWire.CAP_KATANA) == 0, "the mod does not claim the katana's effects");
        check(FxWire.MAX_STRING_BYTES == FxProtocol.MAX_STRING_BYTES && FxWire.MAX_PHASES == FxProtocol.MAX_PHASES
                && FxWire.MAX_BEARINGS == FxProtocol.MAX_BEARINGS && FxWire.MAX_PARAMS == FxProtocol.MAX_PARAMS,
                "limits");
        check(Math.abs(FxWire.bearing(0, -1) - 0f) < 1e-4, "bearing north");
        check(Math.abs(FxWire.bearing(1, 0) - 90f) < 1e-4, "bearing east");
        check(Math.abs(FxWire.bearing(0, 1) - 180f) < 1e-4, "bearing south");
        check(Math.abs(FxWire.bearing(-1, 0) - 270f) < 1e-4, "bearing west");
    }

    private static void showStart() throws FxFormatException {
        Map<String, Integer> phases = new LinkedHashMap<>();
        phases.put("RISE_FROM", 380);
        phases.put("SHATTER", 2170);
        phases.put("END", 3896);
        byte[] bytes = FxWire.showStart("shattering", 123, 2, -45f, phases);
        FxMessage message = FxCodec.decode(bytes);
        check(message instanceof FxMessage.ShowStart, "SHOW_START type");
        FxMessage.ShowStart start = (FxMessage.ShowStart) message;
        check(start.showId().equals("shattering"), "SHOW_START id");
        check(start.tick() == 123, "SHOW_START tick");
        check(start.timelineVersion() == 2, "SHOW_START timeline");
        check(Math.abs(start.pagodaBearing() - 315f) < 1e-4, "SHOW_START bearing normalised");
        check(start.phases().equals(phases), "SHOW_START phases");
        check(String.join(",", start.phases().keySet()).equals("RISE_FROM,SHATTER,END"), "SHOW_START phase order");
    }

    private static void showSyncStopImpactsEffect() throws FxFormatException {
        FxMessage.ShowSync sync = (FxMessage.ShowSync) FxCodec.decode(FxWire.showSync("shattering", 400, 359.5f));
        check(sync.tick() == 400 && sync.showId().equals("shattering") && sync.pagodaBearing() == 359.5f, "SHOW_SYNC");
        FxMessage.ShowStop stop = (FxMessage.ShowStop) FxCodec.decode(FxWire.showStop("shattering"));
        check(stop.showId().equals("shattering"), "SHOW_STOP");
        FxMessage.ShowImpacts impacts = (FxMessage.ShowImpacts) FxCodec.decode(
                FxWire.showImpacts("shattering", new float[] {215f, 85f, 718f}));
        check(Arrays.equals(impacts.bearings(), new float[] {215f, 85f, 358f}), "SHOW_IMPACTS");
        FxMessage.Effect effect = (FxMessage.Effect) FxCodec.decode(
                FxWire.effect("katana.slash", new float[] {0.5f, -2f}, new int[] {7}));
        check(effect.id().equals("katana.slash") && Arrays.equals(effect.floats(), new float[] {0.5f, -2f})
                && Arrays.equals(effect.ints(), new int[] {7}), "EFFECT");
        FxMessage.Effect empty = (FxMessage.Effect) FxCodec.decode(FxWire.effect("x", new float[0], new int[0]));
        check(empty.floats().length == 0 && empty.ints().length == 0, "EFFECT without parameters");
    }

    private static void hello() {
        FxWire.Hello hello = FxWire.readHello(FxCodec.encodeHello("0.1.0"));
        check(hello != null && hello.protocol() == FxProtocol.VERSION && hello.modVersion().equals("0.1.0"), "HELLO");
        check(hello.capabilities() == FxProtocol.CAP_SHATTERING, "HELLO capabilities");
        FxWire.Hello none = FxWire.readHello(FxCodec.encodeHello("0.2.0", 0));
        check(none != null && none.capabilities() == 0 && none.modVersion().equals("0.2.0"), "HELLO without capabilities");
        FxWire.Hello all = FxWire.readHello(FxCodec.encodeHello("v", 0xA5000001));
        check(all != null && all.capabilities() == 0xA5000001, "HELLO capability bits round trip");
        FxWire.Hello old = FxWire.readHello(new byte[] {(byte) FxProtocol.VERSION, 0x40, 0, 3, 'o', 'l', 'd'});
        check(old != null && old.modVersion().equals("old") && old.capabilities() == 0, "HELLO from an older mod");
        FxWire.Hello partial = FxWire.readHello(new byte[] {(byte) FxProtocol.VERSION, 0x40, 0, 1, 'p', 0, 1});
        check(partial != null && partial.capabilities() == 0, "HELLO with a cut capability field");
        FxWire.Hello longName = FxWire.readHello(FxCodec.encodeHello("x".repeat(500)));
        check(longName != null && longName.modVersion().length() == FxProtocol.MAX_STRING_BYTES, "HELLO cut to limit");
        check(FxWire.readHello(new byte[] {1}) == null, "HELLO too short");
        check(FxWire.readHello(new byte[] {1, 0x40, 0, 9, 'a'}) == null, "HELLO truncated");
        check(FxWire.readHello(new byte[] {1, 0x01, 0, 0}) == null, "HELLO wrong type");
        check(FxWire.readHello(new byte[200]) == null, "HELLO oversized");
    }

    private static void helloRequestAnyVersion() throws FxFormatException {
        check(FxCodec.decode(FxWire.helloRequest()) instanceof FxMessage.HelloRequest, "HELLO_REQUEST");
        check(FxCodec.decode(new byte[] {99, 0x00}) instanceof FxMessage.HelloRequest, "HELLO_REQUEST any version");
        check(FxCodec.decode(new byte[] {99, 0x01, 0, 0}) instanceof FxMessage.Unsupported, "other protocol ignored");
        check(FxCodec.decode(new byte[] {(byte) FxProtocol.VERSION, 0x7E}) instanceof FxMessage.Unknown,
                "unknown type ignored");
    }

    private static void malformed() {
        byte[] good = FxWire.showStart("shattering", 5, 1, 10f, Map.of("END", 100));
        for (int cut = 0; cut < good.length; cut++) {
            byte[] part = Arrays.copyOf(good, cut);
            expectFormatError(part, "truncated SHOW_START at " + cut);
        }
        byte[] badBearing = FxWire.showSync("s", 1, 10f);
        badBearing[badBearing.length - 4] = (byte) 0x7F;
        badBearing[badBearing.length - 3] = (byte) 0xC0;
        expectFormatError(badBearing, "NaN bearing");
        Random random = new Random(98);
        for (int i = 0; i < 20000; i++) {
            byte[] noise = new byte[random.nextInt(64)];
            random.nextBytes(noise);
            if (noise.length > 0 && random.nextBoolean()) {
                noise[0] = (byte) FxProtocol.VERSION;
            }
            try {
                FxCodec.decode(noise);
            } catch (FxFormatException expected) {
            } catch (RuntimeException wrong) {
                fail("random bytes threw " + wrong);
            }
        }
        checks++;
        boolean threw = false;
        try {
            FxWire.showStop("x".repeat(65));
        } catch (IllegalArgumentException expected) {
            threw = true;
        }
        check(threw, "plugin refuses an over-long id");
    }

    private static void clock() throws FxFormatException {
        ShowClock clock = new ShowClock();
        check(!clock.isRunning() && clock.time(0.5f) < 0, "clock idle");
        clock.start((FxMessage.ShowStart) FxCodec.decode(
                FxWire.showStart("shattering", 100, 1, 0f, Map.of("END", 1000))));
        check(clock.isRunning() && clock.time(0f) == 100.0 && clock.time(0.25f) == 100.25, "clock start");
        for (int i = 0; i < 20; i++) {
            clock.tick();
        }
        check(clock.time(0f) == 120.0, "clock counts ticks");

        clock.sync((FxMessage.ShowSync) FxCodec.decode(FxWire.showSync("shattering", 123, 5f)));
        double before = clock.time(0f);
        double last = before;
        for (int i = 0; i < 40; i++) {
            clock.tick();
            double now = clock.time(0f);
            check(now - last >= 0.89 && now - last <= 1.11, "clock slews smoothly");
            last = now;
        }
        check(Math.abs(clock.time(0f) - (123 + 40)) < 1e-6, "clock caught up after slew");
        check(clock.pagodaBearing() == 5f, "clock keeps the synced bearing");

        clock.sync((FxMessage.ShowSync) FxCodec.decode(FxWire.showSync("shattering", 600, 5f)));
        check(clock.time(0f) == 600.0, "clock snaps on a far sync");

        check(!clock.sync((FxMessage.ShowSync) FxCodec.decode(FxWire.showSync("other", 10, 5f))), "foreign sync");

        check(clock.impacts().length == 0, "no impacts before SHOW_IMPACTS");
        clock.impacts((FxMessage.ShowImpacts) FxCodec.decode(FxWire.showImpacts("shattering", new float[] {1f, 2f})));
        check(clock.impacts().length == 2, "impacts kept");
        check(clock.stop((FxMessage.ShowStop) FxCodec.decode(FxWire.showStop("shattering"))), "stop");
        check(!clock.isRunning() && clock.impacts().length == 0, "stopped clock is clear");

        clock.start((FxMessage.ShowStart) FxCodec.decode(FxWire.showStart("shattering", 0, 1, 0f, Map.of())));
        for (int i = 0; i < 20 * 30 + 1; i++) {
            clock.tick();
        }
        check(!clock.isRunning(), "clock stops without syncs");

        clock.start((FxMessage.ShowStart) FxCodec.decode(FxWire.showStart("shattering", 990, 1, 0f, Map.of("END", 1000))));
        for (int i = 0; i < 200; i++) {
            clock.tick();
        }
        check(!clock.isRunning() && clock.lastStop().equals("past END"), "clock stops past END");
    }

    private static void effectsWithoutHandler() {
        FxCore core = new FxCore(new FxConfig());
        int[] hits = new int[1];
        core.route("sh.", effect -> hits[0]++);
        core.receive(KatanaWire.parryCut(1, 2, 0, 5, 10f));
        core.receive(KatanaWire.crit(1, 2, 3));
        core.receive(FxWire.effect("katana.other", new float[0], new int[] {1}));
        check(hits[0] == 0, "effects without a handler are ignored");
        core.receive(FxWire.effect("sh.hit", new float[0], new int[0]));
        check(hits[0] == 1, "a routed effect reaches its handler");
    }

    private static void expectFormatError(byte[] data, String what) {
        try {
            FxCodec.decode(data);
            fail(what + ": no error");
        } catch (FxFormatException expected) {
            checks++;
        } catch (RuntimeException wrong) {
            fail(what + ": threw " + wrong);
        }
    }

    private static void check(boolean ok, String what) {
        if (!ok) {
            fail(what);
        }
        checks++;
    }

    private static void fail(String what) {
        System.err.println("ProtocolRoundTrip FAILED: " + what);
        System.exit(1);
    }
}
