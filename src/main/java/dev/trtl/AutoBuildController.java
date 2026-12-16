package dev.trtl;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;

import java.util.ArrayList;
import java.util.List;

/**
 * Steuert Baritone über dessen Chat-Befehle (#build, #sel, #pause, #stop ...).
 * Abbau läuft Layer für Layer (von oben oder Drill-Modus) und innerhalb jeder Layer
 * Linie für Linie (Reihen oder Ringe von außen nach innen).
 *
 * TODO (später): Material aus Kisten holen, Lava/Wasser zubauen, 3x3-Hacke, Fertig-Erkennung beim Bauen.
 */
public final class AutoBuildController {
    private AutoBuildController() {}

    public enum Mode { BUILD, CLEAR }

    /** TOP_DOWN: oberste Layer zuerst. DRILL: immer die 2.-oberste Layer, die oberste kommt ganz zuletzt. */
    public enum ClearOrder { TOP_DOWN, DRILL }

    /** ROWS: gerade Reihen von einer Seite zur anderen. RING: Ringe von außen nach innen (jeweils in geraden Linien). */
    public enum ClearPattern { ROWS, RING }

    private record Seg(int y, int x1, int z1, int x2, int z2) {}

    private static boolean running = false;
    private static boolean paused = false;
    private static boolean layers = true;
    private static Mode mode = Mode.BUILD;
    private static ClearOrder clearOrder = ClearOrder.TOP_DOWN;
    private static ClearPattern clearPattern = ClearPattern.ROWS;

    /** Dateiname der Schematic im Ordner "schematics", mit Endung (z. B. farm.litematic). */
    public static String schematicName = "";
    /** Optional: "x y z" als Bauposition. Leer = an der aktuellen Position bauen. */
    public static String originText = "";

    // Abbau-Bereich
    private static BlockPos point1 = null;
    private static BlockPos point2 = null;
    private static final List<Seg> queue = new ArrayList<>();
    private static int segIndex = 0;
    private static boolean segStarted = false;
    private static int checkCooldown = 0;

    public static boolean isRunning() { return running; }
    public static boolean isLayers() { return layers; }
    public static Mode getMode() { return mode; }
    public static ClearOrder getClearOrder() { return clearOrder; }
    public static ClearPattern getClearPattern() { return clearPattern; }

    public static void toggleMode() {
        mode = (mode == Mode.BUILD) ? Mode.CLEAR : Mode.BUILD;
    }

    public static void toggleLayers() {
        layers = !layers;
    }

    public static void toggleClearOrder() {
        clearOrder = (clearOrder == ClearOrder.TOP_DOWN) ? ClearOrder.DRILL : ClearOrder.TOP_DOWN;
    }

    public static void toggleClearPattern() {
        clearPattern = (clearPattern == ClearPattern.ROWS) ? ClearPattern.RING : ClearPattern.ROWS;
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
                return;
            }
            send(p, "#set buildInLayers " + layers);
            send(p, "#set layerOrder false"); // von unten nach oben
            String origin = originText.trim();
            send(p, "#build " + name + (origin.isEmpty() ? "" : " " + origin));
        } else {
            if (point1 == null || point2 == null) return;
            buildQueue();
            segIndex = 0;
            segStarted = false;
            checkCooldown = 0;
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
        segStarted = false;
    }

    /** Auswahlpunkt für den Abbau-Modus setzen (1 oder 2), an der aktuellen Position. */
    public static void setSelectionPoint(int which) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null) return;
        BlockPos pos = p.blockPosition();
        if (which == 1) point1 = pos; else point2 = pos;
        send(p, "#sel " + which + " " + pos.getX() + " " + pos.getY() + " " + pos.getZ());
    }

    /** Entfernt beide Marker (auch die Anzeige von Baritone). */
    public static void clearMarkers() {
        point1 = null;
        point2 = null;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p != null) send(p, "#sel clear");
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
        if (!running || paused || mode != Mode.CLEAR || mc.level == null) return;
        if (point1 == null || point2 == null) return;

        if (checkCooldown > 0) {
            checkCooldown--;
            return;
        }

        if (!segStarted) {
            // bereits leere Linien überspringen
            while (segIndex < queue.size() && segCleared(mc, queue.get(segIndex))) {
                segIndex++;
            }
            if (segIndex >= queue.size()) {
                running = false; // fertig
                return;
            }
            startSeg(p, queue.get(segIndex));
            segStarted = true;
            checkCooldown = 20;
            return;
        }

        checkCooldown = 10;
        if (segCleared(mc, queue.get(segIndex))) {
            segIndex++;
            segStarted = false;
        }
    }

    // ---------- Planung ----------

    private static void buildQueue() {
        queue.clear();
        int minY = Math.min(point1.getY(), point2.getY());
        int maxY = Math.max(point1.getY(), point2.getY());

        List<Integer> ys = new ArrayList<>();
        if (clearOrder == ClearOrder.TOP_DOWN) {
            for (int y = maxY; y >= minY; y--) ys.add(y);
        } else {
            // Drill: 2.-oberste Layer zuerst, dann weiter nach unten, die oberste ganz zuletzt
            for (int y = maxY - 1; y >= minY; y--) ys.add(y);
            ys.add(maxY);
        }

        for (int y : ys) {
            if (clearPattern == ClearPattern.ROWS) addRows(y); else addRings(y);
        }
    }

    /** Gerade Reihen entlang X, beginnend an der Seite von Punkt 1. */
    private static void addRows(int y) {
        int minX = Math.min(point1.getX(), point2.getX());
        int maxX = Math.max(point1.getX(), point2.getX());
        int minZ = Math.min(point1.getZ(), point2.getZ());
        int maxZ = Math.max(point1.getZ(), point2.getZ());
        boolean ascending = point1.getZ() <= point2.getZ();
        if (ascending) {
            for (int z = minZ; z <= maxZ; z++) queue.add(new Seg(y, minX, z, maxX, z));
        } else {
            for (int z = maxZ; z >= minZ; z--) queue.add(new Seg(y, minX, z, maxX, z));
        }
    }

    /** Ringe von außen nach innen, jeder Ring besteht aus geraden Linien. */
    private static void addRings(int y) {
        int minX = Math.min(point1.getX(), point2.getX());
        int maxX = Math.max(point1.getX(), point2.getX());
        int minZ = Math.min(point1.getZ(), point2.getZ());
        int maxZ = Math.max(point1.getZ(), point2.getZ());
        for (int r = 0; ; r++) {
            int x1 = minX + r, x2 = maxX - r, z1 = minZ + r, z2 = maxZ - r;
            if (x1 > x2 || z1 > z2) break;
            queue.add(new Seg(y, x1, z1, x2, z1));                 // obere Reihe
            if (z2 > z1) queue.add(new Seg(y, x1, z2, x2, z2));    // untere Reihe
            if (z2 - z1 >= 2) {                                    // Seiten dazwischen
                queue.add(new Seg(y, x1, z1 + 1, x1, z2 - 1));
                if (x2 > x1) queue.add(new Seg(y, x2, z1 + 1, x2, z2 - 1));
            }
        }
    }

    private static void startSeg(LocalPlayer p, Seg s) {
        send(p, "#sel clear");
        send(p, "#sel 1 " + s.x1() + " " + s.y() + " " + s.z1());
        send(p, "#sel 2 " + s.x2() + " " + s.y() + " " + s.z2());
        send(p, "#sel cleararea");
    }

    /** Linie gilt als fertig, wenn nur noch Luft, Flüssigkeit oder unzerstörbare Blöcke darin sind. */
    private static boolean segCleared(Minecraft mc, Seg s) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = s.x1(); x <= s.x2(); x++) {
            for (int z = s.z1(); z <= s.z2(); z++) {
                pos.set(x, s.y(), z);
                BlockState st = mc.level.getBlockState(pos);
                if (st.isAir() || st.getBlock() instanceof LiquidBlock) continue;
                if (st.getDestroySpeed(mc.level, pos) < 0) continue; // z. B. Bedrock
                return false;
            }
        }
        return true;
    }

    private static void send(LocalPlayer p, String message) {
        p.connection.sendChat(message);
    }
}
