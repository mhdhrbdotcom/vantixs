package dev.vantix.settings;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonPrimitive;

import java.util.LinkedHashSet;
import java.util.Set;

/** Wielokrotny wybor. */
public final class MultiSetting extends Setting {
    public final String[] options;
    private final Set<String> def = new LinkedHashSet<>();
    private final Set<String> selected = new LinkedHashSet<>();

    public MultiSetting(String name, String[] options, String... defaults) {
        super(name);
        this.options = options;
        for (String d : defaults) { def.add(d); selected.add(d); }
    }

    public boolean has(String option) { return selected.contains(option); }

    public void toggle(String option) { if (!selected.remove(option)) selected.add(option); }

    public int count() { return selected.size(); }

    @Override
    public JsonElement save() {
        JsonArray a = new JsonArray();
        for (String s : selected) a.add(new JsonPrimitive(s));
        return a;
    }

    @Override
    public void load(JsonElement e) {
        try {
            selected.clear();
            for (JsonElement x : e.getAsJsonArray()) {
                String s = x.getAsString();
                for (String o : options) if (o.equals(s)) selected.add(s);
            }
        } catch (RuntimeException ignored) { }
    }

    @Override public void reset() { selected.clear(); selected.addAll(def); }
}
