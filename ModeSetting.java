package dev.vantix.settings;

import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

/** Lista rozwijana: jedna wartosc z kilku. */
public final class ModeSetting extends Setting {
    public final String[] options;
    private final int def;
    private int index;

    public ModeSetting(String name, String def, String... options) {
        super(name);
        this.options = options;
        int i = 0;
        for (int k = 0; k < options.length; k++) if (options[k].equals(def)) i = k;
        this.def = i;
        this.index = i;
    }

    public String get() { return options[index]; }
    public boolean is(String option) { return options[index].equals(option); }
    public int index() { return index; }
    public void setIndex(int i) { if (i >= 0 && i < options.length) index = i; }
    public void set(String option) { for (int k = 0; k < options.length; k++) if (options[k].equals(option)) index = k; }

    @Override public JsonElement save() { return new JsonPrimitive(options[index]); }
    @Override public void load(JsonElement e) { try { set(e.getAsString()); } catch (RuntimeException ignored) { } }
    @Override public void reset() { index = def; }
}
