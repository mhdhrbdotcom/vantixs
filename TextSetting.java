package dev.vantix.settings;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

public final class TextSetting extends Setting {
    private final String def;
    private final int maxLen;
    private String value;

    public TextSetting(String name, String def, int maxLen) { super(name); this.def = def; this.value = def; this.maxLen = maxLen; }

    public String get() { return value; }
    public void set(String v) { value = v.length() > maxLen ? v.substring(0, maxLen) : v; }
    public int maxLen() { return maxLen; }

    @Override public JsonElement save() { return new JsonPrimitive(value); }
    @Override public void load(JsonElement e) { try { set(e.getAsString()); } catch (RuntimeException ignored) { } }
    @Override public void reset() { value = def; }
}
