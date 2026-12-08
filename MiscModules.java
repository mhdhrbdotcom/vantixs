package dev.vantix.modules;

import dev.vantix.module.Category;
import dev.vantix.module.Module;
import dev.vantix.module.ModuleManager;
import dev.vantix.settings.SliderSetting;
import dev.vantix.util.Game;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public final class MiscModules {
    private MiscModules() { }

    public static void register(ModuleManager m) {
        m.register(new DeathPoint(), new TotemWarn(), new InventoryFullWarn(), new HungerWarn(), new AutoDisconnectTimer());
    }

    /** Zapamietuje miejsce smierci i wypisuje je na czacie. */
    public static final class DeathPoint extends Module {
        private double lx, ly, lz;
        private boolean told;

        public DeathPoint() { super("DeathPoint", Category.MISC, "Po śmierci wypisuje na czacie współrzędne, gdzie zginąłeś."); }

        @Override
        public void onTick(Minecraft mc) {
            LocalPlayer p = mc.player;
            if (mc.screen instanceof DeathScreen) {
                if (!told) {
                    told = true;
                    Game.chat(mc, String.format(java.util.Locale.ROOT, "§c[Vantix] Zginąłeś na: %.0f %.0f %.0f", lx, ly, lz));
                }
                return;
            }
            told = false;
            if (p.isAlive()) { lx = p.getX(); ly = p.getY(); lz = p.getZ(); }
        }
    }

    public static final class TotemWarn extends Module {
        private int cooldown;

        public TotemWarn() { super("TotemWarn", Category.MISC, "Ostrzega, gdy nie masz żadnego totemu nieśmiertelności."); }

        @Override
        public void onTick(Minecraft mc) {
            LocalPlayer p = mc.player;
            if (cooldown > 0) { cooldown--; return; }
            boolean has = p.getOffhandItem().is(Items.TOTEM_OF_UNDYING);
            for (int i = 0; i < 36 && !has; i++) has = p.getInventory().getItem(i).is(Items.TOTEM_OF_UNDYING);
            if (!has) { Game.actionBar(mc, "§c⚠ Brak totemu!"); cooldown = 100; }
        }
    }

    public static final class InventoryFullWarn extends Module {
        private int cooldown;

        public InventoryFullWarn() { super("InventoryFullWarn", Category.MISC, "Ostrzega, gdy ekwipunek jest pełny."); }

        @Override
        public void onTick(Minecraft mc) {
            if (cooldown > 0) { cooldown--; return; }
            for (int i = 0; i < 36; i++) {
                ItemStack s = mc.player.getInventory().getItem(i);
                if (s.isEmpty()) return;
            }
            Game.actionBar(mc, "§e⚠ Ekwipunek pełny");
            cooldown = 200;
        }
    }

    public static final class HungerWarn extends Module {
        private final SliderSetting level = slider("Ostrzegaj gdy głód ≤", 6, 1, 19, 1);
        private int cooldown;

        public HungerWarn() { super("HungerWarn", Category.MISC, "Ostrzega, gdy głód jest niski."); }

        @Override
        public void onTick(Minecraft mc) {
            if (cooldown > 0) { cooldown--; return; }
            if (mc.player.getFoodData().getFoodLevel() <= level.getInt()) {
                Game.actionBar(mc, "§e⚠ Jesteś głodny");
                cooldown = 100;
            }
        }
    }

    /** Rozlacza z serwerem po zadanym czasie od wlaczenia. */
    public static final class AutoDisconnectTimer extends Module {
        private final SliderSetting minutes = slider("Po ilu minutach", 30, 1, 240, 1);
        private int ticks;

        public AutoDisconnectTimer() { super("AutoDisconnectTimer", Category.MISC, "Rozłącza z serwerem po ustawionym czasie od włączenia."); }

        @Override protected void onEnable(Minecraft mc) { ticks = 0; }

        @Override
        public void onTick(Minecraft mc) {
            if (mc.getConnection() == null) return;
            if (++ticks < minutes.getInt() * 1200) return;
            setEnabled(false);
            mc.getConnection().getConnection().disconnect(Component.literal("Vantix: upłynął ustawiony czas"));
        }

        @Override public String info() { return Math.max(0, minutes.getInt() - ticks / 1200) + " min"; }
    }
}
