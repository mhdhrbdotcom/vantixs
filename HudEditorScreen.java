package dev.vantix.gui;

import dev.vantix.core.Vantix;
import dev.vantix.hud.HudModule;
import dev.vantix.module.Module;
import dev.vantix.render.Draw;
import dev.vantix.util.Keys;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import org.lwjgl.glfw.GLFW;

import java.util.ArrayList;
import java.util.List;

/** Edytor HUD: przeciagnij elementy myszka; ESC wraca do menu. Wlaczone elementy HUD pokazuja sie tutaj na zywo. */
public final class HudEditorScreen extends Screen {
    private final Minecraft mc = Minecraft.getInstance();
    private HudModule drag;
    private double offX, offY;
    private boolean prevLeft;

    public HudEditorScreen() { super(Component.literal("Edytor HUD")); }

    @Override public boolean isPauseScreen() { return false; }

    @Override public void onClose() { mc.setScreen(new VantixScreen()); }

    @Override public void removed() { dev.vantix.config.ConfigManager.saveCurrent(); }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
        super.render(g, mouseX, mouseY, partial);
        boolean left = Keys.mouse(GLFW.GLFW_MOUSE_BUTTON_LEFT);
        int sw = this.width, sh = this.height;

        List<HudModule> active = new ArrayList<>();
        for (Module m : Vantix.modules().all()) if (m instanceof HudModule h && m.enabled()) active.add(h);

        for (HudModule h : active) {
            h.render(g, mc, sw, sh);
            boolean over = Draw.inside(mouseX, mouseY, h.lastX, h.lastY, h.w, h.h);
            int c = (over || h == drag) ? GuiSettings.a2() : GuiSettings.a1();
            Draw.fill(g, h.lastX - 1, h.lastY - 1, h.w + 2, 1, c);
            Draw.fill(g, h.lastX - 1, h.lastY + h.h, h.w + 2, 1, c);
            Draw.fill(g, h.lastX - 1, h.lastY - 1, 1, h.h + 2, c);
            Draw.fill(g, h.lastX + h.w, h.lastY - 1, 1, h.h + 2, c);
        }

        if (left && !prevLeft) {
            for (int i = active.size() - 1; i >= 0; i--) {
                HudModule h = active.get(i);
                if (Draw.inside(mouseX, mouseY, h.lastX, h.lastY, h.w, h.h)) {
                    drag = h;
                    offX = mouseX - h.lastX;
                    offY = mouseY - h.lastY;
                    break;
                }
            }
        }
        if (!left) drag = null;
        if (drag != null) {
            drag.px.set(Mth.clamp((mouseX - offX) / sw, 0.0, 1.0));
            drag.py.set(Mth.clamp((mouseY - offY) / sh, 0.0, 1.0));
        }
        prevLeft = left;

        String hint = active.isEmpty()
            ? "Brak włączonych elementów HUD. Włącz je w MODULES (kategoria Utility), a potem wróć tutaj."
            : "Przeciągnij elementy myszką. ESC - powrót do menu.";
        Draw.shadowText(g, hint, (sw - Draw.width(hint)) / 2, sh - 24, 0xFFFFFFFF);
    }
}
