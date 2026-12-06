package dev.duelanalyzer.ui;

import dev.duelanalyzer.DuelAnalyzerClient;
import dev.duelanalyzer.DuelRecord;
import dev.duelanalyzer.Mode;
import dev.duelanalyzer.Stats;
import dev.duelanalyzer.Store;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Main menu: glass dashboard with a left sidebar and eleven sections. */
public class DashboardScreen extends GlassScreen {
    private static final String[] SECS = {"Übersicht", "Trends", "Alle Duelle", "Pro Modus", "Gegner",
            "Schwächen", "Spielstil", "Rekorde", "Ziele", "Optionen", "Info"};
    private static final String[] TIERS = {"Bronze", "Silber", "Gold", "Diamant"};
    private static final int[] TIER_COL = {0xcd8a4a, 0xc9d3dd, 0xffd36a, 0x6fe8ff};
    private static final String[][] WEAK_PREVIEW = {
            {"Schlagen vor dem Cooldown", "Clutch prüft das nach deinen ersten Kämpfen."},
            {"Späte Gapples", "Clutch prüft das nach deinen ersten Kämpfen."},
            {"Späte Perlen", "Clutch prüft das nach deinen ersten Kämpfen."},
            {"Schläge in den Schild", "Clutch prüft das nach deinen ersten Kämpfen."},
            {"Zu viel Schaden kassiert", "Clutch prüft das nach deinen ersten Kämpfen."}};
    private static final String[][] HABIT_PREVIEW = {
            {"Sprint-Treffer", "Wie oft deine Treffer Sprint-Treffer sind."},
            {"Crits", "Wie oft deine Treffer Crits sind."},
            {"Perlen und Gapples pro Kampf", "So viele nutzt du im Schnitt."},
            {"Startabstand", "Wie weit weg du einen Kampf beginnst."},
            {"Kampfdauer", "Wie lange deine Kämpfe dauern."}};
    private static final String[][] REC_PREVIEW = {
            {"Beste Combo", "Deine längste Trefferkette."},
            {"Längste Siegesserie", "Siege in Folge."},
            {"Meiste Treffer in einem Duell", "Dein wildester Kampf."},
            {"Schnellster Sieg", "Dein schnellster Kill."}};

    private int sec = 0;
    private Mode modeSel = null;   // null = All modes (used by Weaknesses/Habits/Records/Goals)
    private Mode detail = null;    // mode detail view in "By mode"
    private int sort = 0;          // 0 win rate, 1 fights, 2 A-Z
    private int scroll = 0;
    private float scrollShown = 0, hlRel = -1;
    private long changed = 0;
    private int contentW = 300;
    private String[][] previewList;
    private static final String VERSION = "0.1.20";
    private static final int[] ICON_COL = {0x5ad1ff, 0x6fe3a0, 0x8fd3ff, 0xc8b6ff, 0x4d8cff, 0xff7b7b, 0x4fe0c0, 0xffd36a, 0xff7bd5, 0xb3a5d6, 0x8fe3ff};
    private static final int[] STAT_COL = {0, 0x6fe3a0, 0xc8b6ff, 0xffb36b, 0xffd36a};
    private static final String[] SUB = {"Willkommen bei Clutch", "Deine letzten 20 Duelle", "Jeder Kampf, den du gespielt hast", "Werte für jeden Modus",
            "Gegen wen du gekämpft hast", "Was dich Kämpfe kostet", "Wie du spielst", "Deine besten Momente", "Ziele, die du dir selbst setzt",
            "Menü und Aussehen", "Über Clutch"};

    private void touch() {
        changed = System.currentTimeMillis();
        scrollShown = 0;
    }

    public DashboardScreen() {
        super("Clutch");
    }

    private void go(int s) {
        sec = s;
        scroll = 0;
        detail = null;
        touch();
    }

    @Override
    protected void drawContent(GuiGraphicsExtractor g, int mx, int my) {
        int sw = 112;
        rfill(g, px + 6, py + 6, sw - 6, ph - 12, 4, fa(0x000000, 70));
        rline(g, px + 6, py + 6, sw - 6, ph - 12, 4, fa(0xFFFFFF, 30));
        Icons.drawLogoImg(g, px + 11, py + 11, 24, fa(0xFFFFFF, 255));
        text(g, "Clutch", px + 40, py + 14, 0xFFFFFF);
        textDim(g, "Duell-Analyse", px + 40, py + 25);
        int iy = py + 36;
        int rowH = Math.max(14, Math.min(21, (ph - 36 - 36) / SECS.length));
        float tgtRel = 36 + sec * rowH;
        hlRel = hlRel < 0 ? tgtRel : hlRel + (tgtRel - hlRel) * smooth;
        int hy = py + Math.round(hlRel);
        rfill(g, px + 10, hy, sw - 14, rowH - 2, 3, fa(accent(), 60));
        rline(g, px + 10, hy, sw - 14, rowH - 2, 3, fa(accent(), 140));
        g.fill(px + 8, hy + 3, px + 10, hy + rowH - 5, fa(accent(), 255));
        for (int i = 0; i < SECS.length; i++) {
            final int idx = i;
            boolean on = sec == i;
            float hv = hover(px + 10, iy, sw - 14, rowH - 2);
            if (!on && hv > 0.02f) rfill(g, px + 10, iy, sw - 14, rowH - 2, 3, fa(0xFFFFFF, (int) (hv * 26)));
            int cellS = rowH >= 19 ? 2 : 1;
            int isz = 8 * cellS;
            Icons.drawSec(g, i, px + 14, iy + (rowH - 2 - isz) / 2, cellS, fa(ICON_COL[i], on ? 255 : 190));
            int ty = iy + (rowH - 2 - 8) / 2;
            int tx = px + 14 + isz + 5;
            if (on) text(g, SECS[i], tx, ty, accent());
            else textDim(g, SECS[i], tx, ty);
            hit(px + 10, iy, sw - 14, rowH - 2, () -> go(idx));
            iy += rowH;
        }
        if (iy + 6 < py + ph - 30) {
            g.fill(px + 12, py + ph - 32, px + sw - 6, py + ph - 31, fa(0xFFFFFF, 30));
            textDim(g, "Clutch v" + VERSION, px + 14, py + ph - 26);
        }
        chip(g, "x", px + pw - 22, py + 7, 14, false, this::onClose);

        float t = Store.cfg.anims ? Math.min(1f, (System.currentTimeMillis() - changed) / 280f) : 1f;
        cp = 1f - (1f - t) * (1f - t) * (1f - t);
        int cx = px + sw + 12, cy = py + 10 + Math.round((1f - cp) * 10), cw = pw - sw - 22, ch = ph - 32;
        scrollShown += (scroll - scrollShown) * smooth;
        final int scrollTarget = scroll;
        scroll = Math.round(scrollShown);
        final int shownBefore = scroll;
        contentW = cw;
        text(g, SECS[sec], cx, cy, 0xFFFFFF);
        textDim(g, SUB[sec], cx + tw(SECS[sec]) + 8, cy);
        g.fill(cx, cy + 11, cx + 16, cy + 12, fa(accent(), 255));
        cy += 16;
        ch -= 16;
        switch (sec) {
            case 0 -> overview(g, cx, cy, cw, ch);
            case 1 -> trends(g, cx, cy, cw, ch);
            case 2 -> allDuels(g, cx, cy, cw, ch);
            case 3 -> byMode(g, cx, cy, cw, ch);
            case 4 -> opponents(g, cx, cy, cw, ch);
            case 5, 6, 7, 8 -> {
                modeBar(g, cx, cy, cw);
                cy += 20;
                ch -= 20;
                if (sec == 5) weaknesses(g, cx, cy, cw, ch);
                else if (sec == 6) habits(g, cx, cy, cw, ch);
                else if (sec == 7) records(g, cx, cy, cw, ch);
                else goals(g, cx, cy, cw, ch);
            }
            case 9 -> settings(g, cx, cy, cw, ch);
            default -> information(g, cx, cy, cw, ch);
        }
        if (scroll != shownBefore) scrollShown = scroll; else scroll = scrollTarget;
        cp = 1f;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        scroll = Math.max(0, scroll - (int) (sy * 20));
        return true;
    }

    // ---------- shared pieces ----------

    private void empty(GuiGraphicsExtractor g, int x, int y, String msg) {
        int w = contentW;
        box(g, x, y, w, 40, 18);
        strip(g, x, y, 40, fa(accent(), 200));
        Icons.drawLogoImg(g, x + 8, y + 10, 20, fa(0xFFFFFF, 210));
        text(g, "Noch nichts hier", x + 34, y + 9, 0xFFFFFF);
        textDim(g, fit(msg, w - 46), x + 34, y + 22);
    }

    private void open(DuelRecord d) {
        dev.duelanalyzer.DuelAnalyzerClient.openScreen(Minecraft.getInstance(), new AnalysisScreen(d, this));
    }

    private void modeBar(GuiGraphicsExtractor g, int x, int y, int w) {
        int cnt = Store.forMode(modeSel).size();
        chip(g, "<", x, y, 16, false, () -> cycle(-1));
        String label = modeSel == null ? "Alle Modi" : modeSel.label;
        int lw = 150;
        box(g, x + 19, y, lw, 14, 22);
        if (modeSel != null) Icons.draw(g, modeSel, x + 23, y + 1, 1, fa(modeSel.rgb, 255));
        text(g, label + "  (" + cnt + " Kämpfe)", x + 38, y + 3, modeSel == null ? 0xFFFFFF : modeSel.rgb);
        chip(g, ">", x + 22 + lw, y, 16, false, () -> cycle(1));
    }

    private void cycle(int dir) {
        Mode[] all = Mode.values();
        int i = modeSel == null ? -1 : modeSel.ordinal();
        i += dir;
        if (i < -1) i = all.length - 1;
        if (i >= all.length) i = -1;
        modeSel = i < 0 ? null : all[i];
        scroll = 0;
        touch();
    }

    private void card(GuiGraphicsExtractor g, int x, int y, int w, String title, String body, int rgb) {
        box(g, x, y, w, 34, 20);
        strip(g, x, y, 34, fa(rgb, 255));
        text(g, fit(title, w - 14), x + 8, y + 5, rgb);
        textDim(g, fit(body, w - 14), x + 8, y + 18);
    }

    private void cards(GuiGraphicsExtractor g, List<String[]> items, int x, int y, int w, int h, int rgb, String emptyMsg) {
        if (items.isEmpty()) {
            empty(g, x, y, emptyMsg);
            if (previewList != null) {
                int yy2 = y + 46;
                for (String[] pv : previewList) {
                    if (yy2 + 34 > y + h) break;
                    card(g, x, yy2, w, pv[0], pv[1], rgb);
                    yy2 += 38;
                }
            }
            previewList = null;
            return;
        }
        previewList = null;
        int total = items.size() * 38;
        scroll = Math.min(scroll, Math.max(0, total - h));
        setClip(g, x, y, w, h);
        int yy = y - scroll;
        for (String[] it : items) {
            card(g, x, yy, w, it[0], it[1], rgb);
            yy += 38;
        }
        endClip(g);
    }

    // ---------- sections ----------

    private String bestModeText() {
        Mode best = null;
        double bw = -1;
        for (Mode m : Mode.values()) {
            Stats st = Stats.of(Store.forMode(m));
            if (st.fights > 0 && st.winRate() > bw) {
                bw = st.winRate();
                best = m;
            }
        }
        return best == null ? "Noch keine Moduswerte" : "Bester: " + best.label + " " + (int) Math.round(bw * 100) + "%";
    }

    private void overview(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        List<DuelRecord> all = Store.duels;
        Stats s = Stats.of(all);
        // banner
        box(g, x, y, w, 40, 24);
        g.fillGradient(x + 3, y + 2, x + w - 3, y + 38, fa(accent(), 70), fa(theme().bg2, 20));
        long tm = System.currentTimeMillis();
        for (int i = 0; i < 16; i++) {
            int sx = x + 90 + (i * 97) % Math.max(1, w - 130);
            int sy = y + 4 + (i * 37) % 32;
            double twk = 0.5 + 0.5 * Math.sin(tm / 450.0 + i * 1.7);
            int sz = i % 4 == 0 ? 2 : 1;
            g.fill(sx, sy, sx + sz, sy + sz, fa(0xFFFFFF, (int) (50 + 150 * twk)));
        }
        Icons.drawLogoImg(g, x + 6, y + 4, 32, fa(0xFFFFFF, 255));
        text(g, "Clutch", x + 44, y + 9, 0xFFFFFF);
        textDim(g, "Deine Kämpfe, erklärt.", x + 44, y + 21);
        String tag = all.isEmpty() ? "Kämpfe gegen einen Spieler, um zu starten" : s.fights + " Kämpfe analysiert";
        textDim(g, tag, x + w - tw(tag) - 10, y + 16);

        // stat row
        int ry = y + 46;
        int bw = (w - 20) / 5;
        boolean none = s.fights == 0;
        String[][] q = {
                {"Siegrate", none ? "-" : (int) Math.round(s.winRate() * 100 * p * cp) + "%"},
                {"K/D", none ? "-" : String.format(Locale.ROOT, "%.1f", s.kd())},
                {"Ø Dauer", none ? "-" : DuelRecord.clock((int) s.avgTicks)},
                {"Trefferquote", none ? "-" : (int) Math.round(s.hitRate * 100) + "%"},
                {"Siegesserie", none ? "-" : String.valueOf(s.curStreak)},
        };
        for (int i = 0; i < 5; i++) {
            int bx = x + i * (bw + 5);
            box(g, bx, ry, bw, 36, 20);
            textDim(g, q[i][0], bx + 6, ry + 5);
            int sc = STAT_COL[i] == 0 ? accent() : STAT_COL[i];
            text(g, q[i][1], bx + 6, ry + 20, sc);
            g.fill(bx + 5, ry + 1, bx + bw - 5, ry + 2, fa(sc, 170));
        }

        // section cards
        int gy = ry + 42;
        int gw = (w - 10) / 3;
        int ng = Store.cfg.goals.size();
        String[][] info = {
                {"Trends", none ? "Noch keine Daten" : "Letzte " + Math.min(20, all.size()) + " Duelle"},
                {"Alle Duelle", all.size() + " aufgezeichnet"},
                {"Pro Modus", bestModeText()},
                {"Schwächen", "Wo du Kämpfe verlierst"},
                {"Ziele", ng == 0 ? "Setze dein erstes Ziel" : ng + (ng == 1 ? " Ziel gesetzt" : " Ziele gesetzt")},
                {"Optionen", "Design: " + theme().label},
        };
        int[] target = {1, 2, 3, 5, 8, 9};
        for (int i = 0; i < 6; i++) {
            int cx2 = x + (i % 3) * (gw + 5), cy2 = gy + (i / 3) * 49;
            final int tg = target[i];
            box(g, cx2, cy2, gw, 44, 20);
            int tc = ICON_COL[target[i]];
            rfill(g, cx2 + 6, cy2 + 6, 32, 32, 5, fa(tc, 45));
            rline(g, cx2 + 6, cy2 + 6, 32, 32, 5, fa(tc, 130));
            Icons.drawSec(g, target[i], cx2 + 10, cy2 + 10, 3, fa(tc, 255));
            float hv = hover(cx2, cy2, gw, 44);
            if (hv > 0.02f) g.fill(cx2, cy2, cx2 + gw, cy2 + 44, fa(accent(), (int) (hv * 35)));
            text(g, info[i][0], cx2 + 46, cy2 + 11, 0xFFFFFF);
            textDim(g, fit(info[i][1], gw - 62), cx2 + 46, cy2 + 24);
            textDim(g, ">", cx2 + gw - 10, cy2 + 18);
            hit(cx2, cy2, gw, 44, () -> go(tg));
        }

        // last duel
        int ly = gy + 100;
        box(g, x, ly, w, 28, 24);
        if (all.isEmpty()) {
            Icons.drawLogoImg(g, x + 6, ly + 4, 20, fa(0xFFFFFF, 210));
            textDim(g, "Noch kein Duell. Dein letztes Duell erscheint hier.", x + 32, ly + 10);
            return;
        }
        final DuelRecord last = all.get(0);
        Icons.draw(g, last.modeEnum(), x + 6, ly + 2, 2, fa(last.modeEnum().rgb, 255));
        text(g, last.won() ? "Sieg" : "Niederlage", x + 36, ly + 5, last.won() ? 0x6fe3a0 : 0xff7b7b);
        textDim(g, "Letztes Duell: " + last.opponent + "  " + last.duration(), x + 36, ly + 16);
        String key = "Nochmal öffnen (" + DuelAnalyzerClient.lastKey.getTranslatedKeyMessage().getString() + ")";
        chip(g, key, x + w - tw(key) - 16, ly + 7, tw(key) + 10, false, () -> open(last));
        hit(x, ly, w - tw(key) - 20, 28, () -> open(last));
    }

    private void trends(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        List<DuelRecord> l = Stats.last(Store.duels, 20);
        if (l.isEmpty()) {
            empty(g, x, y, "Dein Trefferquoten-Diagramm erscheint nach deinem ersten Duell.");
            return;
        }
        textDim(g, "Trefferquote deiner letzten " + l.size() + " Duelle (grün = Sieg, rot = Niederlage)", x, y);
        int bh = Math.max(40, Math.min(100, h - 80));
        int bw = Math.max(6, Math.min(22, (w - 4) / l.size() - 3));
        g.fill(x, y + 14 + bh, x + w, y + 15 + bh, fa(0xFFFFFF, 60));
        double best = 0;
        for (int i = 0; i < l.size(); i++) {
            DuelRecord d = l.get(l.size() - 1 - i);
            best = Math.max(best, d.hitRate());
            int hh = (int) (bh * d.hitRate() * p * cp);
            int bx = x + i * (bw + 3);
            int col = d.won() ? 0x6fe3a0 : 0xff7b7b;
            g.fill(bx, y + 14 + bh - hh, bx + bw, y + 14 + bh, fa(col, 220));
            final DuelRecord dd = d;
            hit(bx, y + 14, bw, bh, () -> open(dd));
        }
        Stats st = Stats.of(l);
        int sy = y + 14 + bh + 12;
        String[][] q = {
                {"Siege (letzte " + l.size() + ")", st.wins + " / " + st.fights},
                {"Ø Trefferquote", (int) Math.round(st.hitRate * 100) + "%"},
                {"Beste Trefferquote", (int) Math.round(best * 100) + "%"},
        };
        int qw = (w - 10) / 3;
        for (int i = 0; i < 3; i++) {
            int bx = x + i * (qw + 5);
            box(g, bx, sy, qw, 30, 20);
            textDim(g, q[i][0], bx + 6, sy + 4);
            text(g, q[i][1], bx + 6, sy + 16, 0xFFFFFF);
        }
    }

    private void allDuels(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        List<DuelRecord> l = Store.duels;
        if (l.isEmpty()) {
            empty(g, x, y, "Noch keine Duelle aufgezeichnet.");
            return;
        }
        int total = l.size() * 34;
        scroll = Math.min(scroll, Math.max(0, total - h));
        setClip(g, x, y, w, h);
        int yy = y - scroll;
        for (DuelRecord d : l) {
            final DuelRecord dd = d;
            box(g, x, yy, w, 30, 20);
            int col = d.won() ? 0x6fe3a0 : d.lost() ? 0xff7b7b : 0xffd36a;
            strip(g, x, yy, 30, fa(col, 255));
            Icons.draw(g, d.modeEnum(), x + 7, yy + 3, 2, fa(d.modeEnum().rgb, 255));
            text(g, fit(d.opponent, 110), x + 38, yy + 5, 0xFFFFFF);
            textDim(g, d.modeEnum().label + (d.modeConfirmed ? "" : " (?)") + "  |  " + d.duration(), x + 38, yy + 17);
            String r = d.won() ? "SIEG" : "NIEDERLAGE";
            text(g, r, x + w - tw(r) - 8, yy + 11, col);
            hit(x, yy, w, 30, () -> open(dd));
            yy += 34;
        }
        endClip(g);
    }

    private void byMode(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        if (detail != null) {
            modeDetail(g, x, y, w, h);
            return;
        }
        String[] names = {"Siegrate", "Kämpfe", "A-Z"};
        int cx = x;
        textDim(g, "Sortieren:", cx, y + 3);
        cx += tw("Sortieren:") + 6;
        for (int i = 0; i < 3; i++) {
            final int idx = i;
            int cw = tw(names[i]) + 12;
            chip(g, names[i], cx, y, cw, sort == i, () -> { sort = idx; touch(); });
            cx += cw + 4;
        }
        List<Mode> modes = new ArrayList<>(List.of(Mode.values()));
        Map<Mode, Stats> st = new HashMap<>();
        for (Mode m : modes) st.put(m, Stats.of(Store.forMode(m)));
        modes.sort(switch (sort) {
            case 0 -> Comparator.comparingDouble((Mode m) -> st.get(m).winRate()).reversed();
            case 1 -> Comparator.comparingInt((Mode m) -> st.get(m).fights).reversed();
            default -> Comparator.comparing((Mode m) -> m.label);
        });
        int ly = y + 20, lh = h - 20;
        int total = modes.size() * 34;
        scroll = Math.min(scroll, Math.max(0, total - lh));
        setClip(g, x, ly, w, lh);
        int yy = ly - scroll;
        for (Mode m : modes) {
            final Mode mm = m;
            Stats s = st.get(m);
            box(g, x, yy, w, 30, 20);
            Icons.draw(g, m, x + 7, yy + 3, 2, fa(m.rgb, 255));
            text(g, m.label, x + 38, yy + 5, m.rgb);
            textDim(g, s.fights == 0 ? "Noch keine Kämpfe" : s.wins + " S " + s.losses + " N  |  Trefferquote " + (int) Math.round(s.hitRate * 100) + "%", x + 38, yy + 17);
            if (s.fights > 0) {
                String wr = (int) Math.round(s.winRate() * 100) + "%";
                text(g, wr, x + w - tw(wr) - 8, yy + 11, 0xFFFFFF);
                bar(g, x + w - 100, yy + 22, 60, 3, s.winRate(), m.rgb);
            }
            hit(x, yy, w, 30, () -> { detail = mm; scroll = 0; touch(); });
            yy += 34;
        }
        endClip(g);
    }

    private void modeDetail(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        Mode m = detail;
        chip(g, "Zurück", x, y, 50, false, () -> { detail = null; scroll = 0; touch(); });
        Icons.draw(g, m, x + 48, y - 5, 2, fa(m.rgb, 255));
        text(g, m.label, x + 76, y + 3, m.rgb);
        Stats s = Stats.of(Store.forMode(m));
        int yy = y + 22;
        if (s.fights == 0) {
            empty(g, x, yy, "Noch keine bestätigten Kämpfe in diesem Modus.");
        } else {
            String[][] q = {
                    {"Siegrate", (int) Math.round(s.winRate() * 100) + "%"},
                    {"Kämpfe", String.valueOf(s.fights)},
                    {"Trefferquote", (int) Math.round(s.hitRate * 100) + "%"},
                    {"Beste Combo", String.valueOf(s.bestCombo)},
            };
            int qw = (w - 15) / 4;
            for (int i = 0; i < 4; i++) {
                int bx = x + i * (qw + 5);
                box(g, bx, yy, qw, 30, 22);
                textDim(g, q[i][0], bx + 6, yy + 4);
                text(g, q[i][1], bx + 6, yy + 16, 0xFFFFFF);
            }
            yy += 36;
        }
        card(g, x, yy, w, "Schwäche: " + m.weak, m.tip, m.rgb);
        yy += 40;
        int bx = x;
        String[] tabs = {"Schwächen", "Spielstil", "Rekorde", "Ziele"};
        for (int i = 0; i < 4; i++) {
            final int target = 5 + i;
            int cw = tw(tabs[i]) + 12;
            chip(g, tabs[i] + " >", bx, yy, cw + 10, false, () -> { modeSel = m; go(target); });
            bx += cw + 14;
        }
    }

    private void opponents(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        Map<String, int[]> map = new HashMap<>();
        for (DuelRecord d : Store.duels) {
            int[] a = map.computeIfAbsent(d.opponent, k -> new int[3]);
            if (d.won()) a[0]++; else if (d.lost()) a[1]++; else a[2]++;
        }
        if (map.isEmpty()) {
            empty(g, x, y, "Noch keine Gegner.");
            return;
        }
        List<Map.Entry<String, int[]>> l = new ArrayList<>(map.entrySet());
        l.sort((a, b) -> Integer.compare(b.getValue()[0] + b.getValue()[1] + b.getValue()[2], a.getValue()[0] + a.getValue()[1] + a.getValue()[2]));
        List<String[]> items = new ArrayList<>();
        for (var e : l) {
            int[] a = e.getValue();
            items.add(new String[]{e.getKey(), a[0] + " S " + a[1] + " N " + (a[2] > 0 ? a[2] + " U" : "") + " (" + (a[0] + a[1] + a[2]) + " Kämpfe)"});
        }
        cards(g, items, x, y, w, h, accent(), "Noch keine Gegner.");
    }

    private void weaknesses(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        Stats s = Stats.of(Stats.last(Store.forMode(modeSel), 20));
        List<String[]> l = new ArrayList<>();
        if (s.fights >= 1) {
            if (s.weakRate > 0.2) l.add(new String[]{"Schlagen vor dem Cooldown", (int) Math.round(s.weakRate * 100) + "% deiner Treffer waren schwache Schläge."});
            if (s.hitRate < 0.45) l.add(new String[]{"Niedrige Trefferquote", "Nur " + (int) Math.round(s.hitRate * 100) + "% deiner Schläge treffen. Geh erst näher ran."});
            if (s.avgGapHp >= 0 && s.avgGapHp < 5) l.add(new String[]{"Späte Gapples", String.format(Locale.ROOT, "Du isst im Schnitt bei %.1f HP. Ziel: etwa 8 HP.", s.avgGapHp)});
            if (s.avgPearlDist > 10) l.add(new String[]{"Späte Perlen", String.format(Locale.ROOT, "Du wirfst im Schnitt bei %.0f Blöcken. Wirf früher.", s.avgPearlDist)});
            if (s.fights > 0 && s.blocked / (double) s.fights >= 2) l.add(new String[]{"Schläge in den Schild", "Viele deiner Treffer werden geblockt. Erst Axt, oder den Schild ködern."});
            if (s.sprintRate < 0.4 && s.hitRate > 0) l.add(new String[]{"Wenige Sprint-Treffer", (int) Math.round(s.sprintRate * 100) + "% der Treffer waren Sprint-Treffer."});
            if (s.critRate < 0.15 && s.hitRate > 0) l.add(new String[]{"Seltene Crits", (int) Math.round(s.critRate * 100) + "% Crit-Quote. Spring im Moment des Schlags."});
            if (s.avgDmg > 14) l.add(new String[]{"Zu viel Schaden kassiert", String.format(Locale.ROOT, "%.0f Schaden pro Kampf im Schnitt.", s.avgDmg)});
            if (s.avgStart > 8) l.add(new String[]{"Zu weit weg gestartet", String.format(Locale.ROOT, "Ø Startabstand %.1f Blöcke.", s.avgStart)});
            if (s.avgStart > 0 && s.avgStart < 2.5) l.add(new String[]{"Zu nah gestartet", String.format(Locale.ROOT, "Ø Startabstand %.1f Blöcke.", s.avgStart)});
        }
        if (modeSel != null) l.add(new String[]{modeSel.weak, modeSel.tip});
        previewList = WEAK_PREVIEW;
        cards(g, l, x, y, w, h, 0xff9a8a, "Spiele ein paar Kämpfe, dann erscheinen hier deine Schwächen.");
    }

    private void habits(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        Stats s = Stats.of(Stats.last(Store.forMode(modeSel), 20));
        List<String[]> l = new ArrayList<>();
        if (s.fights >= 1) {
            l.add(new String[]{"Sprint-Treffer", (int) Math.round(s.sprintRate * 100) + "% deiner Treffer sind Sprint-Treffer."});
            l.add(new String[]{"Crits", (int) Math.round(s.critRate * 100) + "% deiner Treffer sind Crits."});
            l.add(new String[]{"Perlen pro Kampf", String.format(Locale.ROOT, "%.1f im Schnitt.", s.avgPearls)});
            l.add(new String[]{"Gapples pro Kampf", String.format(Locale.ROOT, "%.1f im Schnitt.", s.avgGaps)});
            l.add(new String[]{"Tränke pro Kampf", String.format(Locale.ROOT, "%.1f im Schnitt.", s.avgPots)});
            l.add(new String[]{"Startabstand", String.format(Locale.ROOT, "%.1f Blöcke im Schnitt.", s.avgStart)});
            l.add(new String[]{"Kampfdauer", DuelRecord.clock((int) s.avgTicks) + " im Schnitt."});
            l.add(new String[]{"Schild-Blocks gegen dich", s.blocked + " Treffer insgesamt geblockt."});
        }
        previewList = HABIT_PREVIEW;
        cards(g, l, x, y, w, h, accent(), "Spiele ein paar Kämpfe, dann erscheint hier dein Spielstil.");
    }

    private void records(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        Stats s = Stats.of(Store.forMode(modeSel));
        List<String[]> l = new ArrayList<>();
        if (s.fights >= 1) {
            l.add(new String[]{"Beste Combo", s.bestCombo + " Treffer in Folge"});
            l.add(new String[]{"Längste Siegesserie", String.valueOf(s.bestStreak)});
            l.add(new String[]{"Meiste Treffer in einem Duell", String.valueOf(s.mostHits)});
            if (s.fastestWinTicks > 0) l.add(new String[]{"Schnellster Sieg", DuelRecord.clock(s.fastestWinTicks)});
        }
        previewList = REC_PREVIEW;
        cards(g, l, x, y, w, h, 0xffd36a, "Deine Rekorde erscheinen nach deinen ersten Kämpfen.");
    }

    private int gMetric = 0;
    private double gTarget = 55;
    private static final String[] G_NAMES = {"Trefferquote %", "Siegrate %", "Siegesserie", "Beste Combo", "Siege"};
    private static final double[] G_DEF = {55, 55, 5, 5, 10};

    private double goalValue(int metric, String modeKey) {
        Mode m = modeKey.isEmpty() ? null : Mode.byName(modeKey);
        List<DuelRecord> l = Store.forMode(m);
        Stats a = Stats.of(l);
        Stats r = Stats.of(Stats.last(l, 20));
        return switch (metric) {
            case 0 -> r.hitRate * 100;
            case 1 -> r.winRate() * 100;
            case 2 -> a.bestStreak;
            case 3 -> a.bestCombo;
            default -> a.wins;
        };
    }

    private void goals(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        final String key = modeSel == null ? "" : modeSel.name();
        final boolean pct = gMetric < 2;
        final double max = pct ? 100 : 999;
        text(g, "Neues Ziel:", x, y + 3, 0xFFFFFF);
        int cx = x + tw("Neues Ziel:") + 6;
        int mw = tw(G_NAMES[gMetric]) + 14;
        chip(g, G_NAMES[gMetric], cx, y, mw, true, () -> { gMetric = (gMetric + 1) % G_NAMES.length; gTarget = G_DEF[gMetric]; });
        cx += mw + 6;
        chip(g, "-5", cx, y, 20, false, () -> gTarget = Math.max(1, gTarget - 5));
        cx += 23;
        chip(g, "-", cx, y, 16, false, () -> gTarget = Math.max(1, gTarget - 1));
        cx += 19;
        String tv = String.format(Locale.ROOT, "%.0f", gTarget) + (pct ? "%" : "");
        int tvw = Math.max(34, tw(tv) + 10);
        box(g, cx, y, tvw, 14, 22);
        textCenter(g, tv, cx + tvw / 2, y + 3, 0xFFFFFF);
        cx += tvw + 3;
        chip(g, "+", cx, y, 16, false, () -> gTarget = Math.min(max, gTarget + 1));
        cx += 19;
        chip(g, "+5", cx, y, 20, false, () -> gTarget = Math.min(max, gTarget + 5));
        cx += 26;
        chip(g, "Ziel hinzufügen", cx, y, tw("Ziel hinzufügen") + 14, true, () -> {
            Store.Goal gl = new Store.Goal();
            gl.metric = gMetric;
            gl.target = gTarget;
            gl.mode = key;
            Store.cfg.goals.add(gl);
            Store.saveCfg();
        });

        List<Store.Goal> mine = new ArrayList<>();
        for (Store.Goal gl : Store.cfg.goals) if (gl.mode.equals(key)) mine.add(gl);
        int ly = y + 22, lh = h - 22;
        if (mine.isEmpty()) {
            empty(g, x, ly, "Noch keine Ziele. Wähle oben einen Wert und ein Ziel, oder tippe auf ein Schnellziel.");
            textDim(g, "Schnellziele", x, ly + 50);
            int qx = x;
            double[][] presets = {{0, 55}, {1, 60}, {2, 5}, {3, 7}};
            for (double[] pr : presets) {
                final int pm = (int) pr[0];
                final double pt = pr[1];
                String lab = G_NAMES[pm] + " " + String.format(Locale.ROOT, "%.0f", pt);
                int cw2 = tw(lab) + 14;
                chip(g, lab, qx, ly + 62, cw2, false, () -> {
                    Store.Goal ng = new Store.Goal();
                    ng.metric = pm;
                    ng.target = pt;
                    ng.mode = key;
                    Store.cfg.goals.add(ng);
                    Store.saveCfg();
                });
                qx += cw2 + 5;
            }
            return;
        }
        int total = mine.size() * 40;
        scroll = Math.min(scroll, Math.max(0, total - lh));
        setClip(g, x, ly, w, lh);
        int by = ly - scroll;
        for (Store.Goal gl : mine) {
            double v = goalValue(gl.metric, gl.mode);
            boolean pg = gl.metric < 2;
            boolean done = v >= gl.target;
            String tgt = String.format(Locale.ROOT, "%.0f", gl.target) + (pg ? "%" : "");
            String cur = String.format(Locale.ROOT, "%.0f", v) + (pg ? "%" : "");
            box(g, x, by, w, 36, 20);
            strip(g, x, by, 36, fa(done ? 0x6fe3a0 : accent(), 255));
            text(g, G_NAMES[gl.metric] + ": erreiche " + tgt, x + 8, by + 5, done ? 0x6fe3a0 : 0xFFFFFF);
            String st = cur + " / " + tgt + (done ? "  Geschafft!" : "");
            textDim(g, st, x + w - tw(st) - 30, by + 5);
            bar(g, x + 8, by + 22, w - 16, 5, v / Math.max(1, gl.target), done ? 0x6fe3a0 : accent());
            chip(g, "x", x + w - 22, by + 17, 14, false, () -> { Store.cfg.goals.remove(gl); Store.saveCfg(); });
            by += 40;
        }
        endClip(g);
    }

    private void settings(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        Store.Cfg c = Store.cfg;
        text(g, "Design", x, y, 0xFFFFFF);
        int cx = x;
        for (int i = 0; i < Theme.values().length; i++) {
            final int idx = i;
            Theme t = Theme.of(i);
            int cw = tw(t.label) + 14;
            chip(g, t.label, cx, y + 12, cw, c.theme == i, () -> { c.theme = idx; Store.saveCfg(); });
            cx += cw + 4;
        }
        int yy = y + 36;
        text(g, "Fenster-Deckkraft: " + c.opacity + "%", x, yy, 0xFFFFFF);
        int bw = Math.min(200, w - 10);
        bar(g, x, yy + 14, bw, 8, c.opacity / 100.0, accent());
        hit(x, yy + 10, bw, 16, () -> {
            c.opacity = (int) Math.max(20, Math.min(100, (clickX - x) * 100.0 / bw));
            Store.saveCfg();
        });
        yy += 34;
        text(g, "Animationen", x, yy, 0xFFFFFF);
        chip(g, "Voll", x, yy + 12, 40, c.anims, () -> { c.anims = true; Store.saveCfg(); });
        chip(g, "Aus", x + 44, yy + 12, 40, !c.anims, () -> { c.anims = false; Store.saveCfg(); });
        yy += 36;
        text(g, "Menü-Taste", x, yy, 0xFFFFFF);
        textDim(g, DuelAnalyzerClient.menuKey.getTranslatedKeyMessage().getString() + "  (ändern unter Optionen, Steuerung, Tastenbelegung)", x, yy + 12);
        yy += 30;
        text(g, "Mod aktiv", x, yy, 0xFFFFFF);
        chip(g, "An", x, yy + 12, 40, c.enabled, () -> { c.enabled = true; Store.saveCfg(); });
        chip(g, "Aus", x + 44, yy + 12, 40, !c.enabled, () -> { c.enabled = false; Store.saveCfg(); });
        textDim(g, "Aus = keine Aufnahme und keine Fenster (gut für SMP).", x + 92, yy + 15);
        yy += 30;
        text(g, "Tipp-Modus", x, yy, 0xFFFFFF);
        chip(g, "Regeln", x, yy + 12, 80, true, () -> { });
        textDim(g, "Ein KI-Modus kommt vielleicht später als Option.", x + 86, yy + 15);
    }

    private void information(GuiGraphicsExtractor g, int x, int y, int w, int h) {
        String[][] items = {
                {"Über", "Clutch v0.1.20. Eine Client-Mod, die deine PvP-Duelle aufzeichnet und dir erklärt."},
                {"So funktioniert's", "1) Kämpfe gegen einen Spieler. 2) Die Mod zeichnet Treffer, Schaden und Items still auf. 3) Nach dem Kampf öffnet sich die Analyse."},
                {"Tasten", "K öffnet das Menü, L zeigt die letzte Duell-Analyse, O schaltet die Live-Anzeige um, H schaltet die ganze Mod an oder aus. Ändere sie unter Optionen, Steuerung, Tastenbelegung."},
                {"Neu", "v0.1.20: Alles auf Deutsch, Analyse erscheint zuverlässiger und auf jedem Server (Tod-Meldungen, Wartezeit nach Weltwechsel). v0.1.19:  Analyse erscheint zuverlässiger und auf jedem Server, neue Modus-Icons mit Licht und Schatten, Lizenzschlüssel, Modi Netherite Pot, Diamond Pot und Diamond SMP entfernt. v0.1.18: neues Schwert-Icon. v0.1.17: Speer-Modus entfernt. v0.1.16: Logo ohne dunklen Hintergrund. v0.1.15: größere, klarere Icons. v0.1.14: das echte Clutch-Logo im Menü und als Mod-Icon. v0.1.13: neues Aussehen mit Icons, runden Karten und Farben. v0.1.12: volle Bereiche mit Beispielen und Schnellzielen. v0.1.11: sanfte Animationen im Menü. v0.1.10: kleines Logo neben dem Titel. v0.1.9: die Mod heißt jetzt Clutch. v0.1.8: bessere Modus-Erkennung. v0.1.7: Taste H zum Ein- und Ausschalten. v0.1.6: Anzeige zeigt Crits statt Schläge. v0.1.5: L und O zeigen eine Meldung. v0.1.4: neue Tipps (Niederlagenserie, Revanche, Sitzung). v0.1.3: Ergebnis nur bei einem echten Tod. v0.1.2: Tode zählen immer als Niederlage. v0.1.1: Modi aus dem Inventar erkannt, nur Sieg oder Niederlage, eigene Ziele, durchsichtiges Menü. v0.1.0: erste Vorschau."},
        };
        int total = items.length * 50;
        scroll = Math.min(scroll, Math.max(0, total - h));
        setClip(g, x, y, w, h);
        int yy = y - scroll;
        for (String[] it : items) {
            box(g, x, yy, w, 46, 20);
            text(g, it[0], x + 8, yy + 5, accent());
            wrapDim(g, it[1], x + 8, yy + 18, w - 16, 2);
            yy += 50;
        }
        endClip(g);
    }

    private void wrapDim(GuiGraphicsExtractor g, String s, int x, int y, int maxW, int maxLines) {
        String rest = s;
        for (int line = 0; line < maxLines && !rest.isEmpty(); line++) {
            int cut = rest.length();
            while (cut > 1 && tw(rest.substring(0, cut)) > maxW) cut--;
            if (cut < rest.length()) {
                int sp = rest.lastIndexOf(' ', cut);
                if (sp > 0) cut = sp;
            }
            textDim(g, rest.substring(0, cut).trim(), x, y + line * 11);
            rest = rest.substring(cut).trim();
        }
    }
}
