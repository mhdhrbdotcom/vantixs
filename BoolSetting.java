package dev.vantix.settings;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public final class BoolSetting extends Setting {
    private final boolean def;
    private boolean value;
    public float anim;

    public BoolSetting(String name, boolean def) { super(name); this.def = def; this.value = def; this.anim = def ? 1f : 0f; }

    public boolean get() { return value; }
    public void set(boolean v) { value = v; }
    public void toggle() { value = !value; }

    @Override public JsonElement save() { return new JsonPrimitive(value); }
    @Override public void load(JsonElement e) { try { value = e.getAsBoolean(); } catch (RuntimeException ignored) { } }
    @Override public void reset() { value = def; }
}
