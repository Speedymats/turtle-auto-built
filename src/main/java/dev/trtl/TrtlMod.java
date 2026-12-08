package dev.trtl;

import com.mojang.blaze3d.platform.InputConstants;
import dev.trtl.gui.TrtlPanel;
import dev.trtl.modules.AutoEat;
import dev.trtl.modules.PearlRescue;
import dev.trtl.modules.XpMender;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.Identifier;
import org.lwjgl.glfw.GLFW;

public class TrtlMod implements ClientModInitializer {
    public static final String MOD_ID = "trtl";

    private static KeyMapping openPanel;

    @Override
    public void onInitializeClient() {
        // HINWEIS: Die Keybinding-/Category-API wurde in den letzten Versionen mehrfach umgebaut.
        // Falls das hier nicht kompiliert: im Fabric-Changelog für 26.2 nach "KeyMapping.Category" suchen.
        KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath(MOD_ID, "main"));
        openPanel = KeyMappingHelper.registerKeyMapping(
                new KeyMapping("key.trtl.panel", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, category));

        ClientTickEvents.END_CLIENT_TICK.register(TrtlMod::tick);
    }

    private static void tick(Minecraft mc) {
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null || mc.gameMode == null) return;

        while (openPanel.consumeClick()) {
            mc.setScreen(new TrtlPanel());
        }

        // Priorität: Überleben > Essen > Reparieren > Bauen.
        // Wenn ein Modul aktiv ist, wird der Auto-Build pausiert.
        boolean busy = PearlRescue.tick(mc, p)
                || AutoEat.tick(mc, p)
                || XpMender.tick(mc, p);

        AutoBuildController.setPaused(busy);
        AutoBuildController.tick(mc, p);
    }
}
