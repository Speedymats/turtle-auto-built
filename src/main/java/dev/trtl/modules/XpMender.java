package dev.trtl.modules;

import dev.trtl.TrtlConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.enchantment.Enchantments;

/**
 * Repariert das Werkzeug in der Haupthand mit XP-Flaschen.
 * Die Flasche wird aus der Nebenhand geworfen (Mending repariert Items in Haupt-/Nebenhand/Rüstung).
 * Ablauf: Flasche per Inventar-Swap in die Nebenhand, werfen bis voll, zurücktauschen.
 */
public final class XpMender {
    private XpMender() {}

    private static boolean active = false;
    private static int swappedFromMenuSlot = -1;
    private static int cooldown = 0;

    public static boolean tick(Minecraft mc, LocalPlayer p) {
        if (!TrtlConfig.xpMender) {
            finish(mc, p);
            return false;
        }

        ItemStack tool = p.getMainHandItem();
        boolean toolOk = tool.isDamageableItem() && hasMending(tool);

        if (!active) {
            if (!toolOk || remaining(tool) >= TrtlConfig.menderBelowPercent) return false;
            if (p.containerMenu != p.inventoryMenu) return false; // nicht mitten in einem Container
            int menuSlot = findBottleMenuSlot(p);
            if (menuSlot < 0) return false;
            swapToOffhand(mc, p, menuSlot);
            swappedFromMenuSlot = menuSlot;
            active = true;
            cooldown = 2;
            return true;
        }

        // aktiv
        if (!toolOk || remaining(tool) >= TrtlConfig.menderStopPercent || !p.getOffhandItem().is(Items.EXPERIENCE_BOTTLE)) {
            finish(mc, p);
            return false;
        }

        if (cooldown-- <= 0) {
            p.setXRot(90f); // nach unten schauen: Orbs landen direkt am Spieler
            mc.gameMode.useItem(p, InteractionHand.OFF_HAND);
            p.swing(InteractionHand.OFF_HAND);
            cooldown = TrtlConfig.menderThrowIntervalTicks;
        }
        return true;
    }

    private static void finish(Minecraft mc, LocalPlayer p) {
        if (!active) return;
        // Zurücktauschen (falls noch etwas in der Nebenhand liegt)
        if (swappedFromMenuSlot >= 0 && p.containerMenu == p.inventoryMenu) {
            swapToOffhand(mc, p, swappedFromMenuSlot);
        }
        swappedFromMenuSlot = -1;
        active = false;
    }

    private static float remaining(ItemStack s) {
        return 1f - (float) s.getDamageValue() / (float) s.getMaxDamage();
    }

    private static boolean hasMending(ItemStack s) {
        return s.getEnchantments().keySet().stream().anyMatch(h -> h.is(Enchantments.MENDING));
    }

    /** Menü-Slot-Index im Spieler-Inventar: Hotbar = 36..44, Hauptinventar = 9..35. */
    private static int findBottleMenuSlot(LocalPlayer p) {
        for (int i = 0; i < 36; i++) {
            if (p.getInventory().getItem(i).is(Items.EXPERIENCE_BOTTLE)) {
                return i < 9 ? i + 36 : i;
            }
        }
        return -1;
    }

    /** Button 40 = Tausch mit der Nebenhand (wie Taste F im Inventar). */
    private static void swapToOffhand(Minecraft mc, LocalPlayer p, int menuSlot) {
        mc.gameMode.handleContainerInput(p.inventoryMenu.containerId, menuSlot, 40, ContainerInput.SWAP, p);
    }
}
