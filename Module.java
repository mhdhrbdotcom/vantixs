package dev.vantix.module;

import dev.vantix.settings.BindSetting;
import dev.vantix.settings.BoolSetting;
import dev.vantix.settings.ColorSetting;
import dev.vantix.settings.ModeSetting;
import dev.vantix.settings.MultiSetting;
import dev.vantix.settings.Setting;
import dev.vantix.settings.SliderSetting;
import dev.vantix.settings.TextSetting;
import net.minecraft.client.Minecraft;

import java.util.ArrayList;
import java.util.List;

public abstract class Module {
    private final String name;
    private final String description;
    private final Category category;
    private final List<Setting> settings = new ArrayList<>();
    private boolean enabled;

    public final BindSetting bind = new BindSetting("Bind", -1);
    /** Ostatni blad modulu (modul wylacza sie po bledzie, zamiast wywalac gre). */
    public String error;
    /** Animacja aktywacji 0..1, aktualizowana przez GUI/HUD. */
    public float animation;
    /** Moduly-akcje wykonuja sie raz i same sie wylaczaja; nie sa zapamietywane jako wlaczone. */
    public boolean action;

    protected Module(String name, Category category, String description) {
        this.name = name;
        this.category = category;
        this.description = description;
    }

    public final String name() { return name; }
    public final String description() { return description; }
    public final Category category() { return category; }
    public final boolean enabled() { return enabled; }
    public final List<Setting> settings() { return settings; }

    protected final BoolSetting bool(String n, boolean def) { BoolSetting s = new BoolSetting(n, def); settings.add(s); return s; }
    protected final SliderSetting slider(String n, double def, double min, double max, double step) { SliderSetting s = new SliderSetting(n, def, min, max, step); settings.add(s); return s; }
    protected final ModeSetting mode(String n, String def, String... options) { ModeSetting s = new ModeSetting(n, def, options); settings.add(s); return s; }
    protected final MultiSetting multi(String n, String[] options, String... defaults) { MultiSetting s = new MultiSetting(n, options, defaults); settings.add(s); return s; }
    protected final ColorSetting color(String n, int argb) { ColorSetting s = new ColorSetting(n, argb); settings.add(s); return s; }
    protected final TextSetting text(String n, String def, int maxLen) { TextSetting s = new TextSetting(n, def, maxLen); settings.add(s); return s; }

    public final void setEnabled(boolean value) {
        if (value == enabled) return;
        enabled = value;
        if (value) error = null;
        try {
            if (value) onEnable(Minecraft.getInstance()); else onDisable(Minecraft.getInstance());
        } catch (RuntimeException e) {
            error = e.getClass().getSimpleName();
            enabled = false;
        }
    }

    public final void toggle() { setEnabled(!enabled); }

    /** Tekst statusu pokazywany w GUI. */
    public String status() {
        if (error != null) return "Błąd: " + error;
        return enabled ? "Aktywny" : "Nieaktywny";
    }

    /** Krotka informacja dopisywana na liscie aktywnych modulow (HUD). */
    public String info() { return ""; }

    protected void onEnable(Minecraft mc) { }
    protected void onDisable(Minecraft mc) { }
    public void onTick(Minecraft mc) { }
}
