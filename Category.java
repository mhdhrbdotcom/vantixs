package dev.vantix.module;

public enum Category {
    COMBAT("Combat"), MOVEMENT("Movement"), PLAYER("Player"), RENDER("Render"),
    WORLD("World"), EXPLOIT("Exploit"), MISC("Misc"), UTILITY("Utility");

    public final String label;

    Category(String label) { this.label = label; }
}
