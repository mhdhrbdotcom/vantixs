package dev.vantix.hud;

import dev.vantix.core.Vantix;
import dev.vantix.gui.GuiSettings;
import dev.vantix.module.Module;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

public final class HudRenderer {
    private HudRenderer() { }

    public static void render(GuiGraphics g) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;
        int sw = mc.getWindow().getGuiScaledWidth(), sh = mc.getWindow().getGuiScaledHeight();
        if (GuiSettings.HUD.get()) {
            for (Module m : Vantix.modules().all()) {
                if (m instanceof HudModule h && m.enabled()) h.render(g, mc, sw, sh);
            }
        }
        Notifications.render(g, sw);
    }
}
