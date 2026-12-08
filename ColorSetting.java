package dev.vantix.settings;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;
import dev.vantix.util.ColorUtil;

public final class ColorSetting extends Setting {
    private final int def;
    private int argb;
    /** Reprezentacja HSV uzywana przez wybierak koloru. */
    public float h, s, v;

    public ColorSetting(String name, int argb) {
        super(name);
        this.def = argb;
        set(argb);
    }

    public int get() { return argb; }

    public void set(int color) {
        argb = color | 0xFF000000;
        float[] hsv = ColorUtil.toHsv(argb);
        h = hsv[0]; s = hsv[1]; v = hsv[2];
    }

    public void setHsv(float h, float s, float v) {
        this.h = h; this.s = s; this.v = v;
        argb = ColorUtil.hsv(h, s, v);
    }

    @Override public JsonElement save() { return new JsonPrimitive(String.format("#%06X", argb & 0xFFFFFF)); }

    @Override
    public void load(JsonElement e) {
        try {
            String t = e.getAsString().replace("#", "");
            set((int) Long.parseLong(t, 16));
        } catch (RuntimeException ignored) { }
    }

    @Override public void reset() { set(def); }
}
