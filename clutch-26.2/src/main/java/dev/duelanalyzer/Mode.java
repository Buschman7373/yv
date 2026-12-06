package dev.duelanalyzer;

public enum Mode {
    SWORD("Sword", 0x8fd3ff, "Treffer tauschen statt sie zu gewinnen",
            "Triff, dann geh einen Schritt zurück, bevor er schlägt."),
    AXE("Axe", 0x4d8cff, "Axtschläge, die den Schild verfehlen",
            "Brich erst mit der Axt den Schild, dann wechsle auf Schaden."),
    MACE("Mace", 0xc8b6ff, "Schlecht getimte Smash-Angriffe",
            "Smashe nur nach einem vollen Fall, dann weich zurück."),
    SPEAR_MACE("Spear Mace", 0x9ef0e0, "Falsche Waffe im falschen Moment",
            "Halte mit dem Speer Abstand und nimm die Mace nur für einen vollen Fall-Smash."),
    CRYSTAL("Crystal", 0xff7bd5, "Langsames Kristall-Platzieren",
            "Platziere Kristalle vor, bevor der Gegner herankommt."),
    UHC("UHC", 0xffc24a, "Zu spät gegessene Gapples",
            "Iss den goldenen Apfel bei etwa 8 HP, nicht erst bei 3 HP."),
    SMP("SMP", 0x6fe3a0, "Kämpfen ohne Fluchtplan",
            "Halte eine Perle oder einen Block bereit, bevor du angreifst."),
    CART("Cart", 0xff8a5c, "Zu spät platzierte Loren",
            "Platziere die Lore, bevor sie dich erreichen, und nutze die Explosion.");

    public final String label;
    public final int rgb;
    public final String weak;
    public final String tip;

    Mode(String label, int rgb, String weak, String tip) {
        this.label = label;
        this.rgb = rgb;
        this.weak = weak;
        this.tip = tip;
    }

    public static Mode byName(String n) {
        if ("NETHERITE_POT".equals(n) || "DIAMOND_POT".equals(n) || "DIAMOND_SMP".equals(n)) return SMP; // removed modes
        try {
            return valueOf(n);
        } catch (Exception e) {
            return SWORD;
        }
    }
}
