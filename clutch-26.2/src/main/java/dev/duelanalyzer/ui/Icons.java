package dev.duelanalyzer.ui;

import dev.duelanalyzer.Mode;
import net.minecraft.client.gui.GuiGraphicsExtractor;

/** Original 12x12 pixel icons, one per mode. Drawn with plain fills, no copied textures. */
public final class Icons {
    private static final String[] SWORD = {
        "..........##", ".........o#x", "........o#x.", ".......o#x..", "......o#x...", ".#...o#x....", "..#.o#x.....", "...##x......", "..o#x#......", ".o#x..#.....", "o#x.........", "##x........."
    };
    private static final String[] AXE = {
        "...ooo#.....", "..o#####x..#", ".o#######x#x", ".o#####x.#x.", "..o###x.#x..", "...o##x#x...", "....o##x....", ".....#x.....", "....#x......", "...#x.......", "..#x........", ".xx........."
    };
    private static final String[] MACE = {
        ".....#.o#..x", "....o#oo###.", ".....oo####.", ".....o####xx", ".....####xx.", ".....###xx#.", ".....#xx#x..", "....#x......", "...#x.......", "..#x........", ".#x.........", "#x.........."
    };
    private static final String[] SPEAR_MACE = {
        ".ooo......o#", "ooo#.....oo#", "oo##x...oo#.", "o##x....##..", "..xx...#x...", "...#x.#x....", "....#xx.....", "....##x.....", "...#x.#x....", "..#x...#x...", ".#x.........", "#x.........."
    };
    private static final String[] CRYSTAL = {
        ".....o#.....", "....oo##....", "...ooo###...", "..oooo####..", ".oooooo####.", "oooooooo####", "####ooooxxxx", ".####ooxxxx.", "..####xxxx..", "...###xxx...", "....##xx....", ".....#x....."
    };
    private static final String[] APPLE = {
        "......x..#..", "......xx##..", "....o#####..", "...oo####...", "..o#######..", ".o#########.", ".##########.", ".#########x.", ".########xx.", "..######xx..", "...####xx...", "....##xx...."
    };
    private static final String[] BLOCK = {
        ".....oo.....", "...oooooo...", ".oooooooooo.", "#oooooooooox", "###ooooooxxx", "#####ooxxxxx", "######xxxxxx", "######xxxxxx", "######xxxxxx", "..####xxxx..", "....##xx....", "............"
    };
    private static final String[] CART = {
        "............", "............", "oooooooooooo", "o##########x", "o##########x", ".o########x.", "..o######x..", "..xxxxxxxx..", "..##....##..", "..##....##..", "...x....x...", "............"
    };
    private static final String[] ALL = {
            "............", ".#####.#####.", ".#####.#####.", ".#####.#####.", ".#####.#####.", "............",
            ".#####.#####.", ".#####.#####.", ".#####.#####.", ".#####.#####.", "............", "............"};

    private static final String[] LOGO = {
            "...######...", "..##....##..", ".##......##.", ".##.........", ".##...#.....", ".##..###....",
            ".##...#.....", ".##.........", ".##......##.", "..##....##..", "...######...", "............"};

    public static void drawLogo(GuiGraphicsExtractor g, int x, int y, int cell, int argb) {
        for (int r = 0; r < 12; r++) {
            for (int c = 0; c < 12; c++) {
                if (LOGO[r].charAt(c) == '#') {
                    g.fill(x + c * cell, y + r * cell, x + (c + 1) * cell, y + (r + 1) * cell, argb);
                }
            }
        }
    }

    private static final String[][] SEC = {
            {"...##...", "..####..", ".######.", "########", ".#.##.#.", ".#.##.#.", ".#....#.", ".######."},
            {"........", "........", "......#.", "..#...#.", "..#.#.#.", "#.#.#.#.", "#.#.#.#.", "########"},
            {"........", "########", "........", "########", "........", "########", "........", "........"},
            {"........", ".###.###", ".###.###", ".###.###", "........", ".###.###", ".###.###", ".###.###"},
            {"..####..", "..####..", "..####..", "...##...", ".######.", "########", "########", "........"},
            {"...##...", "...##...", "........", "##.##.##", "##.##.##", "........", "...##...", "...##..."},
            {"..####..", ".#....#.", "#......#", "#......#", "#......#", "#......#", ".#....#.", "..####.."},
            {"########", "#.####.#", "#.####.#", ".######.", "..####..", "...##...", "..####..", ".######."},
            {"#######.", "#######.", "#######.", "#######.", "#.......", "#.......", "#.......", "#......."},
            {"..#..#..", ".######.", "########", "###..###", "###..###", "########", ".######.", "..#..#.."},
            {"...##...", "...##...", "........", "...##...", "...##...", "...##...", "...##...", "..####.."}};

    /** 8x8 glyph for a dashboard section (0 Overview ... 10 Information). */
    public static void drawSec(GuiGraphicsExtractor g, int idx, int x, int y, int cell, int argb) {
        String[] p = SEC[Math.floorMod(idx, SEC.length)];
        for (int r = 0; r < 8; r++) {
            for (int c = 0; c < 8; c++) {
                if (p[r].charAt(c) == '#') {
                    g.fill(x + c * cell, y + r * cell, x + (c + 1) * cell, y + (r + 1) * cell, argb);
                }
            }
        }
    }

    /** Draws the real Clutch logo. Supported sizes: 20, 24 and 32 pixels. */
    public static void drawLogoImg(GuiGraphicsExtractor g, int x, int y, int size, int argb) {
        int n = size >= 32 ? 32 : size >= 24 ? 24 : 20;
        int[] px = n == 32 ? LogoData.P32 : n == 24 ? LogoData.P24 : LogoData.P20;
        int ga = argb >>> 24;
        for (int r = 0; r < n; r++) {
            int c = 0;
            while (c < n) {
                int v = px[r * n + c];
                int a = v >>> 24;
                if (a == 0) {
                    c++;
                    continue;
                }
                int c2 = c + 1;
                while (c2 < n && px[r * n + c2] == v) c2++;
                int aa = Math.max(1, a * ga / 255);
                g.fill(x + c, y + r, x + c2, y + r + 1, (aa << 24) | (v & 0xFFFFFF));
                c = c2;
            }
        }
    }

    private static String[] pattern(Mode m) {
        if (m == null) return ALL;
        return switch (m) {
            case SWORD -> SWORD;
            case AXE -> AXE;
            case MACE -> MACE;
            case SPEAR_MACE -> SPEAR_MACE;
            case CRYSTAL -> CRYSTAL;
            case UHC -> APPLE;
            case SMP -> BLOCK;
            case CART -> CART;
        };
    }

    /** '#' = base color, 'o' = lighter highlight, 'x' = darker shadow. */
    private static int shade(int argb, char ch) {
        int a = argb >>> 24, rr = (argb >> 16) & 255, gg = (argb >> 8) & 255, bb = argb & 255;
        if (ch == 'o') {
            rr += (255 - rr) * 45 / 100; gg += (255 - gg) * 45 / 100; bb += (255 - bb) * 45 / 100;
        } else if (ch == 'x') {
            rr = rr * 60 / 100; gg = gg * 60 / 100; bb = bb * 60 / 100;
        }
        return (a << 24) | (rr << 16) | (gg << 8) | bb;
    }


    public static void draw(GuiGraphicsExtractor g, Mode m, int x, int y, int cell, int argb) {
        String[] p = pattern(m);
        for (int r = 0; r < p.length; r++) {
            for (int c = 0; c < 12; c++) {
                char ch = p[r].charAt(c);
                if (ch != '.') {
                    g.fill(x + c * cell, y + r * cell, x + (c + 1) * cell, y + (r + 1) * cell, shade(argb, ch));
                }
            }
        }
    }
}
