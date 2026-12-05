package dev.scrollsmp.fx.proto;

public final class FxProtocol {
    public static final int VERSION = 1;

    public static final String NAMESPACE = "scrolls";
    public static final String SHOW_PATH = "fx";
    public static final String HELLO_PATH = "fx_hello";

    public static final int HELLO_REQUEST = 0x00;
    public static final int SHOW_START = 0x01;
    public static final int SHOW_SYNC = 0x02;
    public static final int SHOW_STOP = 0x03;
    public static final int SHOW_IMPACTS = 0x04;
    public static final int EFFECT = 0x10;
    public static final int HELLO = 0x40;

    public static final int MAX_STRING_BYTES = 64;
    public static final int MAX_PHASES = 64;
    public static final int MAX_BEARINGS = 8;
    public static final int MAX_PARAMS = 16;
    public static final int CAP_SHATTERING = 1;

    public static final int MAX_MESSAGE_BYTES = 8192;

    private FxProtocol() {
    }
}
