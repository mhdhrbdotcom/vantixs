package dev.vantix.modules;

import dev.vantix.hud.HudModule;
import dev.vantix.module.ModuleManager;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Elementy HUD korzystajace z mniej pewnych metod Minecrafta (FPS, ping, rysowanie przedmiotow, efekty, czas swiata).
 * Plik jest ladowany refleksyjnie - jesli kompilacja zglosi tu blad, mozna go usunac bez wplywu na reszte klienta.
 */
public final class ExtraHudModules {
    private ExtraHudModules() { }

    public static void register(ModuleManager m) {
        m.register(new FpsHud(), new PingHud(), new ArmorHud(), new PotionHud(), new WorldInfo());
    }

    public static final class FpsHud extends HudModule {
        public FpsHud() { super("FpsHud", "Liczba klatek na sekundę.", 0.005, 0.04); }

        @Override protected List<String> lines(Minecraft mc) { return List.of("FPS: " + mc.getFps()); }
    }

    public static final class PingHud extends HudModule {
        public PingHud() { super("PingHud", "Opóźnienie do serwera w ms.", 0.10, 0.04); }

        @Override
        protected List<String> lines(Minecraft mc) {
            if (mc.getConnection() == null) return List.of("Ping: -");
            var info = mc.getConnection().getPlayerInfo(mc.player.getUUID());
            return List.of("Ping: " + (info == null ? "-" : info.getLatency() + " ms"));
        }
    }

    public static final class ArmorHud extends HudModule {
        public ArmorHud() { super("ArmorHud", "Ikony zbroi z paskiem wytrzymałości.", 0.40, 0.88); }

        @Override protected List<String> lines(Minecraft mc) { return List.of(); }

        @Override
        protected boolean drawCustom(GuiGraphics g, Minecraft mc) {
            LocalPlayer p = mc.player;
            EquipmentSlot[] slots = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
            for (int i = 0; i < slots.length; i++) {
                ItemStack s = p.getItemBySlot(slots[i]);
                if (s.isEmpty()) continue;
                g.renderItem(s, i * 18, 0);
                g.renderItemDecorations(mc.font, s, i * 18, 0);
            }
            customW = 72;
            customH = 18;
            return true;
        }
    }

    public static final class PotionHud extends HudModule {
        public PotionHud() { super("PotionHud", "Aktywne efekty mikstur z czasem.", 0.005, 0.30); }

        @Override
        protected List<String> lines(Minecraft mc) {
            List<String> out = new ArrayList<>();
            for (MobEffectInstance e : mc.player.getActiveEffects()) {
                int sec = e.getDuration() / 20;
                out.add(e.getEffect().value().getDisplayName().getString() + " " + (e.getAmplifier() + 1)
                    + String.format(Locale.ROOT, "  %d:%02d", sec / 60, sec % 60));
            }
            if (out.isEmpty()) out.add("Brak efektów");
            return out;
        }
    }

    public static final class WorldInfo extends HudModule {
        public WorldInfo() { super("WorldInfo", "Czas w świecie i pogoda.", 0.86, 0.80); }

        @Override
        protected List<String> lines(Minecraft mc) {
            long t = mc.level.getDayTime() % 24000L;
            long hour = (t / 1000 + 6) % 24, min = (t % 1000) * 60 / 1000;
            String weather = mc.level.isThundering() ? "burza" : (mc.level.isRaining() ? "deszcz" : "słonecznie");
            return List.of(String.format(Locale.ROOT, "Czas: %02d:%02d", hour, min), "Pogoda: " + weather,
                "Dzień: " + (mc.level.getDayTime() / 24000L));
        }
    }
}
