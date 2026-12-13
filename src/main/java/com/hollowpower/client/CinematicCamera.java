package com.hollowpower.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

import java.util.Random;

/**
 * Auto cinematic camera. Server theke prottek tick e state ase (phase, projectile/impact position, wave radius).
 * Phase onujayi alada alada "shot" e camera smooth bhabe ghure/dour dey:
 *  0 CHARGE : nicher low angle theke orbit kore uthte thaka character ke dekhay
 *  1 MERGE  : pase theke close-up, duita orb merge howa
 *  2 FLIGHT : projectile er pichone theke follow
 *  3 IMPACT : pase theke wide crane shot, wave jotoi barbe camera totoi dure + upore soriye jabe
 */
public final class CinematicCamera {
    public record Frame(double x, double y, double z, float yaw, float pitch) {}

    private static final Random RNG = new Random();

    private static boolean active = false;
    private static boolean skipped = false;
    private static boolean savedHud = false;

    private static int phase, phaseTick;
    private static Vec3d anchor = Vec3d.ZERO;
    private static Vec3d aim = new Vec3d(0, 0, 1);
    private static float wave;

    private static Vec3d pos, prevPos, look, prevLook;
    private static double shake;

    private CinematicCamera() {}

    public static boolean isActive() { return active; }

    public static boolean isReady() { return active && pos != null; }

    public static void onState(MinecraftClient mc, int ph, int tick, Vec3d a, Vec3d aimDir, float w, boolean cinematic) {
        if (ph == 0 && tick <= 1) skipped = false;           // notun ability = camera abar chalu
        if (!cinematic) { stop(mc); return; }
        if (skipped || mc.player == null) return;
        if (!active) start(mc);
        phase = ph;
        phaseTick = tick;
        anchor = a;
        aim = aimDir;
        wave = w;
    }

    private static void start(MinecraftClient mc) {
        active = true;
        pos = null;
        savedHud = mc.options.hudHidden;
        mc.options.hudHidden = true;
    }

    public static void stop(MinecraftClient mc) {
        if (!active) return;
        active = false;
        pos = null;
        shake = 0;
        mc.options.hudHidden = savedHud;
    }

    /** Player H chepe camera skip korte chaile. */
    public static void skip(MinecraftClient mc) {
        skipped = true;
        stop(mc);
    }

    public static void tick(MinecraftClient mc) {
        if (!active) return;
        if (mc.player == null) { stop(mc); return; }

        Vec3d subject = mc.player.getPos().add(0, 1.0, 0);
        Vec3d h = new Vec3d(aim.x, 0, aim.z);
        h = h.lengthSquared() < 1.0E-4 ? new Vec3d(0, 0, 1) : h.normalize();
        Vec3d side = new Vec3d(-h.z, 0, h.x);

        Vec3d camT, lookT;
        double smooth;

        switch (phase) {
            case 0 -> {                                       // CHARGE: low-angle orbit
                double u = Math.min(1.0, phaseTick / 70.0);
                double ang = MathHelper.lerp(u, 1.35, 0.45);
                double dist = MathHelper.lerp(u, 7.5, 5.0);
                camT = subject.add(h.multiply(Math.cos(ang) * dist)).add(side.multiply(Math.sin(ang) * dist))
                        .add(0, MathHelper.lerp(u, -0.9, 0.6), 0);
                lookT = subject.add(0, 0.5, 0);
                smooth = 0.12;
                shake = 0.01 + 0.03 * u;
            }
            case 1 -> {                                       // MERGE: side close-up
                double u = Math.min(1.0, phaseTick / 40.0);
                double dist = MathHelper.lerp(u, 7.0, 4.0);
                Vec3d orb = mc.player.getEyePos().add(aim.multiply(3.2));
                camT = subject.add(side.multiply(dist)).add(h.multiply(1.5)).add(0, 0.9 - 0.4 * u, 0);
                lookT = orb;
                smooth = 0.15;
                shake = 0.05 + 0.12 * u;
            }
            case 2 -> {                                       // FLIGHT: projectile ke follow
                camT = anchor.subtract(aim.multiply(11)).add(side.multiply(4)).add(0, 3, 0);
                lookT = anchor.add(aim.multiply(6));
                smooth = 0.35;
                shake = 0.15;
            }
            default -> {                                      // IMPACT: wide crane shot
                double dist = Math.min(40 + wave * 0.65, 110);
                double up = Math.min(14 + wave * 0.35, 70);
                camT = anchor.add(side.multiply(dist)).subtract(h.multiply(10)).add(0, up, 0);
                lookT = anchor.add(0, 5 + Math.min(wave * 0.1, 12), 0);
                smooth = 0.07;
                shake = Math.max(0.0, 1.0 - phaseTick / 80.0) * 0.9;
            }
        }

        if (pos == null) {
            pos = camT; look = lookT;
            prevPos = pos; prevLook = look;
        } else {
            prevPos = pos; prevLook = look;
            pos = pos.lerp(camT, smooth);
            look = look.lerp(lookT, smooth);
        }
    }

    public static Frame frame(float td) {
        Vec3d p = prevPos.lerp(pos, td);
        Vec3d l = prevLook.lerp(look, td);
        double s = shake;
        if (s > 0) {
            p = p.add((RNG.nextDouble() - 0.5) * s, (RNG.nextDouble() - 0.5) * s, (RNG.nextDouble() - 0.5) * s);
        }
        Vec3d d = l.subtract(p);
        double horiz = Math.sqrt(d.x * d.x + d.z * d.z);
        float yaw = (float) (Math.toDegrees(Math.atan2(d.z, d.x)) - 90.0);
        float pitch = (float) -Math.toDegrees(Math.atan2(d.y, horiz));
        if (s > 0) {
            yaw += (float) ((RNG.nextDouble() - 0.5) * s * 4);
            pitch += (float) ((RNG.nextDouble() - 0.5) * s * 4);
        }
        return new Frame(p.x, p.y, p.z, yaw, pitch);
    }
}
