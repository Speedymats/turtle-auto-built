package dev.trtl.modules;

import dev.trtl.TrtlConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.Vec3;

/**
 * Wirft eine Enderperle zur letzten sicheren Position, wenn man ins Void fällt.
 * Flugbahn wird simuliert (Startgeschwindigkeit 1.5, Luftwiderstand 0.99, Gravitation 0.03 pro Tick).
 */
public final class PearlRescue {
    private PearlRescue() {}

    private static Vec3 lastSafe = null;
    private static int cooldown = 0;

    public static boolean tick(Minecraft mc, LocalPlayer p) {
        if (!TrtlConfig.pearlRescue) return false;

        double minY = mc.level.getMinY();

        if (p.onGround() && p.getY() > minY + 10) {
            lastSafe = p.position();
        }
        if (cooldown > 0) {
            cooldown--;
            return false;
        }
        if (lastSafe == null) return false;

        boolean voidRisk = p.getY() < minY + TrtlConfig.voidTriggerAboveMinY && p.getDeltaMovement().y < -0.5;
        if (!voidRisk) return false;

        int slot = findPearlSlot(p);
        if (slot < 0) return false;

        float[] aim = computeAim(p.getEyePosition(), lastSafe.add(0, 1, 0));
        p.getInventory().setSelectedSlot(slot);
        p.setYRot(aim[0]);
        p.setXRot(aim[1]);
        mc.gameMode.useItem(p, InteractionHand.MAIN_HAND);
        cooldown = 30;
        return true;
    }

    private static int findPearlSlot(LocalPlayer p) {
        for (int i = 0; i < 9; i++) {
            if (p.getInventory().getItem(i).is(Items.ENDER_PEARL)) return i;
        }
        return -1;
    }

    /** @return {yaw, pitch} in Grad. Probiert alle Pitch-Winkel und nimmt den mit der besten Landung. */
    private static float[] computeAim(Vec3 from, Vec3 target) {
        double dx = target.x - from.x;
        double dz = target.z - from.z;
        float yaw = (float) Math.toDegrees(Math.atan2(-dx, dz));
        double horizontal = Math.hypot(dx, dz);

        float bestPitch = -45f;
        double bestError = Double.MAX_VALUE;
        for (float pitch = -85f; pitch <= 45f; pitch += 0.5f) {
            double landed = simulateHorizontalDistance(from.y, target.y, pitch);
            if (landed < 0) continue;
            double error = Math.abs(landed - horizontal);
            if (error < bestError) {
                bestError = error;
                bestPitch = pitch;
            }
        }
        return new float[]{yaw, bestPitch};
    }

    /** Horizontale Strecke, bis die Perle wieder auf Zielhöhe sinkt; -1 wenn sie nie ankommt. */
    private static double simulateHorizontalDistance(double startY, double targetY, float pitchDeg) {
        double pitch = Math.toRadians(pitchDeg);
        double vh = Math.cos(pitch) * 1.5;
        double vy = -Math.sin(pitch) * 1.5;
        double h = 0;
        double y = startY;
        for (int t = 0; t < 200; t++) {
            h += vh;
            y += vy;
            vh *= 0.99;
            vy = vy * 0.99 - 0.03;
            if (vy < 0 && y <= targetY) return h;
        }
        return -1;
    }
}
