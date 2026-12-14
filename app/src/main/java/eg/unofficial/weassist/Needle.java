package eg.unofficial.weassist;

import java.nio.charset.StandardCharsets;

final class Needle {
    static { System.loadLibrary("weneedle"); }
    static native boolean load(byte[] model);
    static native float[] embed(byte[] utf8);
    static float[] embed(String text) { return embed(text.getBytes(StandardCharsets.UTF_8)); }
}
