package dev.vantix.modules;

import dev.vantix.module.Category;
import dev.vantix.module.Module;
import dev.vantix.module.ModuleManager;
import dev.vantix.settings.ModeSetting;
import dev.vantix.settings.SliderSetting;
import dev.vantix.settings.TextSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.protocol.game.ServerboundMovePlayerPacket;

/**
 * Moduly wysylajace pakiety lub komendy (NoFall, AutoLogin, AutoCommand). Maja najwyzsze ryzyko zmian API w 1.21.11,
 * wiec plik jest ladowany refleksyjnie - w razie bledu kompilacji mozna go usunac bez wplywu na reszte klienta.
 */
public final class PacketModules {
    private PacketModules() { }

    public static void register(ModuleManager m) {
        m.register(new NoFall(), new AutoLogin(), new AutoCommand());
    }

    public static final class NoFall extends Module {
        private final SliderSetting distance = slider("Od wysokości", 3.0, 2.0, 10.0, 0.5);

        public NoFall() { super("NoFall", Category.EXPLOIT, "Zgłasza serwerowi lądowanie podczas spadania (serwer może to odrzucić)."); }

        @Override
        public void onTick(Minecraft mc) {
            if (mc.getConnection() == null || mc.player.onGround()) return;
            if (mc.player.fallDistance > distance.get()) {
                mc.getConnection().send(new ServerboundMovePlayerPacket.StatusOnly(true, mc.player.horizontalCollision));
            }
        }
    }

    /** Wysyla komende logowania po wejsciu na serwer. Haslo jest zapisywane w pliku konfiguracji jako zwykly tekst. */
    public static final class AutoLogin extends Module {
        private final ModeSetting command = mode("Komenda", "login", "login", "l", "log");
        private final TextSetting password = text("Hasło", "", 32);
        private final SliderSetting delay = slider("Opóźnienie (sekundy)", 3, 1, 15, 1);
        private Object lastPlayer;
        private int ticks;
        private boolean sent;

        public AutoLogin() { super("AutoLogin", Category.MISC, "Po wejściu na serwer wysyła /login z podanym hasłem (hasło trafia do pliku konfiguracji)."); }

        @Override
        public void onTick(Minecraft mc) {
            if (mc.player != lastPlayer) { lastPlayer = mc.player; ticks = 0; sent = false; }
            if (sent || mc.getConnection() == null || password.get().isEmpty()) return;
            if (++ticks < delay.getInt() * 20) return;
            sent = true;
            mc.getConnection().sendCommand(command.get() + " " + password.get());
        }
    }

    public static final class AutoCommand extends Module {
        private final TextSetting text = text("Komenda (bez /)", "", 64);
        private final SliderSetting interval = slider("Co ile sekund", 60, 5, 600, 5);
        private int ticks;

        public AutoCommand() { super("AutoCommand", Category.MISC, "Cyklicznie wysyła ustawioną komendę (np. kit, daily)."); }

        @Override
        public void onTick(Minecraft mc) {
            if (mc.getConnection() == null || text.get().isBlank()) return;
            if (++ticks < interval.getInt() * 20) return;
            ticks = 0;
            String c = text.get().trim();
            mc.getConnection().sendCommand(c.startsWith("/") ? c.substring(1) : c);
        }

        @Override public String info() { return text.get(); }
    }
}
