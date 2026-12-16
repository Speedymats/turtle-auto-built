package dev.trtl.gui;

import dev.trtl.AutoBuildController;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Panel für Auto-Build. Öffnen mit rechter Shift-Taste. */
public class TrtlPanel extends Screen {
    private Button startButton;
    private Button modeButton;
    private Button layerButton;
    private Button orderButton;
    private Button patternButton;

    public TrtlPanel() {
        super(Component.literal("Trtl"));
    }

    @Override
    protected void init() {
        int w = 170;
        int h = 20;
        int gap = 22;
        int x = this.width / 2 - w / 2;
        int y = this.height / 2 - 110;

        EditBox nameBox = new EditBox(this.font, x, y, w, h, Component.literal("Schematic"));
        nameBox.setHint(Component.literal("Datei, z. B. farm.litematic"));
        nameBox.setMaxLength(120);
        nameBox.setValue(AutoBuildController.schematicName);
        nameBox.setResponder(v -> AutoBuildController.schematicName = v);
        addRenderableWidget(nameBox);

        EditBox originBox = new EditBox(this.font, x, y + gap, w, h, Component.literal("Position"));
        originBox.setHint(Component.literal("x y z (leer = hier bauen)"));
        originBox.setMaxLength(60);
        originBox.setValue(AutoBuildController.originText);
        originBox.setResponder(v -> AutoBuildController.originText = v);
        addRenderableWidget(originBox);

        startButton = Button.builder(startLabel(), b -> {
            AutoBuildController.toggleRunning();
            b.setMessage(startLabel());
        }).bounds(x, y + gap * 2, w, h).build();
        addRenderableWidget(startButton);

        modeButton = Button.builder(modeLabel(), b -> {
            AutoBuildController.toggleMode();
            b.setMessage(modeLabel());
        }).bounds(x, y + gap * 3, w, h).build();
        addRenderableWidget(modeButton);

        layerButton = Button.builder(layerLabel(), b -> {
            AutoBuildController.toggleLayers();
            b.setMessage(layerLabel());
        }).bounds(x, y + gap * 4, w, h).build();
        addRenderableWidget(layerButton);

        orderButton = Button.builder(orderLabel(), b -> {
            AutoBuildController.toggleClearOrder();
            b.setMessage(orderLabel());
        }).bounds(x, y + gap * 5, w, h).build();
        addRenderableWidget(orderButton);

        patternButton = Button.builder(patternLabel(), b -> {
            AutoBuildController.toggleClearPattern();
            b.setMessage(patternLabel());
        }).bounds(x, y + gap * 6, w, h).build();
        addRenderableWidget(patternButton);

        addRenderableWidget(Button.builder(Component.literal("Abbau: Punkt 1"),
                b -> AutoBuildController.setSelectionPoint(1)).bounds(x, y + gap * 7, w / 2 - 2, h).build());
        addRenderableWidget(Button.builder(Component.literal("Abbau: Punkt 2"),
                b -> AutoBuildController.setSelectionPoint(2)).bounds(x + w / 2 + 2, y + gap * 7, w / 2 - 2, h).build());

        addRenderableWidget(Button.builder(Component.literal("Marker löschen"),
                b -> AutoBuildController.clearMarkers()).bounds(x, y + gap * 8, w, h).build());

        addRenderableWidget(Button.builder(Component.literal("Schließen"),
                b -> this.onClose()).bounds(x, y + gap * 9, w, h).build());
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
        return Component.literal("Abbau: " + (AutoBuildController.getClearOrder() == AutoBuildController.ClearOrder.TOP_DOWN
                ? "Von oben" : "Drill (2. Layer)"));
    }

    private static Component patternLabel() {
        return Component.literal("Muster: " + (AutoBuildController.getClearPattern() == AutoBuildController.ClearPattern.ROWS
                ? "Reihen" : "Ringe (außen→innen)"));
    }
}
