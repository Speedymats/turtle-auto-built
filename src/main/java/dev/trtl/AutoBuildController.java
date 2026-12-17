package dev.trtl;

import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Steuert Bauen (Baritone) und Abbauen.
 *
 * Abbau-Muster:
 *  - ROWS / RING: Baritone baut Linie für Linie ab (#sel cleararea).
 *  - SPIRAL3: eigener Abbau für die 3x3-Hacke. Der Bot stellt sich auf den mittleren Block eines
 *    3x3-Feldes, schaut senkrecht nach unten und baut ihn ab (Fläche der Hacke liegt dann waagerecht).
 *    Die Felder werden als Spirale von außen nach innen abgearbeitet, Layer für Layer von oben.
 *
 * TODO (später): Material aus Kisten holen, Lava/Wasser zubauen, Fertig-Erkennung beim Bauen.
 */
public final class AutoBuildController {
    private AutoBuildController() {}

    public enum Mode { BUILD, CLEAR }

    /** TOP_DOWN: oberste Layer zuerst. DRILL: 2.-oberste Layer zuerst (nur bei ROWS/RING). */
    public enum ClearOrder { TOP_DOWN, DRILL }

    public enum ClearPattern { ROWS, RING, SPIRAL3 }

    private enum Phase { GOTO, MINE }

    private record Seg(int y, int x1, int z1, int x2, int z2) {}

    private static boolean running = false;
    private static boolean paused = false;
    private static boolean layers = true;
    private static Mode mode = Mode.BUILD;
    private static ClearOrder clearOrder = ClearOrder.TOP_DOWN;
    private static ClearPattern clearPattern = ClearPattern.SPIRAL3;
    /** Spirale: erste Strecke entlang X (true) oder entlang Z (false). */
    private static boolean spiralFirstAlongX = false;

    /** Dateiname der Schematic im Ordner "schematics", mit Endung (z. B. farm.litematic). */
    public static String schematicName = "";
    /** Optional: "x y z" als Bauposition. Leer = an der aktuellen Position bauen. */
    public static String originText = "";

    // Abbau-Bereich
    private static BlockPos point1 = null;
    private static BlockPos point2 = null;

    // Lager (Kisten) - wird für den Material-Nachschub genutzt
    private static BlockPos storage1 = null;
    private static BlockPos storage2 = null;

    // ROWS / RING
    private static final List<Seg> queue = new ArrayList<>();
    private static int segIndex = 0;
    private static boolean segStarted = false;
    private static int checkCooldown = 0;

    // SPIRAL3
    private static final List<BlockPos> targets = new ArrayList<>();
    private static int targetIndex = 0;
    private static BlockPos currentBlock = null;
    private static Phase phase = Phase.GOTO;
    private static boolean gotoSent = false;
    private static int phaseTicks = 0;
    private static int attempts = 0;
    private static boolean holding = false;

    public static boolean isRunning() { return running; }
    public static boolean isLayers() { return layers; }
    public static Mode getMode() { return mode; }
    public static ClearOrder getClearOrder() { return clearOrder; }
    public static ClearPattern getClearPattern() { return clearPattern; }
    public static boolean isSpiralFirstAlongX() { return spiralFirstAlongX; }

    public static BlockPos getPoint1() { return point1; }
    public static BlockPos getPoint2() { return point2; }
    public static BlockPos getStorage1() { return storage1; }
    public static BlockPos getStorage2() { return storage2; }

    public static void toggleSpiralAxis() {
        spiralFirstAlongX = !spiralFirstAlongX;
    }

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
        clearPattern = switch (clearPattern) {
            case ROWS -> ClearPattern.RING;
            case RING -> ClearPattern.SPIRAL3;
            case SPIRAL3 -> ClearPattern.ROWS;
        };
    }

    public static void toggleRunning() {
        if (running) stop(); else start();
    }

    public static void start() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null) return;

        applyBaritoneSettings(p);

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
            if (clearPattern == ClearPattern.SPIRAL3) {
                buildSpiralTargets();
                targetIndex = 0;
                resetTarget();
            } else {
                buildQueue();
                segIndex = 0;
                segStarted = false;
                checkCooldown = 0;
            }
        }
        running = true;
        paused = false;
    }

    public static void stop() {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        stopHolding(mc);
        if (p != null) send(p, "#stop");
        running = false;
        paused = false;
        segStarted = false;
    }

    /** Weniger Zittern: Baritone-Zufallsbewegung der Kamera aus, sanftes Drehen an. */
    private static void applyBaritoneSettings(LocalPlayer p) {
        send(p, "#set smoothLook true");
        send(p, "#set randomLooking 0");
        send(p, "#set randomLooking113 0");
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

    /** Lager-Marker (Kisten) setzen: 1 und 2 spannen den Bereich auf, in dem die Kisten stehen. */
    public static void setStoragePoint(int which) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null) return;
        if (which == 1) storage1 = p.blockPosition(); else storage2 = p.blockPosition();
    }

    public static void clearStorage() {
        storage1 = null;
        storage2 = null;
    }

    public static boolean hasStorage() { return storage1 != null && storage2 != null; }

    /** Wird jeden Tick vom Hauptmodul aufgerufen: pausiert, wenn ein anderes Modul aktiv ist. */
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
        if (!running || paused || mode != Mode.CLEAR || mc.level == null || point1 == null || point2 == null) {
            stopHolding(mc);
            return;
        }
        if (clearPattern == ClearPattern.SPIRAL3) tickSpiral(mc, p); else tickLines(mc, p);
    }

    // ---------- SPIRAL3: eigener Abbau für die 3x3-Hacke ----------

    private static void tickSpiral(Minecraft mc, LocalPlayer p) {
        if (targetIndex >= targets.size()) {
            finish(mc, p);
            return;
        }
        BlockPos tile = targets.get(targetIndex);
        BlockPos block = nextBlockInTile(mc, tile);
        if (block == null) { // Feld ist leer
            skipTile(mc);
            return;
        }

        if (!block.equals(currentBlock)) { // neues Ziel
            currentBlock = block;
            phase = Phase.GOTO;
            gotoSent = false;
            phaseTicks = 0;
            attempts = 0;
            stopHolding(mc);
        }
        BlockPos stand = block.above();
        phaseTicks++;

        if (phase == Phase.GOTO) {
            if (p.blockPosition().equals(stand)) {
                phase = Phase.MINE;
                phaseTicks = 0;
                return;
            }
            if (!gotoSent) {
                send(p, "#goto " + stand.getX() + " " + stand.getY() + " " + stand.getZ());
                gotoSent = true;
                return;
            }
            if (phaseTicks > 600) { // nicht erreichbar: Feld überspringen
                send(p, "#stop");
                skipTile(mc);
            }
            return;
        }

        // MINE: senkrecht nach unten auf die Oberseite des Blocks schauen, dann abbauen
        if (!p.blockPosition().equals(stand)) { // verrutscht
            stopHolding(mc);
            phase = Phase.GOTO;
            gotoSent = false;
            phaseTicks = 0;
            return;
        }
        p.setXRot(90f);
        HitResult hr = mc.hitResult;
        boolean aimed = hr instanceof BlockHitResult bhr
                && bhr.getBlockPos().equals(block)
                && bhr.getDirection() == Direction.UP;
        if (aimed) {
            mc.options.keyAttack.setDown(true);
            holding = true;
        } else {
            stopHolding(mc);
        }
        if (phaseTicks > 200) { // dauert zu lange: neu ansetzen
            stopHolding(mc);
            attempts++;
            phaseTicks = 0;
            if (attempts >= 3) skipTile(mc);
        }
    }

    private static void skipTile(Minecraft mc) {
        stopHolding(mc);
        targetIndex++;
        resetTarget();
    }

    private static void resetTarget() {
        currentBlock = null;
        phase = Phase.GOTO;
        gotoSent = false;
        phaseTicks = 0;
        attempts = 0;
    }

    private static void finish(Minecraft mc, LocalPlayer p) {
        stopHolding(mc);
        send(p, "#stop");
        running = false;
    }

    private static void stopHolding(Minecraft mc) {
        if (holding) {
            mc.options.keyAttack.setDown(false);
            holding = false;
        }
    }

    /** Nächster abbaubarer Block im 3x3-Feld: erst die Mitte, danach eventuelle Reste. */
    private static BlockPos nextBlockInTile(Minecraft mc, BlockPos center) {
        if (mineable(mc, center)) return center;
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int dx = -1; dx <= 1; dx++) {
            for (int dz = -1; dz <= 1; dz++) {
                pos.set(center.getX() + dx, center.getY(), center.getZ() + dz);
                if (!inArea(pos)) continue;
                if (mineable(mc, pos)) return pos.immutable();
            }
        }
        return null;
    }

    private static boolean inArea(BlockPos pos) {
        int minX = Math.min(point1.getX(), point2.getX());
        int maxX = Math.max(point1.getX(), point2.getX());
        int minZ = Math.min(point1.getZ(), point2.getZ());
        int maxZ = Math.max(point1.getZ(), point2.getZ());
        return pos.getX() >= minX && pos.getX() <= maxX && pos.getZ() >= minZ && pos.getZ() <= maxZ;
    }

    private static boolean mineable(Minecraft mc, BlockPos pos) {
        BlockState st = mc.level.getBlockState(pos);
        if (st.isAir() || st.getBlock() instanceof LiquidBlock) return false;
        return st.getDestroySpeed(mc.level, pos) >= 0; // Bedrock u. ä. nicht
    }

    /** Alle 3x3-Felder als Spirale von außen nach innen, Layer für Layer von oben nach unten. */
    private static void buildSpiralTargets() {
        targets.clear();
        int minX = Math.min(point1.getX(), point2.getX());
        int maxX = Math.max(point1.getX(), point2.getX());
        int minZ = Math.min(point1.getZ(), point2.getZ());
        int maxZ = Math.max(point1.getZ(), point2.getZ());
        int minY = Math.min(point1.getY(), point2.getY());
        int maxY = Math.max(point1.getY(), point2.getY());

        List<Integer> xs = tileCenters(minX, maxX);
        List<Integer> zs = tileCenters(minZ, maxZ);
        // Start an der Ecke von Punkt 1
        if (point1.getX() > point2.getX()) Collections.reverse(xs);
        if (point1.getZ() > point2.getZ()) Collections.reverse(zs);

        List<int[]> order;
        if (spiralFirstAlongX) {
            order = spiralOrder(xs.size(), zs.size());
        } else {
            // erste Strecke entlang Z: Raster vertauschen und Paare zurücktauschen
            order = new ArrayList<>();
            for (int[] ab : spiralOrder(zs.size(), xs.size())) order.add(new int[]{ab[1], ab[0]});
        }
        for (int y = maxY; y >= minY; y--) {
            for (int[] ij : order) {
                targets.add(new BlockPos(xs.get(ij[0]), y, zs.get(ij[1])));
            }
        }
    }

    /** Mittelpunkte der 3er-Felder entlang einer Achse; letztes Feld wird nach innen geschoben. */
    private static List<Integer> tileCenters(int min, int max) {
        List<Integer> list = new ArrayList<>();
        int len = max - min + 1;
        if (len == 1) {
            list.add(min);
            return list;
        }
        int n = (len + 2) / 3;
        for (int i = 0; i < n; i++) {
            int c = min + 3 * i + 1;
            if (c > max - 1) c = max - 1;
            if (!list.contains(c)) list.add(c);
        }
        return list;
    }

    /** Spiralreihenfolge über ein nx * nz Raster: äußerster Ring zuerst, dann nach innen. */
    private static List<int[]> spiralOrder(int nx, int nz) {
        List<int[]> out = new ArrayList<>();
        for (int r = 0; ; r++) {
            int i0 = r, i1 = nx - 1 - r, j0 = r, j1 = nz - 1 - r;
            if (i0 > i1 || j0 > j1) break;
            for (int i = i0; i <= i1; i++) out.add(new int[]{i, j0});
            for (int j = j0 + 1; j <= j1; j++) out.add(new int[]{i1, j});
            if (j1 > j0) for (int i = i1 - 1; i >= i0; i--) out.add(new int[]{i, j1});
            if (i1 > i0) for (int j = j1 - 1; j > j0; j--) out.add(new int[]{i0, j});
        }
        return out;
    }

    // ---------- ROWS / RING über Baritone (#sel cleararea) ----------

    private static void tickLines(Minecraft mc, LocalPlayer p) {
        if (checkCooldown > 0) {
            checkCooldown--;
            return;
        }

        if (!segStarted) {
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

    private static void buildQueue() {
        queue.clear();
        int minY = Math.min(point1.getY(), point2.getY());
        int maxY = Math.max(point1.getY(), point2.getY());

        List<Integer> ys = new ArrayList<>();
        if (clearOrder == ClearOrder.TOP_DOWN) {
            for (int y = maxY; y >= minY; y--) ys.add(y);
        } else {
            for (int y = maxY - 1; y >= minY; y--) ys.add(y);
            ys.add(maxY);
        }

        for (int y : ys) {
            if (clearPattern == ClearPattern.ROWS) addRows(y); else addRings(y);
        }
    }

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

    private static void addRings(int y) {
        int minX = Math.min(point1.getX(), point2.getX());
        int maxX = Math.max(point1.getX(), point2.getX());
        int minZ = Math.min(point1.getZ(), point2.getZ());
        int maxZ = Math.max(point1.getZ(), point2.getZ());
        for (int r = 0; ; r++) {
            int x1 = minX + r, x2 = maxX - r, z1 = minZ + r, z2 = maxZ - r;
            if (x1 > x2 || z1 > z2) break;
            queue.add(new Seg(y, x1, z1, x2, z1));
            if (z2 > z1) queue.add(new Seg(y, x1, z2, x2, z2));
            if (z2 - z1 >= 2) {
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

    private static boolean segCleared(Minecraft mc, Seg s) {
        BlockPos.MutableBlockPos pos = new BlockPos.MutableBlockPos();
        for (int x = s.x1(); x <= s.x2(); x++) {
            for (int z = s.z1(); z <= s.z2(); z++) {
                pos.set(x, s.y(), z);
                if (mineable(mc, pos)) return false;
            }
        }
        return true;
    }

    private static void send(LocalPlayer p, String message) {
        p.connection.sendChat(message);
    }
}
