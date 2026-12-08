package dev.vantix.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/** Male narzedzia rysowania 2D: zaokraglone prostokaty, gradienty, tekst, ikony. */
public final class Draw {
    private Draw() { }

    /** Globalny mnoznik przezroczystosci (animacje fade). */
    public static float alpha = 1.0f;

    public static int a(int c) {
        if (alpha >= 0.999f) return c;
        int al = (int) (((c >>> 24) & 0xFF) * alpha);
        return (c & 0x00FFFFFF) | (al << 24);
    }

    public static int withAlpha(int c, int alpha8) { return (c & 0x00FFFFFF) | ((alpha8 & 0xFF) << 24); }

    public static int lerp(int a, int b, float t) {
        t = Math.max(0f, Math.min(1f, t));
        int r = 0;
        for (int shift = 24; shift >= 0; shift -= 8) {
            int ca = (a >>> shift) & 0xFF, cb = (b >>> shift) & 0xFF;
            r |= ((int) (ca + (cb - ca) * t) & 0xFF) << shift;
        }
        return r;
    }

    public static void fill(GuiGraphics g, int x, int y, int w, int h, int color) {
        if (w <= 0 || h <= 0) return;
        g.fill(x, y, x + w, y + h, a(color));
    }

    /** Prostokat z zaokraglonymi rogami bez nakladania pol (poprawne z przezroczystoscia). */
    public static void rr(GuiGraphics g, int x, int y, int w, int h, int r, int color) {
        if (w <= 0 || h <= 0) return;
        r = Math.max(0, Math.min(r, Math.min(w, h) / 2));
        if (r == 0) { fill(g, x, y, w, h, color); return; }
        fill(g, x, y + r, w, h - 2 * r, color);
        for (int dy = 0; dy < r; dy++) {
            double d = r - dy - 0.5;
            int inset = (int) Math.ceil(r - Math.sqrt(Math.max(0.0, (double) r * r - d * d)));
            fill(g, x + inset, y + dy, w - 2 * inset, 1, color);
            fill(g, x + inset, y + h - dy - 1, w - 2 * inset, 1, color);
        }
    }

    public static void gradV(GuiGraphics g, int x, int y, int w, int h, int top, int bottom) {
        if (w <= 0 || h <= 0) return;
        g.fillGradient(x, y, x + w, y + h, a(top), a(bottom));
    }

    /** Gradient poziomy (kolumny 1 px) - uzywaj dla malych elementow. */
    public static void gradH(GuiGraphics g, int x, int y, int w, int h, int left, int right) {
        for (int i = 0; i < w; i++) fill(g, x + i, y, 1, h, lerp(left, right, w <= 1 ? 0f : i / (float) (w - 1)));
    }

    public static void text(GuiGraphics g, String s, int x, int y, int color) {
        g.drawString(Minecraft.getInstance().font, s, x, y, a(color));
    }

    public static void shadowText(GuiGraphics g, String s, int x, int y, int color) {
        g.drawString(Minecraft.getInstance().font, s, x, y, a(color), true);
    }

    public static int width(String s) { return Minecraft.getInstance().font.width(s); }

    public static String fit(String s, int width) { return Minecraft.getInstance().font.plainSubstrByWidth(s, width); }

    /** Tekst z gradientem kolorow litera po literze. */
    public static void gradientText(GuiGraphics g, String s, int x, int y, int c1, int c2) {
        int cx = x;
        for (int i = 0; i < s.length(); i++) {
            String ch = String.valueOf(s.charAt(i));
            g.drawString(Minecraft.getInstance().font, ch, cx, y, a(lerp(c1, c2, s.length() <= 1 ? 0f : i / (float) (s.length() - 1))), true);
            cx += Minecraft.getInstance().font.width(ch);
        }
    }

    public static boolean inside(int mx, int my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }
}
