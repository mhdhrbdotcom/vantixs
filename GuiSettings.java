package dev.vantix.gui;

import dev.vantix.settings.BindSetting;
import dev.vantix.settings.BoolSetting;
import dev.vantix.settings.ColorSetting;
import dev.vantix.settings.ModeSetting;
import dev.vantix.settings.Setting;
import dev.vantix.settings.SliderSetting;
import dev.vantix.settings.TextSetting;

import java.util.List;

/** Ustawienia wygladu i zachowania interfejsu (zapisywane razem z konfiguracja). */
public final class GuiSettings {
    private GuiSettings() { }

    public static final String[] PRESETS = {"Vantix", "Nebula", "Ocean", "Emerald", "Crimson", "Polska", "USA", "Neon", "Własny"};
    private static final int[][] COLORS = {
        {0xFF4C7DFF, 0xFF9B5CFF}, {0xFF8A5CFF, 0xFFFF5CC8}, {0xFF22D3EE, 0xFF3B82F6}, {0xFF22C55E, 0xFF14B8A6},
        {0xFFEF4444, 0xFFF97316}, {0xFFFFFFFF, 0xFFDC143C}, {0xFF3C6EFF, 0xFFE0344A}, {0xFF00F0FF, 0xFFFF2BD6}
    };

    public static final ModeSetting PRESET = new ModeSetting("Motyw", "Vantix", PRESETS);
    public static final ColorSetting ACCENT1 = new ColorSetting("Akcent 1", COLORS[0][0]);
    public static final ColorSetting ACCENT2 = new ColorSetting("Akcent 2", COLORS[0][1]);
    public static final SliderSetting SCALE = new SliderSetting("Skala GUI", 1.0, 0.6, 1.6, 0.05);
    public static final BoolSetting NOTIFY = new BoolSetting("Powiadomienia", true);
    public static final BoolSetting HUD = new BoolSetting("HUD włączony", true);

    public static final String[] COUNTRIES = {"Polska", "USA", "Niemcy", "Francja", "Wielka Brytania", "Włochy", "Hiszpania",
        "Portugalia", "Brazylia", "Argentyna", "Meksyk", "Kanada", "Japonia", "Chiny", "Indie", "Ukraina", "Szwecja",
        "Norwegia", "Australia", "Turcja"};
    public static final ModeSetting COUNTRY = new ModeSetting("Kraj", "Polska", COUNTRIES);
    public static final TextSetting PERSON = new TextSetting("Osoba", "Maria Sklodowska-Curie", 28);
    /** Klawisz otwierajacy menu (GLFW 79 = O). */
    public static final BindSetting OPEN_KEY = new BindSetting("Klawisz menu", 79);

    /** Skala faktycznie uzywana przez GUI (zmienia sie dopiero po puszczeniu suwaka). */
    public static float applied = 1.0f;

    public static List<Setting> all() { return List.of(PRESET, ACCENT1, ACCENT2, SCALE, NOTIFY, HUD, COUNTRY, PERSON, OPEN_KEY); }

    public static void applyPreset(String name) {
        PRESET.set(name);
        for (int i = 0; i < COLORS.length; i++) {
            if (PRESETS[i].equals(name)) { ACCENT1.set(COLORS[i][0]); ACCENT2.set(COLORS[i][1]); }
        }
    }

    public static void resetAll() {
        for (Setting s : all()) s.reset();
        applyPreset("Vantix");
        applied = (float) SCALE.get();
    }

    /** Kolory akcentow danego motywu (indeks w PRESETS); dla 'Wlasny' - aktualne akcenty. */
    public static int[] presetColors(int i) { return i < COLORS.length ? COLORS[i] : new int[]{ACCENT1.get(), ACCENT2.get()}; }

    public static int a1() { return ACCENT1.get(); }
    public static int a2() { return ACCENT2.get(); }
}
