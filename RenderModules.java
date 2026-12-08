package dev.vantix.modules;

import dev.vantix.module.Category;
import dev.vantix.module.Module;
import dev.vantix.module.ModuleManager;
import dev.vantix.settings.SliderSetting;
import net.minecraft.client.Minecraft;

public final class RenderModules {
    private RenderModules() { }

    public static void register(ModuleManager m) {
        m.register(new Zoom());
    }

    /** Przyblizenie przez zmniejszenie FOV. */
    public static final class Zoom extends Module {
        private final SliderSetting fov = slider("FOV", 30, 5, 70, 1);
        private int previous = 70;

        public Zoom() { super("Zoom", Category.RENDER, "Przybliża widok (zmniejsza FOV). Przypisz bind, by przełączać."); }

        @Override protected void onEnable(Minecraft mc) { previous = mc.options.fov().get(); }

        @Override public void onTick(Minecraft mc) { mc.options.fov().set(fov.getInt()); }

        @Override protected void onDisable(Minecraft mc) { mc.options.fov().set(previous); }
    }
}
