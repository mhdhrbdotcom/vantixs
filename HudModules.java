package dev.vantix.modules;

import dev.vantix.core.Vantix;
import dev.vantix.gui.GuiSettings;
import dev.vantix.gui.Theme;
import dev.vantix.hud.HudModule;
import dev.vantix.module.Module;
import dev.vantix.module.ModuleManager;
import dev.vantix.render.Draw;
import dev.vantix.util.Game;
import dev.vantix.util.Keys;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;
import org.lwjgl.glfw.GLFW;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;
import java.util.Locale;

/** Elementy HUD (kategoria Utility): kazdy jest przesuwalny w Edytorze HUD i ma wlasne ustawienia. */
public final class HudModules {
    private HudModules() { }

    public static void register(ModuleManager m) {
        m.register(new Watermark(), new Coordinates(), new Direction(), new ModuleList(), new StatusPanel(),
            new Keystrokes(), new Clock(), new SessionTimer(), new SpeedHud(), new CpsHud(), new NearbyPlayers(),
            new TargetHud(), new LookingAtHud(), new NetherCoords(), new RotationHud(), new HealthHud(),
            new FoodHud(), new TotemCount(), new ItemCounter());
    }

    private static String f1(double v) { return String.format(Locale.ROOT, "%.1f", v); }

    public static final class Watermark extends HudModule {
        public Watermark() { super("Watermark", "Nazwa i wersja klienta.", 0.005, 0.01); }

        @Override protected List<String> lines(Minecraft mc) { return List.of("Vantix " + Vantix.VERSION); }
    }

    public static final class Coordinates extends HudModule {
        public Coordinates() { super("Coordinates", "Twoje współrzędne XYZ.", 0.005, 0.90); }

        @Override
        protected List<String> lines(Minecraft mc) {
            LocalPlayer p = mc.player;
            return List.of("XYZ: " + f1(p.getX()) + "  " + f1(p.getY()) + "  " + f1(p.getZ()));
        }
    }

    public static final class Direction extends HudModule {
        public Direction() { super("Direction", "Kierunek patrzenia i kąty.", 0.005, 0.85); }

        @Override
        protected List<String> lines(Minecraft mc) {
            LocalPlayer p = mc.player;
            String dir = switch (p.getDirection().getName()) {
                case "north" -> "N (-Z)";
                case "south" -> "S (+Z)";
                case "east" -> "E (+X)";
                default -> "W (-X)";
            };
            return List.of("Kierunek: " + dir);
        }
    }

    public static final class ModuleList extends HudModule {
        public ModuleList() { super("ModuleList", "Lista aktywnych modułów.", 0.86, 0.01); }

        @Override
        protected List<String> lines(Minecraft mc) {
            List<String> out = new ArrayList<>();
            for (Module m : Vantix.modules().all()) {
                if (!m.enabled() || m instanceof HudModule) continue;
                String info = m.info();
                out.add(info.isEmpty() ? m.name() : m.name() + " " + info);
            }
            out.sort((a, b) -> Draw.width(b) - Draw.width(a));
            if (out.isEmpty()) out.add("(brak aktywnych)");
            return out;
        }
    }

    public static final class StatusPanel extends HudModule {
        private long start = System.nanoTime();

        public StatusPanel() { super("StatusPanel", "Panel statusu: moduły, życie, czas sesji.", 0.005, 0.08); }

        @Override protected void onEnable(Minecraft mc) { start = System.nanoTime(); }

        @Override
        protected List<String> lines(Minecraft mc) {
            LocalPlayer p = mc.player;
            long sec = (System.nanoTime() - start) / 1_000_000_000L;
            return List.of("Vantix | aktywne: " + Vantix.modules().enabledCount(),
                "HP: " + f1(p.getHealth()) + "  Głód: " + p.getFoodData().getFoodLevel(),
                String.format(Locale.ROOT, "Sesja: %02d:%02d", sec / 60, sec % 60));
        }
    }

    public static final class Keystrokes extends HudModule {
        public Keystrokes() { super("Keystrokes", "Pokazuje wciśnięte klawisze WASD i spację.", 0.005, 0.50); }

        @Override protected List<String> lines(Minecraft mc) { return List.of(); }

        private void key(GuiGraphics g, boolean down, String label, int x, int y, int w, int h) {
            Draw.rr(g, x, y, w, h, 4, down ? Draw.withAlpha(GuiSettings.a1(), 0xE0) : 0xB00A0A10);
            Draw.text(g, label, x + (w - Draw.width(label)) / 2, y + (h - 8) / 2, Theme.TEXT);
        }

        @Override
        protected boolean drawCustom(GuiGraphics g, Minecraft mc) {
            int k = 18, gap = 2;
            key(g, mc.options.keyUp.isDown(), "W", k + gap, 0, k, k);
            key(g, mc.options.keyLeft.isDown(), "A", 0, k + gap, k, k);
            key(g, mc.options.keyDown.isDown(), "S", k + gap, k + gap, k, k);
            key(g, mc.options.keyRight.isDown(), "D", 2 * (k + gap), k + gap, k, k);
            key(g, mc.options.keyJump.isDown(), "---", 0, 2 * (k + gap), 3 * k + 2 * gap, 12);
            customW = 3 * k + 2 * gap;
            customH = 2 * (k + gap) + 12;
            return true;
        }
    }

    public static final class Clock extends HudModule {
        private static final DateTimeFormatter FMT = DateTimeFormatter.ofPattern("HH:mm:ss");

        public Clock() { super("Clock", "Aktualna godzina systemowa.", 0.93, 0.95); }

        @Override protected List<String> lines(Minecraft mc) { return List.of(LocalTime.now().format(FMT)); }
    }

    public static final class SessionTimer extends HudModule {
        private long start = System.nanoTime();

        public SessionTimer() { super("SessionTimer", "Czas od włączenia elementu.", 0.88, 0.90); }

        @Override protected void onEnable(Minecraft mc) { start = System.nanoTime(); }

        @Override
        protected List<String> lines(Minecraft mc) {
            long s = (System.nanoTime() - start) / 1_000_000_000L;
            return List.of(String.format(Locale.ROOT, "Czas: %02d:%02d:%02d", s / 3600, (s / 60) % 60, s % 60));
        }
    }

    public static final class SpeedHud extends HudModule {
        public SpeedHud() { super("SpeedHud", "Prędkość pozioma w blokach na sekundę.", 0.005, 0.95); }

        @Override
        protected List<String> lines(Minecraft mc) {
            Vec3 d = mc.player.getDeltaMovement();
            return List.of("Prędkość: " + f1(Math.sqrt(d.x * d.x + d.z * d.z) * 20.0) + " b/s");
        }
    }

    public static final class CpsHud extends HudModule {
        private final Deque<Long> left = new ArrayDeque<>(), right = new ArrayDeque<>();
        private boolean pl, pr;

        public CpsHud() { super("CpsHud", "Kliknięcia na sekundę (LPM | PPM).", 0.80, 0.95); }

        @Override
        protected List<String> lines(Minecraft mc) {
            long now = System.currentTimeMillis();
            boolean l = Keys.mouse(GLFW.GLFW_MOUSE_BUTTON_LEFT), r = Keys.mouse(GLFW.GLFW_MOUSE_BUTTON_RIGHT);
            if (l && !pl) left.add(now);
            if (r && !pr) right.add(now);
            pl = l;
            pr = r;
            while (!left.isEmpty() && now - left.peek() > 1000) left.poll();
            while (!right.isEmpty() && now - right.peek() > 1000) right.poll();
            return List.of("CPS: " + left.size() + " | " + right.size());
        }
    }

    public static final class NearbyPlayers extends HudModule {
        private final dev.vantix.settings.SliderSetting range = slider("Zasięg", 64, 8, 256, 8);

        public NearbyPlayers() { super("NearbyPlayers", "Lista graczy w pobliżu z odległościami.", 0.005, 0.20); }

        @Override
        protected List<String> lines(Minecraft mc) {
            List<String> out = new ArrayList<>();
            for (Player other : mc.level.players()) {
                if (other == mc.player) continue;
                double d = mc.player.distanceTo(other);
                if (d <= range.get() && out.size() < 8) out.add(other.getName().getString() + "  " + Math.round(d) + "m");
            }
            if (out.isEmpty()) out.add("Brak graczy w zasięgu");
            return out;
        }
    }

    public static final class TargetHud extends HudModule {
        public TargetHud() { super("TargetHud", "Informacje o najbliższym graczu: nick, życie, odległość.", 0.40, 0.60); }

        @Override
        protected List<String> lines(Minecraft mc) {
            Player t = Game.Targets.nearestPlayer(mc, 12.0);
            if (t == null) return List.of("Brak celu");
            int bars = Math.max(0, Math.min(10, Math.round(t.getHealth() / Math.max(1f, t.getMaxHealth()) * 10f)));
            return List.of(t.getName().getString(), "|".repeat(bars) + "." .repeat(10 - bars) + " " + f1(t.getHealth()) + " HP",
                "Dystans: " + f1(mc.player.distanceTo(t)));
        }
    }

    public static final class LookingAtHud extends HudModule {
        public LookingAtHud() { super("LookingAtHud", "Nazwa bloku lub bytu, na który patrzysz.", 0.40, 0.45); }

        @Override
        protected List<String> lines(Minecraft mc) {
            if (mc.hitResult instanceof BlockHitResult b && !mc.level.getBlockState(b.getBlockPos()).isAir()) {
                return List.of(mc.level.getBlockState(b.getBlockPos()).getBlock().getName().getString());
            }
            if (mc.hitResult instanceof EntityHitResult e) {
                Entity en = e.getEntity();
                return List.of(en.getName().getString());
            }
            return List.of("-");
        }
    }

    public static final class NetherCoords extends HudModule {
        public NetherCoords() { super("NetherCoords", "Współrzędne w Netherze (x/8) obok tych z Overworld.", 0.005, 0.88); }

        @Override
        protected List<String> lines(Minecraft mc) {
            LocalPlayer p = mc.player;
            return List.of("Nether: " + Math.round(p.getX() / 8.0) + "  " + Math.round(p.getZ() / 8.0),
                "Overworld: " + Math.round(p.getX() * 8.0) + "  " + Math.round(p.getZ() * 8.0));
        }
    }

    public static final class RotationHud extends HudModule {
        public RotationHud() { super("RotationHud", "Yaw i pitch (kąty patrzenia).", 0.005, 0.80); }

        @Override
        protected List<String> lines(Minecraft mc) {
            LocalPlayer p = mc.player;
            return List.of("Yaw: " + f1(net.minecraft.util.Mth.wrapDegrees(p.getYRot())) + "  Pitch: " + f1(p.getXRot()));
        }
    }

    public static final class HealthHud extends HudModule {
        public HealthHud() { super("HealthHud", "Zdrowie i maksymalne zdrowie.", 0.45, 0.88); }

        @Override
        protected List<String> lines(Minecraft mc) {
            LocalPlayer p = mc.player;
            return List.of("HP: " + f1(p.getHealth()) + " / " + f1(p.getMaxHealth()));
        }
    }

    public static final class FoodHud extends HudModule {
        public FoodHud() { super("FoodHud", "Głód i nasycenie.", 0.45, 0.92); }

        @Override
        protected List<String> lines(Minecraft mc) {
            var food = mc.player.getFoodData();
            return List.of("Głód: " + food.getFoodLevel() + "  Nasycenie: " + f1(food.getSaturationLevel()));
        }
    }

    public static final class TotemCount extends HudModule {
        public TotemCount() { super("TotemCount", "Liczba totemów nieśmiertelności w ekwipunku.", 0.30, 0.95); }

        @Override
        protected List<String> lines(Minecraft mc) {
            LocalPlayer p = mc.player;
            int n = p.getOffhandItem().is(Items.TOTEM_OF_UNDYING) ? p.getOffhandItem().getCount() : 0;
            for (int i = 0; i < 36; i++) {
                ItemStack s = p.getInventory().getItem(i);
                if (s.is(Items.TOTEM_OF_UNDYING)) n += s.getCount();
            }
            return List.of("Totemy: " + n);
        }
    }

    public static final class ItemCounter extends HudModule {
        public ItemCounter() { super("ItemCounter", "Ile sztuk przedmiotu z ręki masz w ekwipunku.", 0.60, 0.95); }

        @Override
        protected List<String> lines(Minecraft mc) {
            LocalPlayer p = mc.player;
            ItemStack held = p.getMainHandItem();
            if (held.isEmpty()) return List.of("Ręka: pusta");
            int n = 0;
            for (int i = 0; i < 36; i++) {
                ItemStack s = p.getInventory().getItem(i);
                if (ItemStack.isSameItemSameComponents(held, s)) n += s.getCount();
            }
            return List.of(held.getHoverName().getString() + ": " + n);
        }
    }
}
