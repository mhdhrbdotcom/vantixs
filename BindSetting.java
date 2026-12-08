package dev.vantix.settings;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

/** Przypisanie klawisza (kod GLFW, -1 = brak). */
public final class BindSetting extends Setting {
    public int key;
    private final int def;

    public BindSetting(String name, int key) { super(name); this.key = key; this.def = key; }

    @Override public JsonElement save() { return new JsonPrimitive(key); }
    @Override public void load(JsonElement e) { try { key = e.getAsInt(); } catch (RuntimeException ignored) { } }
    @Override public void reset() { key = def; }
}
