package dev.vantix.hud;

import dev.vantix.gui.GuiSettings;
import dev.vantix.gui.Theme;
import dev.vantix.module.Category;
import dev.vantix.module.Module;
import dev.vantix.render.Draw;
import dev.vantix.settings.BoolSetting;
import dev.vantix.settings.SliderSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

import java.util.List;

/** Element HUD: modul, ktory rysuje panel z tekstem; pozycja i skala sa ustawieniami (edytor HUD przesuwa je myszka). */
public abstract class HudModule extends Module {
    public final SliderSetting px;
    public final SliderSetting py;
    protected final SliderSetting scale;
    protected final BoolSetting background;

    /** Ostatnie wymiary i pozycja na ekranie (w pikselach GUI) - uzywane przez edytor HUD. */
    public int w = 60, h = 20, lastX, lastY;

    /** Rozmiar (bez skali) ustawiany przez moduly rysujace samodzielnie w drawCustom. */
    protected int customW, customH;

    protected HudModule(String name, String description, double x, double y) {
        super(name, Category.UTILITY, description);
        px = slider("Pozycja X", x, 0.0, 1.0, 0.001);
        py = slider("Pozycja Y", y, 0.0, 1.0, 0.001);
        px.visible = false;
        py.visible = false;
        scale = slider("Skala", 1.0, 0.6, 2.0, 0.1);
        background = bool("Tło", true);
    }

    /** Linie tekstu do wyswietlenia. */
    protected abstract List<String> lines(Minecraft mc);

    /** Wlasne rysowanie (np. Keystrokes); zwraca true, jesli narysowano samodzielnie i ustawiono w/h. */
    protected boolean drawCustom(GuiGraphics g, Minecraft mc) { return false; }

    public void render(GuiGraphics g, Minecraft mc, int sw, int sh) {
        float sc = scale.getF();
        List<String> ls = lines(mc);
        int tw = 0;
        for (String l : ls) tw = Math.max(tw, Draw.width(l));
        int bw = Math.max(20, tw + 12), bh = Math.max(14, ls.size() * 10 + 6);

        int x = (int) (px.get() * sw), y = (int) (py.get() * sh);
        x = Math.max(0, Math.min(x, Math.max(0, sw - (int) (bw * sc))));
        y = Math.max(0, Math.min(y, Math.max(0, sh - (int) (bh * sc))));
        lastX = x;
        lastY = y;

        g.pose().pushMatrix();
        g.pose().translate((float) x, (float) y);
        g.pose().scale(sc, sc);
        if (drawCustom(g, mc)) {
            w = (int) (customW * sc);
            h = (int) (customH * sc);
        } else {
            if (background.get()) {
                Draw.rr(g, 0, 0, bw, bh, 4, 0xB00A0A10);
                Draw.rr(g, 0, 3, 2, bh - 6, 1, GuiSettings.a1());
            }
            for (int i = 0; i < ls.size(); i++) Draw.shadowText(g, ls.get(i), 6, 3 + i * 10, Theme.TEXT);
            w = (int) (bw * sc);
            h = (int) (bh * sc);
        }
        g.pose().popMatrix();
    }
}
