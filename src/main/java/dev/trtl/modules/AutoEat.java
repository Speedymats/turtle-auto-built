package dev.trtl.modules;

import dev.trtl.TrtlConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.Set;

/** Isst automatisch Essen aus der Hotbar, wenn der Hunger unter den Schwellwert fällt. */
public final class AutoEat {
    private AutoEat() {}

    private static final Set<Item> AVOID = Set.of(
            Items.ROTTEN_FLESH, Items.SPIDER_EYE, Items.POISONOUS_POTATO, Items.PUFFERFISH,
            Items.CHORUS_FRUIT, Items.GOLDEN_APPLE, Items.ENCHANTED_GOLDEN_APPLE, Items.SUSPICIOUS_STEW);

    private static boolean eating = false;
    private static int previousSlot = -1;

    /** @return true, solange das Modul gerade isst (andere Module/Build pausieren). */
    public static boolean tick(Minecraft mc, LocalPlayer p) {
        if (!TrtlConfig.autoEat) {
            stopEating(mc, p);
            return false;
        }

        if (eating) {
            if (p.isUsingItem()) {
                mc.options.keyUse.setDown(true);
                return true;
            }
            stopEating(mc, p);
            return false;
        }

        if (p.getFoodData().getFoodLevel() > TrtlConfig.eatBelowFood) return false;

        int slot = bestFoodSlot(p);
        if (slot < 0) return false;

        previousSlot = p.getInventory().getSelectedSlot();
        p.getInventory().setSelectedSlot(slot);
        mc.options.keyUse.setDown(true);
        eating = true;
        return true;
    }

    private static void stopEating(Minecraft mc, LocalPlayer p) {
        if (!eating) return;
        mc.options.keyUse.setDown(false);
        if (previousSlot >= 0) p.getInventory().setSelectedSlot(previousSlot);
        previousSlot = -1;
        eating = false;
    }

    private static int bestFoodSlot(LocalPlayer p) {
        int best = -1;
        int bestNutrition = -1;
        for (int i = 0; i < 9; i++) {
            ItemStack stack = p.getInventory().getItem(i);
            if (stack.isEmpty() || AVOID.contains(stack.getItem())) continue;
            FoodProperties food = stack.get(DataComponents.FOOD);
            if (food == null) continue;
            if (food.nutrition() > bestNutrition) {
                bestNutrition = food.nutrition();
                best = i;
            }
        }
        return best;
    }
}
