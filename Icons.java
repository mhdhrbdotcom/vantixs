package dev.vantix.render;

import net.minecraft.client.gui.GuiGraphics;

/** Ikony 8x8 rysowane z pikseli (bez zewnetrznych tekstur). */
public final class Icons {
    private Icons() { }

    public static final String[] HOME = {
        "...##...", "..####..", ".######.", "########", ".##..##.", ".##..##.", ".##..##.", ".######."};
    public static final String[] MODULES = {
        "........", ".###.###", ".###.###", ".###.###", "........", ".###.###", ".###.###", ".###.###"};
    public static final String[] COMBAT = {
        ".......#", "......##", ".....##.", "#...##..", ".#.##...", "..###...", ".#.#....", "#...#..."};
    public static final String[] MOVEMENT = {
        "...##...", "..####..", ".######.", "...##...", "...##...", "...##...", "...##...", "...##..."};
    public static final String[] RENDER = {
        "........", "..####..", ".######.", "###..###", "###..###", ".######.", "..####..", "........"};
    public static final String[] PLAYER = {
        "..####..", "..####..", "..####..", "...##...", ".######.", "########", "########", "########"};
    public static final String[] WORLD = {
        "..####..", ".##.###.", "###..###", "####.###", "###..###", ".###.##.", "..####..", "........"};
    public static final String[] SETTINGS = {
        "...##...", ".######.", ".##..##.", "###..###", "###..###", ".##..##.", ".######.", "...##..."};
    public static final String[] CONFIGS = {
        "........", "####....", "########", "########", "########", "########", "########", "........"};
    public static final String[] STAR = {
        "...##...", "...##...", "########", ".######.", "..####..", ".##..##.", ".#....#.", "........"};
    public static final String[] CHECK = {
        "........", "......##", ".....##.", "#...##..", "##.##...", ".###....", "..#.....", "........"};

    public static void draw(GuiGraphics g, String[] icon, int x, int y, int scale, int color) {
        for (int r = 0; r < icon.length; r++) {
            for (int c = 0; c < icon[r].length(); c++) {
                if (icon[r].charAt(c) == '#') Draw.fill(g, x + c * scale, y + r * scale, scale, scale, color);
            }
        }
    }
}
