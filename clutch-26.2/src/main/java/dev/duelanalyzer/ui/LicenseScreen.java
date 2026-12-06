package dev.duelanalyzer.ui;

import dev.duelanalyzer.DuelAnalyzerClient;
import dev.duelanalyzer.License;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Shown when a mod key is pressed without a license: paste the key here. */
public class LicenseScreen extends Screen {
    private EditBox box;
    private String status = "";
    private int statusColor = 0xFFFF7B7B;
    private int bx, by, bw;

    public LicenseScreen() {
        super(Component.literal("Clutch Lizenz"));
    }

    @Override
    protected void init() {
        bw = 340;
        bx = (width - bw) / 2;
        by = (height - 150) / 2;
        box = new EditBox(font, bx + 20, by + 62, bw - 40, 20, Component.literal("Lizenzschlüssel"));
        box.setMaxLength(300);
        box.setHint(Component.literal("Lizenzschlüssel hier einfügen"));
        addRenderableWidget(box);
        setInitialFocus(box);
        addRenderableWidget(Button.builder(Component.literal("Aktivieren"), b -> activate())
                .bounds(bx + 20, by + 96, 120, 20).build());
        addRenderableWidget(Button.builder(Component.literal("ID kopieren"), b -> copyId())
                .bounds(bx + 150, by + 96, 90, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Schließen"), b -> onClose())
                .bounds(bx + 250, by + 96, 70, 20).build());
    }

    private void activate() {
        if (License.activate(box.getValue())) {
            Minecraft mc = Minecraft.getInstance();
            DuelAnalyzerClient.openScreen(mc, null);
            if (mc.player != null) {
                DuelAnalyzerClient.actionbar(mc, "Clutch: Lizenz aktiviert. Drücke K für das Menü.");
            }
        } else {
            status = "Dieser Schlüssel gilt nicht für diesen Account.";
            statusColor = 0xFFFF7B7B;
        }
    }

    private void copyId() {
        try {
            Minecraft mc0 = Minecraft.getInstance();
            Object kh = Minecraft.class.getField("keyboardHandler").get(mc0);
            kh.getClass().getMethod("setClipboard", String.class).invoke(kh, License.playerId());
            status = "ID kopiert. Schick sie dem Besitzer.";
            statusColor = 0xFF6FE3A0;
        } catch (Throwable t) {
            status = "Kopieren fehlgeschlagen. Deine ID: " + License.playerId();
            statusColor = 0xFFFFD36A;
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor g, int mx, int my, float delta) {
        super.extractRenderState(g, mx, my, delta);
        g.text(font, "Clutch - gib deinen Lizenzschlüssel ein", bx + 20, by + 14, 0xFFFFFFFF, true);
        String id = License.playerId();
        String shown = id.length() > 12 ? id.substring(0, 6) + "..." + id.substring(id.length() - 4) : id;
        g.text(font, "Deine Account-ID: " + shown, bx + 20, by + 34, 0xFFB8C8E8, true);
        g.text(font, "Schick die ID an den Besitzer, um deinen Schlüssel zu bekommen.", bx + 20, by + 46, 0xFF8FA3C8, true);
        if (!status.isEmpty()) g.text(font, status, bx + 20, by + 128, statusColor, true);
    }
}
