package dev.trtl.gui;

import dev.trtl.AutoBuildController;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Cleanes Mini-Panel mit den wichtigsten Auto-Build-Knöpfen. Öffnen mit rechter Shift-Taste. */
public class TrtlPanel extends Screen {
    private Button startButton;
    private Button modeButton;

    public TrtlPanel() {
        super(Component.literal("Trtl"));
    }

    @Override
    protected void init() {
        int w = 140;
        int h = 20;
        int x = this.width / 2 - w / 2;
        int y = this.height / 2 - 55;

        startButton = Button.builder(startLabel(), b -> {
            AutoBuildController.toggleRunning();
            b.setMessage(startLabel());
        }).bounds(x, y, w, h).build();

        modeButton = Button.builder(modeLabel(), b -> {
            AutoBuildController.toggleMode();
            b.setMessage(modeLabel());
        }).bounds(x, y + 26, w, h).build();

        Button layerUp = Button.builder(Component.literal("Layer hoch"),
                b -> AutoBuildController.layerUp()).bounds(x, y + 52, w / 2 - 2, h).build();
        Button layerDown = Button.builder(Component.literal("Layer runter"),
                b -> AutoBuildController.layerDown()).bounds(x + w / 2 + 2, y + 52, w / 2 - 2, h).build();

        Button close = Button.builder(Component.literal("Schließen"),
                b -> this.onClose()).bounds(x, y + 84, w, h).build();

        addRenderableWidget(startButton);
        addRenderableWidget(modeButton);
        addRenderableWidget(layerUp);
        addRenderableWidget(layerDown);
        addRenderableWidget(close);
    }

    private static Component startLabel() {
        return Component.literal(AutoBuildController.isRunning() ? "Stopp" : "Start");
    }

    private static Component modeLabel() {
        return Component.literal("Modus: " + (AutoBuildController.getMode() == AutoBuildController.Mode.BUILD ? "Bauen" : "Abbauen"));
    }
}
