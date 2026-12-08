package dev.vantix.modules;

import dev.vantix.core.Vantix;
import dev.vantix.hud.Notifications;
import dev.vantix.module.Category;
import dev.vantix.module.Module;
import dev.vantix.module.ModuleManager;
import dev.vantix.util.Game;
import dev.vantix.util.Keys;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.BlockHitResult;
import org.lwjgl.glfw.GLFW;

import java.util.Locale;

/** Moduly-akcje: wykonuja sie raz po wlaczeniu (np. z bindu) i same sie wylaczaja. */
public final class UtilityModules {
    private UtilityModules() { }

    public static void register(ModuleManager m) {
        m.register(new CopyCoords(), new CopyLookingBlock(), new Panic());
    }

    private static void copy(String text) {
        long w = Keys.window();
        if (w != 0L) GLFW.glfwSetClipboardString(w, text);
    }

    public static final class CopyCoords extends Module {
        public CopyCoords() { super("CopyCoords", Category.UTILITY, "Kopiuje Twoje współrzędne do schowka."); action = true; }

        @Override
        protected void onEnable(Minecraft mc) {
            if (mc.player == null) return;
            String s = String.format(Locale.ROOT, "%.0f %.0f %.0f", mc.player.getX(), mc.player.getY(), mc.player.getZ());
            copy(s);
            Notifications.push("CopyCoords", "Skopiowano: " + s, 0xFF3DDC84);
        }
    }

    public static final class CopyLookingBlock extends Module {
        public CopyLookingBlock() { super("CopyLookingBlock", Category.UTILITY, "Kopiuje współrzędne bloku, na który patrzysz."); action = true; }

        @Override
        protected void onEnable(Minecraft mc) {
            if (mc.player == null) return;
            if (mc.hitResult instanceof BlockHitResult b) {
                String s = b.getBlockPos().getX() + " " + b.getBlockPos().getY() + " " + b.getBlockPos().getZ();
                copy(s);
                Notifications.push("CopyLookingBlock", "Skopiowano: " + s, 0xFF3DDC84);
            } else {
                Notifications.push("CopyLookingBlock", "Nie patrzysz na blok.", 0xFFE0344A);
            }
        }
    }

    /** Natychmiast wylacza wszystkie inne moduly. */
    public static final class Panic extends Module {
        public Panic() { super("Panic", Category.UTILITY, "Natychmiast wyłącza wszystkie pozostałe moduły (przypisz bind)."); action = true; }

        @Override
        protected void onEnable(Minecraft mc) {
            int n = 0;
            for (Module m : Vantix.modules().all()) {
                if (m != this && m.enabled()) { m.setEnabled(false); n++; }
            }
            Notifications.push("Panic", "Wyłączono moduły: " + n, 0xFFE0344A);
        }
    }
}
