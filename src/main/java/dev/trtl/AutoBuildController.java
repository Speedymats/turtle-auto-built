package dev.trtl;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.network.chat.Component;

/**
 * Steuert Baritone über dessen Chat-Befehle (#build, #sel, #pause, #stop ...).
 * Vorteil: keine Abhängigkeit zu Baritone im Code, es muss nur die Baritone-Mod im Profil liegen.
 *
 * TODO (später): Shulker-Nachschub, Lava/Wasser zubauen, Fertig-Erkennung.
 */
public final class AutoBuildController {
    private AutoBuildController() {}

    public enum Mode { BUILD, CLEAR }

    private static boolean running = false;
    private static boolean paused = false;
    private static boolean layers = true;
    private static Mode mode = Mode.BUILD;

    /** Dateiname der Schematic im Ordner "schematics", mit Endung (z. B. farm.litematic). */
    public static String schematicName = "";
    /** Optional: "x y z" als Bauposition. Leer = an der aktuellen Position bauen. */
    public static String originText = "";

    public static boolean isRunning() { return running; }
    public static boolean isLayers() { return layers; }
    public static Mode getMode() { return mode; }

    public static void toggleMode() {
        mode = (mode == Mode.BUILD) ? Mode.CLEAR : Mode.BUILD;
    }

    public static void toggleLayers() {
        layers = !layers;
    }

    public static void toggleRunning() {
        if (running) stop(); else start();
    }

    public static void start() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null) return;

        if (mode == Mode.BUILD) {
            String name = schematicName.trim();
            if (name.isEmpty()) {
                info(p, "Trtl: Bitte erst den Schematic-Dateinamen eingeben (Ordner 'schematics').");
                return;
            }
            send(p, "#set buildInLayers " + layers);
            send(p, "#set layerOrder false"); // von unten nach oben
            String origin = originText.trim();
            send(p, "#build " + name + (origin.isEmpty() ? "" : " " + origin));
        } else {
            send(p, "#sel cleararea");
        }
        running = true;
        paused = false;
    }

    public static void stop() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p != null) send(p, "#stop");
        running = false;
        paused = false;
    }

    /** Auswahlpunkt für den Abbau-Modus setzen (1 oder 2), an der aktuellen Position. */
    public static void setSelectionPoint(int which) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null) return;
        send(p, "#sel " + (which == 1 ? "1" : "2"));
    }

    /** Wird jeden Tick vom Hauptmodul aufgerufen: pausiert Baritone, wenn ein anderes Modul aktiv ist. */
    public static void setPaused(boolean value) {
        if (paused == value) return;
        paused = value;
        if (!running) return;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null) return;
        send(p, value ? "#pause" : "#resume");
    }

    public static void tick(Minecraft mc, LocalPlayer p) {
        // Platzhalter: hier kommt später Shulker-Logik und Fertig-Erkennung hin.
    }

    private static void send(LocalPlayer p, String message) {
        p.connection.sendChat(message);
    }

    private static void info(LocalPlayer p, String text) {
        p.displayClientMessage(Component.literal(text), false);
    }
}
