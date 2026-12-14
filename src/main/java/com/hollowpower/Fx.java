package com.hollowpower;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.particle.DustParticleEffect;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.util.math.Vec3d;
import org.joml.Vector3f;

/** Particle + sound helper. Sob particle "force" mode e pathano hoy jate dur theke o dekha jay. */
final class Fx {
    static final DustParticleEffect BLUE       = dust(0.15f, 0.50f, 1.00f, 1.7f);
    static final DustParticleEffect BLUE_BIG   = dust(0.15f, 0.50f, 1.00f, 3.2f);
    static final DustParticleEffect RED        = dust(1.00f, 0.04f, 0.06f, 1.7f);
    static final DustParticleEffect RED_BIG    = dust(1.00f, 0.04f, 0.06f, 3.2f);
    static final DustParticleEffect PURPLE     = dust(0.62f, 0.10f, 1.00f, 1.7f);
    static final DustParticleEffect PURPLE_BIG = dust(0.62f, 0.10f, 1.00f, 3.2f);
    static final DustParticleEffect VOID       = dust(0.08f, 0.00f, 0.14f, 3.5f);

    private Fx() {}

    private static DustParticleEffect dust(float r, float g, float b, float scale) {
        return new DustParticleEffect(new Vector3f(r, g, b), scale);
    }

    static void spawn(ServerWorld w, ParticleEffect p, double x, double y, double z,
                      int count, double dx, double dy, double dz, double speed) {
        for (ServerPlayerEntity pl : w.getServer().getPlayerManager().getPlayerList()) {
            if (pl.getServerWorld() == w && pl.squaredDistanceTo(x, y, z) < 350.0 * 350.0) {
                w.spawnParticles(pl, p, true, x, y, z, count, dx, dy, dz, speed);
            }
        }
    }

    static void spawn(ServerWorld w, ParticleEffect p, Vec3d c, int count, double spread, double speed) {
        spawn(w, p, c.x, c.y, c.z, count, spread, spread, spread, speed);
    }

    /** Ekta "orb" (gol power ball) = duita dust cloud. */
    static void orb(ServerWorld w, Vec3d c, double r, ParticleEffect small, ParticleEffect big) {
        spawn(w, big, c, 4 + (int) (r * 8), r * 0.25, 0);
        spawn(w, small, c, 8 + (int) (r * 22), r * 0.5, 0);
    }

    static void sound(ServerWorld w, Vec3d c, SoundEvent s, float volume, float pitch) {
        w.playSound((PlayerEntity) null, c.x, c.y, c.z, s, SoundCategory.PLAYERS, volume, pitch);
    }
}
