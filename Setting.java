package dev.vantix.settings;

import com.google.gson.JsonElement;

public abstract class Setting {
    public final String name;
    /** Ukryte ustawienia (np. pozycje HUD) nie sa pokazywane w GUI, ale sa zapisywane. */
    public boolean visible = true;

    protected Setting(String name) { this.name = name; }

    public abstract JsonElement save();
    public abstract void load(JsonElement e);
    public abstract void reset();
}
