package dev.trtl;

/** Einfache statische Einstellungen. Später: aus Datei laden und im Trtl Client editierbar machen. */
public final class TrtlConfig {
    private TrtlConfig() {}

    // Auto-Essen
    public static boolean autoEat = true;
    public static int eatBelowFood = 14;          // von 20

    // XP-Mender
    public static boolean xpMender = true;
    public static float menderBelowPercent = 0.5f; // startet unter 50 % Haltbarkeit
    public static float menderStopPercent = 0.99f; // hört bei 99 % auf
    public static int menderThrowIntervalTicks = 3;

    // Enderperlen-Rettung (Void)
    public static boolean pearlRescue = true;
    public static int voidTriggerAboveMinY = 6;    // Auslösen kurz über der Void-Grenze
}
