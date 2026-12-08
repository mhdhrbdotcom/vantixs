package dev.vantix.hud;

import dev.vantix.gui.GuiSettings;
import dev.vantix.gui.Theme;
import dev.vantix.module.Module;
import dev.vantix.render.Draw;
import dev.vantix.util.Anim;
import net.minecraft.client.gui.GuiGraphics;

import java.util.ArrayList;
import java.util.List;

/** Powiadomienia typu toast w prawym gornym rogu. */
public final class Notifications {
    private Notifications() { }

    private record Toast(String title, String text, int color, long born) { }

    private static final List<Toast> LIST = new ArrayList<>();
    private static final float LIFE = 3.0f;

    public static void push(String title, String text, int color) {
        if (!GuiSettings.NOTIFY.get()) return;
        LIST.add(new Toast(title, text, color, System.nanoTime()));
        while (LIST.size() > 5) LIST.remove(0);
    }

    public static void module(Module m) {
        push(m.name(), m.enabled() ? "Włączony" : "Wyłączony", m.enabled() ? GuiSettings.a1() : Theme.DIM);
    }

    public static void render(GuiGraphics g, int sw) {
        long now = System.nanoTime();
        LIST.removeIf(t -> (now - t.born()) / 1_000_000_000.0f > LIFE);
        int y = 8;
        for (Toast t : LIST) {
            float age = (now - t.born()) / 1_000_000_000.0f;
            float in = Anim.easeOut(age / 0.25f);
            float out = age > LIFE - 0.4f ? Math.max(0f, (LIFE - age) / 0.4f) : 1f;
            int w = Math.max(150, Math.max(Draw.width(t.title()), Draw.width(t.text())) + 24);
            int x = sw - w - 8 + (int) ((1f - in) * (w + 10));
            Draw.alpha = out;
            Draw.rr(g, x, y, w, 28, 5, 0xE6101016);
            Draw.rr(g, x, y + 4, 2, 20, 1, t.color());
            Draw.text(g, t.title(), x + 9, y + 5, Theme.TEXT);
            Draw.text(g, t.text(), x + 9, y + 16, Theme.DIM);
            Draw.alpha = 1f;
            y += 32;
        }
    }
}
