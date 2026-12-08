package dev.vantix.settings;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public final class SliderSetting extends Setting {
    public final double min, max, step;
    private final double def;
    private double value;
    /** Wartosc wyswietlana (animowana) - tylko dla GUI. */
    public float shown = Float.NaN;

    public SliderSetting(String name, double def, double min, double max, double step) {
        super(name);
        this.min = min; this.max = max; this.step = step; this.def = def;
        set(def);
    }

    public double get() { return value; }
    public int getInt() { return (int) Math.round(value); }
    public float getF() { return (float) value; }

    public void set(double v) {
        double snapped = Math.round(v / step) * step;
        snapped = Math.round(snapped * 10000.0) / 10000.0;
        value = Math.max(min, Math.min(max, snapped));
    }

    public double fraction() { return max == min ? 0.0 : (value - min) / (max - min); }

    @Override public JsonElement save() { return new JsonPrimitive(value); }
    @Override public void load(JsonElement e) { try { set(e.getAsDouble()); } catch (RuntimeException ignored) { } }
    @Override public void reset() { set(def); }
}
