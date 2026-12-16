package dev.trtl.gui;

import dev.trtl.AutoBuildController;
import dev.trtl.TrtlConfig;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Panel für Auto-Build (links) und Schalter/Lager (rechts). Öffnen mit rechter Shift-Taste. */
public class TrtlPanel extends Screen {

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

        addRenderableWidget(Button.builder(Component.literal("Abbau: Punkt 1"),
                b -> AutoBuildController.setSelectionPoint(1)).bounds(xl, y + gap * 7, w / 2 - 2, h).build());
        addRenderableWidget(Button.builder(Component.literal("Abbau: Punkt 2"),
                b -> AutoBuildController.setSelectionPoint(2)).bounds(xl + w / 2 + 2, y + gap * 7, w / 2 - 2, h).build());

        addRenderableWidget(Button.builder(Component.literal("Marker löschen"),
                b -> AutoBuildController.clearMarkers()).bounds(xl, y + gap * 8, w, h).build());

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

        addRenderableWidget(Button.builder(Component.literal("Lager: Punkt 1"),
                b -> AutoBuildController.setStoragePoint(1)).bounds(xr, y + gap * 4, w / 2 - 2, h).build());
        addRenderableWidget(Button.builder(Component.literal("Lager: Punkt 2"),
                b -> AutoBuildController.setStoragePoint(2)).bounds(xr + w / 2 + 2, y + gap * 4, w / 2 - 2, h).build());

        addRenderableWidget(Button.builder(Component.literal("Lager löschen"),
                b -> AutoBuildController.clearStorage()).bounds(xr, y + gap * 5, w, h).build());

        addRenderableWidget(Button.builder(Component.literal("Schließen"),
                b -> this.onClose()).bounds(xr, y + gap * 8, w, h).build());
    }

    private static Component toggleLabel(String name, boolean on) {
        return Component.literal(name + ": " + (on ? "An" : "Aus"));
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
