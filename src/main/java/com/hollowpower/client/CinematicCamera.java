package com.hollowpower.client;

import net.minecraft.client.MinecraftClient;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

import java.util.Random;

/**
 * Auto cinematic camera. Server theke prottek tick e state ase (phase, tick, projectile/impact position, wave radius).
 *  0 LIFT   : niche theke low-angle, uthte thaka character
 *  1 BLUE   : dan pase theke wide shot, bam pase blue orb
 *  2 RED    : samne theke, character er pichone theke red orb berie ashe
 *  3 MERGE  : samne close-up, duita orb mile purple, dui hat samne
 *  4 PURPLE : pase theke hat + orb, shesh e hat er jholok e zoom
 *  5 FLIGHT : projectile er pichone theke follow
 *  6 IMPACT : wide crane shot, wave barle camera dure + upore soriye jay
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

        Vec3d feet = mc.player.getPos();
        Vec3d body = feet.add(0, 1.2, 0);
        Vec3d h = new Vec3d(aim.x, 0, aim.z);
        h = h.lengthSquared() < 1.0E-4 ? new Vec3d(0, 0, 1) : h.normalize();
        Vec3d side = new Vec3d(-h.z, 0, h.x);                 // character er dan dik

        Vec3d camT, lookT;
        double smooth;
        double u;

        switch (phase) {
            case 0 -> {                                       // LIFT
                u = Math.min(1.0, phaseTick / 30.0);
                double ang = MathHelper.lerp(u, 1.35, 0.45);
                double dist = MathHelper.lerp(u, 7.5, 5.5);
                camT = body.add(h.multiply(Math.cos(ang) * dist)).add(side.multiply(Math.sin(ang) * dist))
                        .add(0, MathHelper.lerp(u, -1.0, 0.4), 0);
                lookT = body.add(0, 0.4, 0);
                smooth = 0.12;
                shake = 0.01 + 0.02 * u;
            }
            case 1 -> {                                       // BLUE
                u = Math.min(1.0, phaseTick / 30.0);
                Vec3d blue = body.add(side.multiply(-3.2)).add(h.multiply(1.2));
                camT = body.add(side.multiply(MathHelper.lerp(u, 6.5, 5.0))).add(h.multiply(MathHelper.lerp(u, 5.5, 4.5))).add(0, 0.6, 0);
                lookT = body.lerp(blue, 0.65);
                smooth = 0.10;
                shake = 0.03 + 0.04 * u;
            }
            case 2 -> {                                       // RED
                u = Math.min(1.0, phaseTick / 30.0);
                camT = body.add(h.multiply(MathHelper.lerp(u, 8.0, 6.5))).add(side.multiply(-1.5)).add(0, 1.0, 0);
                lookT = body.add(0, 0.3, 0);
                smooth = 0.10;
                shake = 0.05;
            }
            case 3 -> {                                       // MERGE
                u = Math.min(1.0, phaseTick / 40.0);
                Vec3d center = mc.player.getEyePos().add(aim.multiply(3.4));
                camT = body.add(h.multiply(MathHelper.lerp(u, 7.0, 4.0))).add(side.multiply(0.5)).add(0, 0.7, 0);
                lookT = center;
                smooth = 0.12;
                shake = 0.06 + 0.10 * u;
            }
            case 4 -> {                                       // PURPLE
                Vec3d hand = feet.add(0, 1.35, 0).add(side.multiply(0.4)).add(aim.multiply(0.9));
                Vec3d orb = mc.player.getEyePos().add(aim.multiply(3.4));
                if (phaseTick < 18) {
                    double d = MathHelper.lerp(phaseTick / 18.0, 5.0, 3.5);
                    camT = hand.add(side.multiply(d)).add(aim.multiply(-0.5)).add(0, 0.3, 0);
                    lookT = hand.lerp(orb, 0.5);
                } else {                                      // hat er jholok e zoom
                    camT = hand.add(side.multiply(2.0)).add(aim.multiply(-0.3)).add(0, 0.2, 0);
                    lookT = hand.add(aim.multiply(0.6));
                }
                smooth = 0.2;
                shake = 0.10 + 0.12 * Math.min(1.0, phaseTick / 30.0);
            }
            case 5 -> {                                       // FLIGHT
                camT = anchor.subtract(aim.multiply(11)).add(side.multiply(4)).add(0, 3, 0);
                lookT = anchor.add(aim.multiply(6));
                smooth = 0.35;
                shake = 0.15;
            }
            default -> {                                      // IMPACT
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
