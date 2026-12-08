package dev.trtl;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;

/**
 * Zentrale Steuerung für Bauen/Abbauen. Das Panel (GUI) ruft nur diese Klasse auf.
 *
 * TODO (nächste Schritte):
 *  - Baritone-API: BuilderProcess für BUILD, MineProcess/Custom für CLEAR
 *  - Litematica: aktive Platzierung + sichtbare Layer lesen/setzen
 *  - Shulker-Nachschub (platzieren, leeren, wieder aufnehmen)
 *  - Layer fertig erkennen -> automatisch eine Layer höher
 */
public final class AutoBuildController {
    private AutoBuildController() {}

    public enum Mode { BUILD, CLEAR }

    private static boolean running = false;
    private static boolean paused = false;
    private static Mode mode = Mode.BUILD;

    public static boolean isRunning() { return running; }
    public static Mode getMode() { return mode; }

    public static void toggleRunning() {
        running = !running;
        // TODO: Baritone starten bzw. #stop
    }

    public static void toggleMode() {
        mode = (mode == Mode.BUILD) ? Mode.CLEAR : Mode.BUILD;
    }

    public static void layerUp() {
        // TODO: Litematica-Layer +1
    }

    public static void layerDown() {
        // TODO: Litematica-Layer -1
    }

    public static void setPaused(boolean value) {
        if (paused == value) return;
        paused = value;
        // TODO: Baritone pausen/fortsetzen (z. B. Pathing-Befehl "pause"/"resume")
    }

    public static void tick(Minecraft mc, LocalPlayer p) {
        if (!running || paused) return;
        // TODO: Fortschritt prüfen, Layer wechseln, Shulker-Logik
    }
}
