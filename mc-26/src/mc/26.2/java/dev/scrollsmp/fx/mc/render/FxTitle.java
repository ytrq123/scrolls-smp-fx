package dev.scrollsmp.fx.mc.render;

import dev.scrollsmp.fx.shattering.ShatteringShow;
import net.minecraft.network.chat.Component;

public final class FxTitle {
    private static long heldAt;
    private static Component subtitle;
    private static Component held;

    private FxTitle() {
    }

    public static boolean holdBack(Component title) {
        if (title == null || !FxRender.config().enabled) {
            return false;
        }
        ShatteringShow show = FxRender.effects().find(ShatteringShow.class);
        if (show == null || show.fading()) {
            return false;
        }
        String text = title.getString();
        boolean ours = text.indexOf('') >= 0 || text.replace(" ", "").equalsIgnoreCase("THESHATTERING");
        if (!ours) {
            return false;
        }
        held = title;
        heldAt = System.nanoTime();
        return true;
    }

    public static void subtitle(Component sub) {
        subtitle = sub;
    }

    static float age() {
        if (held == null) {
            return -1f;
        }
        float age = (System.nanoTime() - heldAt) / 1e9f;
        if (age > 12f) {
            held = null;
            return -1f;
        }
        return age;
    }

    static Component subtitleText() {
        return subtitle;
    }
}
