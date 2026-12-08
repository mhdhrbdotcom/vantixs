package dev.vantix.module;

import dev.vantix.core.Vantix;

/**
 * Rejestr grup modulow. Grupy sa ladowane refleksyjnie, wiec brak jednego pliku grupy
 * (np. usunietego po bledzie kompilacji) nie psuje reszty klienta.
 */
public final class Registry {
    private Registry() { }

    private static final String[] GROUPS = {
        "dev.vantix.modules.CombatModules",
        "dev.vantix.modules.CombatExtraModules",
        "dev.vantix.modules.TrapModules",
        "dev.vantix.modules.MovementModules",
        "dev.vantix.modules.MovementExtraModules",
        "dev.vantix.modules.PlayerModules",
        "dev.vantix.modules.PlayerExtraModules",
        "dev.vantix.modules.WorldModules",
        "dev.vantix.modules.ExploitModules",
        "dev.vantix.modules.RenderModules",
        "dev.vantix.modules.ViewModules",
        "dev.vantix.modules.MiscModules",
        "dev.vantix.modules.UtilityModules",
        "dev.vantix.modules.HudModules",
        "dev.vantix.modules.ExtraHudModules",
        "dev.vantix.modules.OptionModules",
        "dev.vantix.modules.PacketModules"
    };

    public static void registerAll(ModuleManager mm) {
        for (String g : GROUPS) {
            try {
                Class.forName(g).getMethod("register", ModuleManager.class).invoke(null, mm);
            } catch (ClassNotFoundException e) {
                Vantix.LOGGER.warn("Brak grupy modulow {} - pomijam", g);
            } catch (ReflectiveOperationException | LinkageError e) {
                Vantix.LOGGER.error("Nie udalo sie zaladowac grupy {}", g, e);
            }
        }
    }
}
