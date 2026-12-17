package dev.trtl.gui;

import dev.trtl.AutoBuildController;
import dev.trtl.TrtlConfig;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;

/** Panel für Auto-Build (links) und Schalter/Lager (rechts). Öffnen mit rechter Shift-Taste. */
public class TrtlPanel extends Screen {
    private Button point1Button;
    private Button point2Button;
    private Button storage1Button;
    private Button storage2Button;

    public TrtlPanel() {
        super(Component.literal("Trtl"));
    }

    @Override
    protected void init() {
        int w = 170;
        int h = 20;
        int gap = 22;
        int xl = this.width / 2 - w - 5;   // linke Spalte
        int xr = this.width / 2 + 5;       // rechte Spalte
        int y = this.height / 2 - 110;

        // ---------- links: Bauen / Abbauen ----------
        EditBox nameBox = new EditBox(this.font, xl, y, w, h, Component.literal("Schematic"));
        nameBox.setHint(Component.literal("Datei, z. B. farm.litematic"));
        nameBox.setMaxLength(120);
        nameBox.setValue(AutoBuildController.schematicName);
        nameBox.setResponder(v -> AutoBuildController.schematicName = v);
        addRenderableWidget(nameBox);

        EditBox originBox = new EditBox(this.font, xl, y + gap, w, h, Component.literal("Position"));
        originBox.setHint(Component.literal("x y z (leer = hier bauen)"));
        originBox.setMaxLength(60);
        originBox.setValue(AutoBuildController.originText);
        originBox.setResponder(v -> AutoBuildController.originText = v);
        addRenderableWidget(originBox);

        addRenderableWidget(Button.builder(startLabel(), b -> {
            AutoBuildController.toggleRunning();
            b.setMessage(startLabel());
        }).bounds(xl, y + gap * 2, w, h).build());

        addRenderableWidget(Button.builder(modeLabel(), b -> {
            AutoBuildController.toggleMode();
            b.setMessage(modeLabel());
        }).bounds(xl, y + gap * 3, w, h).build());

        addRenderableWidget(Button.builder(layerLabel(), b -> {
            AutoBuildController.toggleLayers();
            b.setMessage(layerLabel());
        }).bounds(xl, y + gap * 4, w, h).build());

        addRenderableWidget(Button.builder(orderLabel(), b -> {
            AutoBuildController.toggleClearOrder();
            b.setMessage(orderLabel());
        }).bounds(xl, y + gap * 5, w, h).build());

        addRenderableWidget(Button.builder(patternLabel(), b -> {
            AutoBuildController.toggleClearPattern();
            b.setMessage(patternLabel());
        }).bounds(xl, y + gap * 6, w, h).build());

        point1Button = Button.builder(markerLabel("Abbau 1", AutoBuildController.getPoint1()), b -> {
            AutoBuildController.setSelectionPoint(1);
            refreshLabels();
        }).bounds(xl, y + gap * 7, w, h).build();
        addRenderableWidget(point1Button);

        point2Button = Button.builder(markerLabel("Abbau 2", AutoBuildController.getPoint2()), b -> {
            AutoBuildController.setSelectionPoint(2);
            refreshLabels();
        }).bounds(xl, y + gap * 8, w, h).build();
        addRenderableWidget(point2Button);

        addRenderableWidget(Button.builder(Component.literal("Abbau-Marker löschen"), b -> {
            AutoBuildController.clearMarkers();
            refreshLabels();
        }).bounds(xl, y + gap * 9, w, h).build());

        // ---------- rechts: Schalter und Lager ----------
        addRenderableWidget(Button.builder(toggleLabel("Auto-Essen", TrtlConfig.autoEat), b -> {
            TrtlConfig.autoEat = !TrtlConfig.autoEat;
            b.setMessage(toggleLabel("Auto-Essen", TrtlConfig.autoEat));
        }).bounds(xr, y, w, h).build());

        addRenderableWidget(Button.builder(toggleLabel("XP-Mender", TrtlConfig.xpMender), b -> {
            TrtlConfig.xpMender = !TrtlConfig.xpMender;
            b.setMessage(toggleLabel("XP-Mender", TrtlConfig.xpMender));
        }).bounds(xr, y + gap, w, h).build());

        addRenderableWidget(Button.builder(toggleLabel("Perlen-Rettung", TrtlConfig.pearlRescue), b -> {
            TrtlConfig.pearlRescue = !TrtlConfig.pearlRescue;
            b.setMessage(toggleLabel("Perlen-Rettung", TrtlConfig.pearlRescue));
        }).bounds(xr, y + gap * 2, w, h).build());

        addRenderableWidget(Button.builder(axisLabel(), b -> {
            AutoBuildController.toggleSpiralAxis();
            b.setMessage(axisLabel());
        }).bounds(xr, y + gap * 3, w, h).build());

        storage1Button = Button.builder(markerLabel("Lager 1", AutoBuildController.getStorage1()), b -> {
            AutoBuildController.setStoragePoint(1);
            refreshLabels();
        }).bounds(xr, y + gap * 4, w, h).build();
        addRenderableWidget(storage1Button);

        storage2Button = Button.builder(markerLabel("Lager 2", AutoBuildController.getStorage2()), b -> {
            AutoBuildController.setStoragePoint(2);
            refreshLabels();
        }).bounds(xr, y + gap * 5, w, h).build();
        addRenderableWidget(storage2Button);

        addRenderableWidget(Button.builder(Component.literal("Lager-Marker löschen"), b -> {
            AutoBuildController.clearStorage();
            refreshLabels();
        }).bounds(xr, y + gap * 6, w, h).build());

        addRenderableWidget(Button.builder(Component.literal("Schließen"),
                b -> this.onClose()).bounds(xr, y + gap * 9, w, h).build());
    }

    private void refreshLabels() {
        point1Button.setMessage(markerLabel("Abbau 1", AutoBuildController.getPoint1()));
        point2Button.setMessage(markerLabel("Abbau 2", AutoBuildController.getPoint2()));
        storage1Button.setMessage(markerLabel("Lager 1", AutoBuildController.getStorage1()));
        storage2Button.setMessage(markerLabel("Lager 2", AutoBuildController.getStorage2()));
    }

    /** Zeigt die gespeicherte Position direkt im Knopf an, damit man sieht, dass der Marker gesetzt ist. */
    private static Component markerLabel(String name, BlockPos pos) {
        if (pos == null) return Component.literal(name + ": hier setzen");
        return Component.literal(name + ": " + pos.getX() + ", " + pos.getY() + ", " + pos.getZ());
    }

    private static Component toggleLabel(String name, boolean on) {
        return Component.literal(name + ": " + (on ? "An" : "Aus"));
    }

    private static Component axisLabel() {
        return Component.literal("Spirale startet entlang: " + (AutoBuildController.isSpiralFirstAlongX() ? "X" : "Z"));
    }

    private static Component startLabel() {
        return Component.literal(AutoBuildController.isRunning() ? "Stopp" : "Start");
    }

    private static Component modeLabel() {
        return Component.literal("Modus: " + (AutoBuildController.getMode() == AutoBuildController.Mode.BUILD ? "Bauen" : "Abbauen"));
    }

    private static Component layerLabel() {
        return Component.literal("Layer-Bau: " + (AutoBuildController.isLayers() ? "An" : "Aus"));
    }

    private static Component orderLabel() {
        return Component.literal("Reihenfolge: " + (AutoBuildController.getClearOrder() == AutoBuildController.ClearOrder.TOP_DOWN
                ? "Von oben" : "Drill (2. Layer)"));
    }

    private static Component patternLabel() {
        String text = switch (AutoBuildController.getClearPattern()) {
            case ROWS -> "Reihen";
            case RING -> "Ringe (außen→innen)";
            case SPIRAL3 -> "Spirale 3x3 (Hacke)";
        };
        return Component.literal("Muster: " + text);
    }
}
