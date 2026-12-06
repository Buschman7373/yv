package dev.duelanalyzer;

import com.mojang.blaze3d.platform.InputConstants;
import dev.duelanalyzer.ui.AnalysisScreen;
import dev.duelanalyzer.ui.DashboardScreen;
import dev.duelanalyzer.ui.LicenseScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;

public class DuelAnalyzerClient implements ClientModInitializer {
    /** Opens a screen. 26.1 uses Minecraft.setScreen, 26.2 and newer use Gui.setScreen, so we look up the right one. */
    public static void openScreen(Minecraft mc, net.minecraft.client.gui.screens.Screen screen) {
        try {
            try {
                Minecraft.class.getMethod("setScreen", net.minecraft.client.gui.screens.Screen.class).invoke(mc, screen);
                return;
            } catch (NoSuchMethodException ignored) {
            }
            java.lang.reflect.Field f = Minecraft.class.getDeclaredField("gui");
            f.setAccessible(true);
            Object gui = f.get(mc);
            gui.getClass().getMethod("setScreen", net.minecraft.client.gui.screens.Screen.class).invoke(gui, screen);
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /** Aktueller Bildschirm, ohne feste API-Namen (26.2 hat vieles verschoben). */
    public static Object screen(Minecraft mc) {
        try {
            for (Class<?> k = mc.getClass(); k != null; k = k.getSuperclass()) {
                try {
                    java.lang.reflect.Field f = k.getDeclaredField("screen");
                    f.setAccessible(true);
                    return f.get(mc);
                } catch (NoSuchFieldException ignored) {
                }
            }
            java.lang.reflect.Field g = Minecraft.class.getDeclaredField("gui");
            g.setAccessible(true);
            Object gui = g.get(mc);
            for (Class<?> k = gui.getClass(); k != null; k = k.getSuperclass()) {
                try {
                    java.lang.reflect.Field f = k.getDeclaredField("screen");
                    f.setAccessible(true);
                    return f.get(gui);
                } catch (NoSuchFieldException ignored) {
                }
            }
            for (String n : new String[]{"screen", "getScreen"}) {
                try {
                    return gui.getClass().getMethod(n).invoke(gui);
                } catch (NoSuchMethodException ignored) {
                }
            }
        } catch (Exception ignored) {
        }
        return null;
    }

    public static boolean isScreen(Minecraft mc, String simpleName) {
        Object s = screen(mc);
        return s != null && s.getClass().getSimpleName().equals(simpleName);
    }

    /** Meldung über der Hotbar, ohne feste API-Namen. */
    public static void actionbar(Minecraft mc, String text) {
        try {
            Object p = mc.player;
            if (p == null) return;
            Object comp = net.minecraft.network.chat.Component.literal(text);
            for (java.lang.reflect.Method m : p.getClass().getMethods()) {
                if (m.getName().equals("displayClientMessage") && m.getParameterCount() == 2) {
                    m.invoke(p, comp, true);
                    return;
                }
            }
            for (java.lang.reflect.Method m : p.getClass().getMethods()) {
                String n = m.getName();
                if ((n.equals("sendOverlayMessage") || n.equals("setOverlayMessage")) && m.getParameterCount() == 1) {
                    m.invoke(p, comp);
                    return;
                }
            }
            java.lang.reflect.Field g = Minecraft.class.getDeclaredField("gui");
            g.setAccessible(true);
            Object gui = g.get(mc);
            for (java.lang.reflect.Method m : gui.getClass().getMethods()) {
                if (m.getName().equals("setOverlayMessage") && m.getParameterCount() == 2) {
                    m.invoke(gui, comp, true);
                    return;
                }
            }
            for (java.lang.reflect.Method m : p.getClass().getMethods()) {
                if (m.getName().equals("sendSystemMessage") && m.getParameterCount() == 1) {
                    m.invoke(p, comp);
                    return;
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static void msg(Minecraft mc, String text) {
        actionbar(mc, text);
    }

    public static final String MOD_ID = "duelanalyzer";
    public static KeyMapping menuKey, lastKey, overlayKey, toggleKey;

    @Override
    public void onInitializeClient() {
        Store.init();
        Recorder.init();

        KeyMapping.Category cat = KeyMapping.Category.register(Identifier.fromNamespaceAndPath(MOD_ID, "main"));
        menuKey = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.duelanalyzer.menu", InputConstants.Type.KEYBOARD, InputConstants.KEY_K, cat));
        lastKey = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.duelanalyzer.last", InputConstants.Type.KEYBOARD, InputConstants.KEY_L, cat));
        overlayKey = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.duelanalyzer.overlay", InputConstants.Type.KEYBOARD, InputConstants.KEY_O, cat));
        toggleKey = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.duelanalyzer.toggle", InputConstants.Type.KEYBOARD, InputConstants.KEY_H, cat));

        ClientTickEvents.END_CLIENT_TICK.register(mc -> {
            if (!License.valid()) {
                boolean menu = false;
                while (menuKey.consumeClick()) menu = true;
                while (lastKey.consumeClick()) menu = true;
                while (toggleKey.consumeClick()) menu = true;
                while (overlayKey.consumeClick()) menu = true;
                if (menu && screen(mc) == null) DuelAnalyzerClient.openScreen(mc, new LicenseScreen());
                return;
            }
            Recorder.tick(mc);
            while (menuKey.consumeClick()) {
                if (screen(mc) == null) DuelAnalyzerClient.openScreen(mc, new DashboardScreen());
            }
            while (lastKey.consumeClick()) {
                if (screen(mc) != null) continue;
                if (Store.duels.isEmpty()) {
                    msg(mc, "Clutch: Noch keine Duelle aufgezeichnet. Kämpfe zuerst gegen einen Spieler.");
                } else {
                    DuelAnalyzerClient.openScreen(mc, new AnalysisScreen(Store.duels.get(0), null));
                }
            }
            while (toggleKey.consumeClick()) {
                Store.cfg.enabled = !Store.cfg.enabled;
                Store.saveCfg();
                msg(mc, "Clutch: " + (Store.cfg.enabled ? "AN (Aufnahme läuft)" : "AUS (pausiert)"));
            }
            while (overlayKey.consumeClick()) {
                Store.cfg.overlay = !Store.cfg.overlay;
                Store.saveCfg();
                msg(mc, "Clutch: Live-Anzeige " + (Store.cfg.overlay ? "AN" : "AUS"));
            }
        });
    }
}
