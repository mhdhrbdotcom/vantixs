package dev.vantix.util;

import org.lwjgl.glfw.GLFW;

/** Odczyt klawiatury i myszy bezposrednio z GLFW (niezalezny od zmian API Minecrafta). */
public final class Keys {
    private Keys() { }

    /** Wszystkie poprawne kody klawiszy GLFW (nieprawidlowe powodowalyby bledy GLFW). */
    public static final int[] VALID;

    static {
        java.util.List<Integer> l = new java.util.ArrayList<>();
        l.add(32); l.add(39);
        for (int k = 44; k <= 57; k++) l.add(k);
        l.add(59); l.add(61);
        for (int k = 65; k <= 93; k++) l.add(k);
        l.add(96);
        for (int k = 256; k <= 269; k++) l.add(k);
        for (int k = 280; k <= 284; k++) l.add(k);
        for (int k = 290; k <= 314; k++) l.add(k);
        for (int k = 320; k <= 348; k++) l.add(k);
        VALID = l.stream().mapToInt(Integer::intValue).toArray();
    }

    public static long window() { return GLFW.glfwGetCurrentContext(); }

    public static boolean down(int key) {
        if (key < 0) return false;
        long w = window();
        return w != 0L && GLFW.glfwGetKey(w, key) == GLFW.GLFW_PRESS;
    }

    public static boolean mouse(int button) {
        long w = window();
        return w != 0L && GLFW.glfwGetMouseButton(w, button) == GLFW.GLFW_PRESS;
    }

    public static boolean shift() { return down(GLFW.GLFW_KEY_LEFT_SHIFT) || down(GLFW.GLFW_KEY_RIGHT_SHIFT); }

    public static boolean ctrl() { return down(GLFW.GLFW_KEY_LEFT_CONTROL) || down(GLFW.GLFW_KEY_RIGHT_CONTROL); }

    public static String name(int key) {
        if (key < 0) return "NONE";
        if (key >= 65 && key <= 90) return String.valueOf((char) key);
        if (key >= 48 && key <= 57) return String.valueOf((char) key);
        if (key >= 290 && key <= 314) return "F" + (key - 289);
        if (key >= 320 && key <= 329) return "NUM" + (key - 320);
        return switch (key) {
            case 32 -> "SPACE";
            case 256 -> "ESC";
            case 257 -> "ENTER";
            case 258 -> "TAB";
            case 259 -> "BACKSPACE";
            case 260 -> "INSERT";
            case 261 -> "DELETE";
            case 262 -> "RIGHT";
            case 263 -> "LEFT";
            case 264 -> "DOWN";
            case 265 -> "UP";
            case 266 -> "PGUP";
            case 267 -> "PGDN";
            case 268 -> "HOME";
            case 269 -> "END";
            case 280 -> "CAPS";
            case 340 -> "LSHIFT";
            case 341 -> "LCTRL";
            case 342 -> "LALT";
            case 344 -> "RSHIFT";
            case 345 -> "RCTRL";
            case 346 -> "RALT";
            default -> "KEY" + key;
        };
    }

    /** Wykrywa zbocze nacisniecia klawisza miedzy kolejnymi wywolaniami poll(). */
    public static final class Tracker {
        private final boolean[] prev = new boolean[GLFW.GLFW_KEY_LAST + 1];
        public final boolean[] edge = new boolean[GLFW.GLFW_KEY_LAST + 1];

        public void poll() {
            for (int k : VALID) {
                boolean now = down(k);
                edge[k] = now && !prev[k];
                prev[k] = now;
            }
        }

        public boolean pressed(int key) { return key >= 0 && key < edge.length && edge[key]; }

        /** Znaki wpisane w tej klatce (litery, cyfry, spacja, - _ . /). */
        public String typed() {
            if (ctrl()) return "";
            boolean sh = shift();
            StringBuilder sb = new StringBuilder();
            for (int k = 65; k <= 90; k++) if (edge[k]) sb.append((char) (sh ? k : k + 32));
            for (int k = 48; k <= 57; k++) if (edge[k]) sb.append((char) k);
            if (edge[32]) sb.append(' ');
            if (edge[45]) sb.append(sh ? '_' : '-');
            if (edge[46]) sb.append('.');
            if (edge[47]) sb.append('/');
            return sb.toString();
        }

        /** Pierwszy nowo wcisniety klawisz (do edytora bindow), albo -1. */
        public int anyPressed() {
            for (int k : VALID) if (edge[k]) return k;
            return -1;
        }
    }
}
