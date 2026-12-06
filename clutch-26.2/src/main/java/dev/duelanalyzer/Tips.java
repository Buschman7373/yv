package dev.duelanalyzer;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;

/** Offline-Tipps nach festen Regeln. Real numbers from the fight, several wordings per rule, and a no-repeat memory. */
public final class Tips {
    private static final Random RND = new Random();

    private record Cand(String id, int prio, String[] v) {}

    private static String f(String fmt, Object... a) {
        return String.format(Locale.ROOT, fmt, a);
    }

    public static List<String> make(DuelRecord d) {
        List<Cand> c = new ArrayList<>();
        int hits = d.hits, swings = d.swings;
        int pct = (int) Math.round(d.hitRate() * 100);
        int weakPct = hits == 0 ? 0 : (int) Math.round(d.weakHits * 100.0 / hits);
        int sprintPct = hits == 0 ? 0 : (int) Math.round(d.sprintHits * 100.0 / hits);
        int critPct = hits == 0 ? 0 : (int) Math.round(d.critHits * 100.0 / hits);
        int misses = Math.max(0, swings - hits);

        if (d.won()) {
            c.add(new Cand("win_combo", 60, new String[]{
                    f("Starker Kampf! Dein bester Moment war die %d-Treffer-Combo.", d.bestCombo),
                    f("Sauberer Sieg. Deine %d-Treffer-Combo hat entschieden, wiederhole diesen Rhythmus.", d.bestCombo),
                    f("Du hast in %s gewonnen. Behalte dieses Tempo.", d.duration())}));
        }
        if (d.weakHits >= 2) {
            c.add(new Cand("cooldown", 95, new String[]{
                    f("%d von %d Treffern kamen, bevor dein Cooldown voll war. Warte auf die volle Ladung.", d.weakHits, hits),
                    f("%d%% deiner Treffer waren schwache Schläge. Warte, bis die Angriffsleiste voll ist.", weakPct),
                    "Warte auf den vollen Cooldown, ein geladener Treffer macht viel mehr Schaden.",
                    f("Deine schwachen Schläge (%d) kosten dich Schaden. Warte einen Moment und triff härter.", d.weakHits)}));
        }
        if (swings >= 8 && d.hitRate() < 0.42) {
            c.add(new Cand("aim", 90, new String[]{
                    f("Du hast %d von %d Schlägen verfehlt (%d%% Trefferquote). Geh näher ran, bevor du schlägst.", misses, swings, pct),
                    f("Nur %d%% deiner Schläge haben getroffen. Schlage, wenn er in Reichweite ist, nicht früher.", pct),
                    f("%d Fehlschläge sind viel. Strafe in Reichweite und schlage dann einmal.", misses)}));
        }
        for (float hp : d.gappleHp) {
            if (hp <= 4f) {
                c.add(new Cand("gapple_late", 92, new String[]{
                        f("Du hast den Gapple bei %.1f HP gegessen. Iss bei etwa 8 HP, nicht bei %.0f HP.", hp, hp),
                        "Bei so wenig Leben zu essen ist riskant. Starte den Gapple bei etwa 8 HP.",
                        f("Der Gapple bei %.1f HP hätte dich fast den Kampf gekostet. Heile früher und aus sicherer Position.", hp)}));
                break;
            }
        }
        if (d.pearls > 0 && d.pearlDistSum / d.pearls > 10) {
            c.add(new Cand("pearl_late", 80, new String[]{
                    f("Du hast die Perle bei %.0f Blöcken geworfen. Wirf früher, wenn er Abstand gewinnt.", d.pearlDistSum / d.pearls),
                    "Deine Perle kam spät. Nutze sie, sobald die Lücke entsteht, nicht erst wenn sie groß ist."}));
        }
        if (d.blockedByOpp >= 2) {
            c.add(new Cand("shield", 85, new String[]{
                    f("Er hat %d deiner Treffer mit dem Schild geblockt. Warte nach einem Block kurz, dann schlage wieder.", d.blockedByOpp),
                    f("%d Schild-Blocks. Wechsle auf die Axt oder triff, wenn sein Schild unten ist.", d.blockedByOpp),
                    "Schlage nicht weiter in einen erhobenen Schild. Geh zurück, ködere ihn und triff dann."}));
        }
        if (d.damageTaken >= 14f) {
            c.add(new Cand("damage", 88, new String[]{
                    f("Du hast %.0f Schaden kassiert. Strafe seitlich, während du schlägst, steh nicht still.", d.damageTaken),
                    f("%.0f verlorene HP sind viel. Brich nach jedem Austausch die Sichtlinie.", d.damageTaken),
                    "Triff und geh aus der Reichweite, statt Treffer Auge in Auge zu tauschen."}));
        }
        if (hits >= 6 && d.bestCombo <= 2) {
            c.add(new Cand("combo", 70, new String[]{
                    f("Deine längste Combo war %d. Bleib am Gegner, um Treffer zu verketten.", d.bestCombo),
                    "Du hast selten Treffer verkettet. Bleib nach dem ersten Treffer dran und sprinte weiter."}));
        }
        if (hits >= 6 && sprintPct < 40) {
            c.add(new Cand("sprint", 65, new String[]{
                    f("Nur %d%% deiner Treffer waren Sprint-Treffer. Sprinte zwischen den Schlägen weiter.", sprintPct),
                    "Setze deinen Sprint vor jedem Treffer zurück. Sprint-Treffer geben mehr Rückstoß und Kontrolle."}));
        }
        if (hits >= 8 && critPct < 15) {
            c.add(new Cand("crit", 55, new String[]{
                    f("Nur %d%% Crits. Schlage im Fallen nach einem kleinen Sprung für mehr Schaden.", critPct),
                    "Spring ab und zu im Moment des Schlags, ein Crit trifft viel härter."}));
        }
        if (d.startDist > 0 && d.startDist < 2.5) {
            c.add(new Cand("close", 50, new String[]{
                    f("Du hast den Kampf %.1f Blöcke entfernt gestartet. Starte mit mehr Abstand, damit du den ersten Treffer bestimmst.", d.startDist)}));
        } else if (d.startDist > 8) {
            c.add(new Cand("far", 50, new String[]{
                    f("Du hast %.0f Blöcke entfernt begonnen. Schließ die Lücke schneller, damit er nicht das Tempo vorgibt.", d.startDist)}));
        }
        if (d.lost() && d.oppEndHp > 0 && d.oppEndHp <= 4f) {
            c.add(new Cand("close_loss", 86, new String[]{
                    f("Er hatte am Ende nur %.1f HP. Ein weiterer sauberer Treffer hätte gewonnen.", d.oppEndHp),
                    "Das war knapp. Ein schnellerer Nachschlag nach dem letzten Austausch entscheidet solche Kämpfe."}));
        }
        if (d.lost() && d.pearls == 0 && d.ticks > 600) {
            c.add(new Cand("no_pearl", 60, new String[]{
                    "Du hast in einem langen Kampf keine Perle genutzt. Halte eine bereit, um dich zu lösen oder zu fliehen."}));
        }
        // history-based tips: tilt warning, rematch comparison, session summary
        List<DuelRecord> before = new ArrayList<>();
        for (DuelRecord o : Store.duels) if (o.time < d.time) before.add(o);
        if (d.lost()) {
            int streak = 1;
            for (DuelRecord o : before) {
                if (o.lost()) streak++; else break;
            }
            if (streak >= 3) {
                c.add(new Cand("tilt", 97, new String[]{
                        f("Du hast %d Kämpfe in Folge verloren. Mach eine kurze Pause, bevor du weiterspielst.", streak),
                        f("%d Niederlagen in Folge. Trink etwas, atme durch und komm ruhig zurück.", streak),
                        f("Niederlagenserie von %d. Dein nächster Kampf läuft nach 2 Minuten Pause besser.", streak)}));
            }
        }
        for (DuelRecord o : before) {
            if (!o.opponent.equals(d.opponent)) continue;
            int prevPct = (int) Math.round(o.hitRate() * 100);
            if (o.lost() && d.won()) {
                c.add(new Cand("rematch", 84, new String[]{
                        f("Du hast %s diesmal besiegt, nachdem du zuletzt verloren hattest. Behalte, was du geändert hast.", d.opponent),
                        f("Rache gelungen gegen %s. Deine Trefferquote stieg von %d%% auf %d%%.", d.opponent, prevPct, pct)}));
            } else {
                c.add(new Cand("rematch", 84, new String[]{
                        f("Revanche gegen %s: letztes Mal %d%% Trefferquote, jetzt %d%%.", d.opponent, prevPct, pct),
                        f("Letzter Kampf gegen %s: du hast %s. Diesmal war deine Trefferquote %d%% (davor: %d%%).",
                                d.opponent, o.won() ? "gewonnen" : "verloren", pct, prevPct)}));
            }
            break;
        }
        long since = d.time - 3L * 3600_000L;
        int sw = 0, sl = 0;
        for (DuelRecord o : Store.duels) {
            if (o.time >= since && o.time <= d.time) {
                if (o.won()) sw++; else sl++;
            }
        }
        if (sw + sl >= 3) {
            c.add(new Cand("session", 45, new String[]{
                    f("Sitzung bisher: %d S %d N. Achte auf deine Trefferquote, wenn du müde wirst.", sw, sl),
                    f("%d Kämpfe in dieser Sitzung (%d S %d N). Eine kurze Pause hält deine Reaktion scharf.", sw + sl, sw, sl)}));
        }
        c.add(new Cand("mode", 20, new String[]{
                d.modeEnum().label + ": " + d.modeEnum().tip,
                "Fokus für " + d.modeEnum().label + ": " + d.modeEnum().tip}));
        c.add(new Cand("generic", 10, new String[]{
                "Atme kurz durch und sieh dir den Verlauf an, bevor du weiterspielst.",
                "Achte auf seine ersten zwei Treffer. Die meisten wiederholen denselben Start.",
                "Bleib bei wenig HP ruhig. Ein klarer Plan schlägt einen Panikschlag."}));

        List<Cand> sorted = new ArrayList<>(c);
        sorted.sort((a, b) -> Integer.compare(b.prio + RND.nextInt(8), a.prio + RND.nextInt(8)));

        List<String> out = new ArrayList<>();
        List<String> hist = Store.cfg.tipHistory;
        for (Cand cand : sorted) {
            if (out.size() >= 3) break;
            List<Integer> free = new ArrayList<>();
            for (int i = 0; i < cand.v.length; i++) {
                if (!hist.contains(cand.id + "#" + i)) free.add(i);
            }
            if (free.isEmpty()) {
                for (int i = 0; i < cand.v.length; i++) hist.remove(cand.id + "#" + i);
                for (int i = 0; i < cand.v.length; i++) free.add(i);
            }
            int pick = free.get(RND.nextInt(free.size()));
            hist.add(cand.id + "#" + pick);
            out.add(cand.v[pick]);
        }
        while (hist.size() > 400) hist.remove(0);
        Store.saveCfg();
        return out;
    }
}
