package dev.duelanalyzer;

import dev.duelanalyzer.ui.AnalysisScreen;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseItemCallback;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

import java.util.Locale;

/** Stille Aufnahme von Duellen. Startet beim ersten Treffer gegen einen Spieler und endet bei einem Tod, Kill oder einer Server-Meldung. */
public final class Recorder {
    private static DuelRecord cur;
    private static Player opp;
    private static Player tracked, lastNear;
    private static int lastNearTick;
    private static float prevHp = 20f;
    private static boolean deathHandled;
    private static ModeDetector.Guess lastGood;
    private static int tick, startTick, lastCombat, combo, readyTick;
    private static int lastPearl = -99, lastGap = -99, lastPot = -99;
    private static float lastHp = 20f, oppHp = 20f;
    private static boolean prevSwing;
    private static ModeDetector.Guess startGuess;
    public static DuelRecord pending;
    private static String msgResult;
    private static int limboUntil;

    public static void init() {
        AttackEntityCallback.EVENT.register((player, level, hand, entity, hit) -> {
            Minecraft mc = Minecraft.getInstance();
            if (player == mc.player && entity instanceof Player target && target != mc.player) onAttack(mc, target);
            return InteractionResult.PASS;
        });
        UseItemCallback.EVENT.register((player, level, hand) -> {
            Minecraft mc = Minecraft.getInstance();
            if (player == mc.player) onUse(player, player.getItemInHand(hand));
            return InteractionResult.PASS;
        });
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> onMessage(message));
    }

    public static boolean inDuel() { return cur != null; }

    private static final String[] KILL_WORDS = {"killed", "slain", "slew", "murdered", "eliminated", "defeated", "shot", "blown up",
            "getötet", "erschlagen", "besiegt", "eliminiert", "erschossen", "ausgeschaltet"};
    private static final String[] DIED_WORDS = {" died", "has died", " is dead", "starb", "ist gestorben", "was eliminated", "wurde eliminiert"};
    private static final String[] WIN_WORDS = {"you won", "you win", "victory", "du hast gewonnen", "du gewinnst"};
    private static final String[] LOSE_WORDS = {"you lost", "you died", "defeat", "du hast verloren", "niederlage", "du bist gestorben"};

    private static boolean any(String low, String[] words) {
        for (String w : words) if (low.contains(w)) return true;
        return false;
    }

    private static String argText(Object o) {
        return o instanceof Component c ? c.getString() : String.valueOf(o);
    }

    /** Server messages tell us who won on every server, even when health values are hidden or the world changes. */
    private static void onMessage(Component message) {
        String s = message.getString();
        if (ModeDetector.fromText(s) != null) ModeDetector.lastChatClue = s;
        Minecraft mc = Minecraft.getInstance();
        if (cur == null || opp == null || mc.player == null || !Store.cfg.enabled) return;
        String me = mc.player.getName().getString(), op = opp.getName().getString();
        String res = null;
        if (message.getContents() instanceof TranslatableContents tc && tc.getKey().startsWith("death.") && tc.getArgs().length > 0) {
            String victim = argText(tc.getArgs()[0]);
            if (victim.equalsIgnoreCase(op)) res = "WIN";
            else if (victim.equalsIgnoreCase(me)) res = "LOSE";
        } else if (tick - lastCombat < 100) {
            String low = s.toLowerCase(Locale.ROOT);
            int im = low.indexOf(me.toLowerCase(Locale.ROOT)), io = low.indexOf(op.toLowerCase(Locale.ROOT));
            boolean hasMe = im >= 0, hasOp = io >= 0;
            if (hasMe && hasOp && any(low, KILL_WORDS)) {
                boolean passive = low.contains(" was ") || low.contains(" wurde ");
                boolean opIsVictim = passive ? io < im : io > im;
                res = opIsVictim ? "WIN" : "LOSE";
            } else if (hasOp && !hasMe && any(low, DIED_WORDS)) {
                res = "WIN";
            } else if (hasMe && !hasOp && any(low, DIED_WORDS)) {
                res = "LOSE";
            } else if (!hasMe && !hasOp) {
                if (any(low, WIN_WORDS)) res = "WIN";
                else if (any(low, LOSE_WORDS)) res = "LOSE";
            }
        }
        if (res != null) msgResult = res;
    }

    private static void drop() {
        cur = null;
        opp = null;
        limboUntil = 0;
        msgResult = null;
    }

    private static void log(String s) {
        if (cur != null) cur.events.add(new DuelRecord.Ev(tick - startTick, s));
    }

    private static void start(Minecraft mc, Player target) {
        cur = new DuelRecord();
        cur.time = System.currentTimeMillis();
        cur.id = String.valueOf(cur.time);
        cur.opponent = target.getName().getString();
        cur.server = ModeDetector.serverKey(mc);
        cur.startDist = mc.player.distanceTo(target);
        opp = target;
        tracked = mc.player;
        startTick = tick;
        lastCombat = tick;
        combo = 0;
        lastHp = mc.player.getHealth();
        oppHp = target.getHealth();
        boolean dead = mc.player.getHealth() <= 0 || DuelAnalyzerClient.isScreen(mc, "DeathScreen");
        startGuess = dead && lastGood != null ? lastGood : ModeDetector.detect(mc, mc.player);
        limboUntil = 0;
        msgResult = null;
        log("Kampf gestartet");
    }

    private static void onAttack(Minecraft mc, Player target) {
        if (!Store.cfg.enabled) return;
        if (cur == null) start(mc, target);
        if (target != opp) return;
        Player me = mc.player;
        cur.hits++;
        lastCombat = tick;
        combo++;
        if (combo > cur.bestCombo) cur.bestCombo = combo;
        if (combo == 4 || combo == 6 || combo == 8) log(combo + "-Treffer-Combo");
        if (me.getAttackStrengthScale(0.5f) < 0.85f) cur.weakHits++;
        Vec3 v = me.getDeltaMovement();
        if (v.y < 0 && !me.onGround()) cur.critHits++;
        if (me.isSprinting()) cur.sprintHits++;
        if (target.isBlocking()) {
            cur.blockedByOpp++;
            combo = 0;
            log("Treffer vom Schild geblockt");
        }
    }

    private static void onUse(Player p, ItemStack st) {
        if (cur == null || st.isEmpty()) return;
        String n = ModeDetector.id(st);
        if (n.equals("ender_pearl") && tick - lastPearl > 15) {
            lastPearl = tick;
            cur.pearls++;
            double dist = opp == null ? 0 : p.distanceTo(opp);
            cur.pearlDistSum += dist;
            log(String.format("Perle geworfen (%.0f Blöcke entfernt)", dist));
        } else if ((n.equals("golden_apple") || n.equals("enchanted_golden_apple")) && tick - lastGap > 20) {
            lastGap = tick;
            cur.gapples++;
            cur.gappleHp.add(p.getHealth());
            log(String.format("Gapple bei %.1f HP", p.getHealth()));
        } else if (n.contains("potion") && tick - lastPot > 8) {
            lastPot = tick;
            cur.potions++;
            log("Trank benutzt");
        }
    }

    public static void tick(Minecraft mc) {
        tick++;
        if (!Store.cfg.enabled) { // mod switched off: record nothing, show nothing
            drop();
            pending = null;
            return;
        }
        Player me = mc.player;
        if (me == null) {
            cur = null;
            return;
        }
        if (pending != null && tick >= readyTick && me.getHealth() > 0) {
            // show the analysis when no screen is open. A server menu must not block it forever: after 5 seconds it opens over it.
            boolean free = DuelAnalyzerClient.screen(mc) == null;
            boolean forced = tick - readyTick > 100 && !(DuelAnalyzerClient.isScreen(mc, "DeathScreen"))
                    && !(DuelAnalyzerClient.isScreen(mc, "ChatScreen")) && !(DuelAnalyzerClient.isScreen(mc, "PauseScreen"));
            if (free || forced) {
                DuelRecord d = pending;
                pending = null;
                DuelAnalyzerClient.openScreen(mc, new AnalysisScreen(d, null));
            }
        }
        float hpNow = me.getHealth();
        if (hpNow > 0 && !(DuelAnalyzerClient.isScreen(mc, "DeathScreen")) && tick % 20 == 0) {
            lastGood = ModeDetector.detect(mc, me); // remember the gear while we still have it
        }
        boolean dead = hpNow <= 0 || DuelAnalyzerClient.isScreen(mc, "DeathScreen");
        if (!dead) deathHandled = false;
        if (mc.level != null) {
            Player near = nearestPlayer(mc, me, 10);
            if (near != null) {
                lastNear = near;
                lastNearTick = tick;
            }
            if (cur == null) {
                if (hpNow < prevHp && near != null) {
                    // an opponent hit us first: the duel starts now
                    start(mc, near);
                    lastHp = prevHp;
                } else if (dead && !deathHandled && lastNear != null && tick - lastNearTick < 120) {
                    // we died and a player was right next to us: record it as a loss
                    start(mc, lastNear);
                }
            }
        }
        prevHp = hpNow;
        if (cur == null) return;

        if (msgResult != null) { // the server told us how it ended
            String r = msgResult;
            msgResult = null;
            end(mc, r, r.equals("WIN") ? 30 : 40);
            return;
        }

        if (DuelAnalyzerClient.isScreen(mc, "DeathScreen")) {
            end(mc, "LOSE", 40);
            return;
        }
        if (me != tracked) { // world change (arena, lobby, respawn): keep waiting a moment for a result message
            tracked = me;
            lastHp = me.getHealth();
            if (limboUntil == 0) limboUntil = tick + 80;
        }

        float hp = me.getHealth();
        if (hp < lastHp) {
            float lost = lastHp - hp;
            cur.damageTaken += lost;
            combo = 0;
            lastCombat = tick;
            if (lost >= 4f) log(String.format("%.0f Schaden erlitten", lost));
        }
        lastHp = hp;
        cur.lowestHp = Math.min(cur.lowestHp, hp);

        boolean sw = me.swinging;
        if (sw && !prevSwing) cur.swings++;
        prevSwing = sw;

        if (opp != null) oppHp = opp.getHealth() > 0 ? opp.getHealth() : oppHp;

        if (hp <= 0 || me.isDeadOrDying()) {
            end(mc, "LOSE", 40);
        } else if (opp != null && (opp.getHealth() <= 0 || opp.isDeadOrDying())) {
            end(mc, "WIN", 30);
        } else if (opp != null && opp.isRemoved()) {
            if (oppHp <= 6f && tick - lastCombat < 60) {
                end(mc, "WIN", 30);
            } else { // opponent left our view: wait a moment for a result message, then drop the fight
                if (limboUntil == 0) limboUntil = tick + 80;
                if (tick >= limboUntil) drop();
            }
        } else if (tick - lastCombat > 400 && (opp == null || me.distanceTo(opp) > 40)) {
            // fight abandoned (far apart for a long time): no result
            drop();
        } else if (limboUntil != 0 && opp != null && !opp.isRemoved() && tick >= limboUntil) {
            limboUntil = 0;
        }

        if (Store.cfg.overlay && cur != null && tick % 10 == 0) {
            DuelAnalyzerClient.actionbar(mc, String.format("Duell: %d Treffer | %d Crits | %.0f Schaden erlitten",
                    cur.hits, cur.critHits, cur.damageTaken));
        }
    }

    private static Player nearestPlayer(Minecraft mc, Player me, double radius) {
        Player best = null;
        double bd = radius * radius;
        for (Player p : mc.level.players()) {
            if (p == me) continue;
            double d = me.distanceToSqr(p);
            if (d < bd) {
                bd = d;
                best = p;
            }
        }
        return best;
    }

    private static void end(Minecraft mc, String result, int delay) {
        if (DuelAnalyzerClient.isScreen(mc, "DeathScreen") || (mc.player != null && mc.player.getHealth() <= 0)) deathHandled = true;
        DuelRecord d = cur;
        cur = null;
        d.result = result;
        d.ticks = Math.max(1, Math.min(tick, lastCombat + 20) - startTick);
        d.oppEndHp = oppHp;
        boolean deadNow = mc.player == null || mc.player.getHealth() <= 0 || DuelAnalyzerClient.isScreen(mc, "DeathScreen");
        ModeDetector.Guess endGuess = deadNow ? lastGood : ModeDetector.detect(mc, mc.player);
        ModeDetector.Guess g = endGuess != null && endGuess.conf() > startGuess.conf() ? endGuess : startGuess;
        d.mode = g.mode().name();
        d.modeConf = g.conf();
        d.modeConfirmed = true;
        Store.add(d);
        pending = d;
        readyTick = tick + delay;
    }
}
