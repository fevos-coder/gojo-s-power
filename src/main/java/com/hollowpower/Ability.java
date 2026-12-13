package com.hollowpower;

import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.network.PacketByteBuf;
import net.minecraft.particle.BlockStateParticleEffect;
import net.minecraft.particle.ParticleEffect;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.Text;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.RaycastContext;

import java.util.UUID;

/** Ekta player er ekta "H" use er puro timeline: CHARGE -> MERGE -> FLIGHT -> IMPACT. */
final class Ability {
    static final int CHARGE = 0, MERGE = 1, FLIGHT = 2, IMPACT = 3;

    private final UUID owner;
    private final ServerWorld world;
    private final Vec3d aim;     // H chapar somoy je dike takiye chile
    private final Vec3d fwd;     // horizontal samne
    private final Vec3d right;   // horizontal dan
    private final Vec3d up2;     // aim er lombo
    private final Random rng;
    private final BlockStateParticleEffect debris =
            new BlockStateParticleEffect(ParticleTypes.BLOCK, Blocks.STONE.getDefaultState());

    int phase = CHARGE;
    private int phaseTick = 0;
    private Vec3d proj = Vec3d.ZERO;
    private Vec3d impact = Vec3d.ZERO;
    private double traveled = 0;
    private Shockwave wave;
    private boolean released = false;

    Ability(ServerPlayerEntity p) {
        this.owner = p.getUuid();
        this.world = p.getServerWorld();
        this.rng = world.random;
        this.aim = p.getRotationVec(1.0f).normalize();
        double yr = Math.toRadians(p.getYaw());
        this.fwd = new Vec3d(-Math.sin(yr), 0, Math.cos(yr));
        this.right = new Vec3d(-Math.cos(yr), 0, -Math.sin(yr));
        this.up2 = aim.crossProduct(right).normalize();

        p.setNoGravity(true);
        p.sendMessage(Text.literal("\u00a7dHollow Power"), true);
        Fx.sound(world, p.getPos(), SoundEvents.BLOCK_BEACON_ACTIVATE, 4f, 0.6f);
        Fx.spawn(world, ParticleTypes.POOF, p.getX(), p.getY() + 0.1, p.getZ(), 80, 1.2, 0.1, 1.2, 0.15);
    }

    /** @return true hole ability shesh, manager remove korbe */
    boolean tick(MinecraftServer server) {
        ServerPlayerEntity p = server.getPlayerManager().getPlayer(owner);
        boolean valid = p != null && p.isAlive() && p.getServerWorld() == world;

        if (phase != IMPACT && !valid) {          // morlo / dimension change / disconnect
            release(p, false);
            if (p != null) sendState(p, false);
            return true;
        }
        switch (phase) {
            case CHARGE -> charge(p);
            case MERGE -> merge(p);
            case FLIGHT -> flight(p);
            default -> {
                return impactStep(valid ? p : null);
            }
        }
        sendState(p, true);
        return false;
    }

    // ------------------------------------------------------------------ CHARGE
    private void charge(ServerPlayerEntity p) {
        int t = phaseTick++;
        hold(p, t < 24 ? 0.11 : 0.0);                       // haoa te uthe jabe, tarpor hover
        Vec3d eye = p.getEyePos();
        double u = t / (double) HollowConfig.CHARGE_TICKS;
        double r = 0.2 + 0.5 * u;

        Vec3d red = hand(eye, -1);                            // bam hat = red
        Vec3d pur = hand(eye, 1);                             // dan hat = purple
        Fx.orb(world, red, r, Fx.RED, Fx.RED_BIG);
        Fx.orb(world, pur, r, Fx.PURPLE, Fx.PURPLE_BIG);
        Fx.spawn(world, ParticleTypes.PORTAL, red, 6, 1.6, 0.6);
        Fx.spawn(world, ParticleTypes.PORTAL, pur, 6, 1.6, 0.6);
        if (t % 4 == 0) {
            Fx.spawn(world, ParticleTypes.ELECTRIC_SPARK, red, 4, 0.5, 0.2);
            Fx.spawn(world, ParticleTypes.ELECTRIC_SPARK, pur, 4, 0.5, 0.2);
        }
        if (t < 24) Fx.spawn(world, ParticleTypes.POOF, p.getX(), p.getY() + 0.1, p.getZ(), 6, 0.9, 0.05, 0.9, 0.05);
        if (t % 14 == 0) Fx.sound(world, eye, SoundEvents.BLOCK_BEACON_AMBIENT, 3f, 0.6f + (float) u);

        if (t >= HollowConfig.CHARGE_TICKS) {
            phase = MERGE;
            phaseTick = 0;
        }
    }

    // ------------------------------------------------------------------ MERGE
    private void merge(ServerPlayerEntity p) {
        int t = phaseTick++;
        hold(p, 0.0);
        int T = HollowConfig.MERGE_TICKS;
        double u = Math.min(1.0, t / (double) T);
        double e = u * u * (3 - 2 * u);

        Vec3d eye = p.getEyePos();
        Vec3d center = eye.add(aim.multiply(3.2));
        Vec3d red = hand(eye, -1).lerp(center, e);
        Vec3d pur = hand(eye, 1).lerp(center, e);
        double r = 0.7 + 0.5 * u;
        Fx.orb(world, red, r, Fx.RED, Fx.RED_BIG);
        Fx.orb(world, pur, r, Fx.PURPLE, Fx.PURPLE_BIG);
        if (u > 0.6) Fx.orb(world, center, 0.8 + 1.0 * u, Fx.VOID, Fx.VOID);

        double ringR = 2.4 - 1.6 * u;                         // spiral jeta bhitore dhuke
        for (int i = 0; i < 8; i++) {
            double a = t * 0.55 + i * Math.PI / 4;
            Vec3d pt = center.add(right.multiply(Math.cos(a) * ringR)).add(up2.multiply(Math.sin(a) * ringR));
            Fx.spawn(world, (i & 1) == 0 ? Fx.RED : Fx.PURPLE, pt, 1, 0, 0);
            if ((i & 3) == 0) Fx.spawn(world, ParticleTypes.END_ROD, pt, 1, 0.05, 0.02);
        }
        Fx.spawn(world, ParticleTypes.ELECTRIC_SPARK, center, 6, 1.2, 0.3);
        if (t % 6 == 0) Fx.sound(world, center, SoundEvents.ENTITY_WARDEN_SONIC_CHARGE, 2f, 0.8f + 0.5f * (float) u);

        if (t >= T) launch(center);
    }

    private void launch(Vec3d center) {
        phase = FLIGHT;
        phaseTick = 0;
        proj = center;
        Fx.sound(world, center, SoundEvents.ENTITY_WARDEN_SONIC_BOOM, 8f, 0.7f);
        Fx.sound(world, center, SoundEvents.ENTITY_GENERIC_EXPLODE, 6f, 0.6f);
        Fx.spawn(world, ParticleTypes.FLASH, center, 3, 0.3, 0);
        Fx.spawn(world, ParticleTypes.EXPLOSION_EMITTER, center, 1, 0, 0);
    }

    // ------------------------------------------------------------------ FLIGHT
    private void flight(ServerPlayerEntity p) {
        phaseTick++;
        hold(p, 0.0);
        Vec3d from = proj;
        Vec3d to = from.add(aim.multiply(HollowConfig.PROJECTILE_SPEED));
        BlockHitResult hit = world.raycast(new RaycastContext(from, to,
                RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, p));
        boolean blocked = hit.getType() == HitResult.Type.BLOCK;
        Vec3d end = blocked ? hit.getPos() : to;

        for (int i = 0; i < 4; i++) {                         // lej (trail)
            Vec3d c = from.lerp(end, i / 4.0);
            boolean red = (i & 1) == 0;
            Fx.orb(world, c, 1.2, red ? Fx.RED : Fx.PURPLE, red ? Fx.RED_BIG : Fx.PURPLE_BIG);
        }
        Fx.orb(world, end, 1.8, Fx.VOID, Fx.VOID);            // kalo core
        Fx.spawn(world, ParticleTypes.ELECTRIC_SPARK, end, 14, 1.4, 0.3);
        Fx.spawn(world, ParticleTypes.END_ROD, end, 4, 1.0, 0.1);
        if (phaseTick % 4 == 0) Fx.sound(world, end, SoundEvents.BLOCK_BEACON_AMBIENT, 6f, 0.5f);

        if (end.distanceTo(p.getPos()) > 8) Shockwave.carve(world, BlockPos.ofFloored(end), 3);

        traveled += from.distanceTo(end);
        proj = end;
        if (blocked || traveled >= HollowConfig.MAX_RANGE
                || !Shockwave.loaded(world, (int) Math.floor(to.x), (int) Math.floor(to.z))) {
            explode(p);
        }
    }

    // ------------------------------------------------------------------ IMPACT
    private void explode(ServerPlayerEntity p) {
        phase = IMPACT;
        phaseTick = 0;
        impact = proj;
        wave = new Shockwave(world, BlockPos.ofFloored(impact));
        release(p, true);

        Fx.sound(world, impact, SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, 40f, 0.5f);
        Fx.sound(world, impact, SoundEvents.ENTITY_GENERIC_EXPLODE, 40f, 0.4f);
        Fx.sound(world, impact, SoundEvents.ENTITY_WITHER_DEATH, 20f, 0.5f);
        for (int i = 0; i < 8; i++) {
            Vec3d o = impact.add((rng.nextDouble() - 0.5) * 10, rng.nextDouble() * 4, (rng.nextDouble() - 0.5) * 10);
            Fx.spawn(world, ParticleTypes.EXPLOSION_EMITTER, o, 1, 0, 0);
        }
        Fx.spawn(world, ParticleTypes.FLASH, impact, 12, 5, 0);
        Fx.spawn(world, ParticleTypes.SONIC_BOOM, impact, 1, 0, 0);
        Fx.spawn(world, Fx.VOID, impact, 500, 6, 0);
        Fx.spawn(world, Fx.PURPLE_BIG, impact, 300, 7, 0);
        Fx.spawn(world, Fx.RED_BIG, impact, 300, 7, 0);
        Fx.spawn(world, ParticleTypes.EXPLOSION, impact, 300, 10, 0);
    }

    private boolean impactStep(ServerPlayerEntity p) {
        int t = phaseTick++;
        wave.step();
        double r = wave.radius();
        boolean done = wave.done();

        for (int i = 0; i < 10; i++) {                        // wave er samner ring
            double a = rng.nextDouble() * Math.PI * 2;
            double px = impact.x + Math.cos(a) * r;
            double pz = impact.z + Math.sin(a) * r;
            double py = impact.y + rng.nextDouble() * 8 - 2;
            ParticleEffect fx = i % 3 == 0 ? Fx.RED_BIG : (i % 3 == 1 ? Fx.PURPLE_BIG : Fx.VOID);
            Fx.spawn(world, fx, px, py, pz, 10, 2.5, 3.0, 2.5, 0);
            if (i % 2 == 0) Fx.spawn(world, ParticleTypes.EXPLOSION, px, py, pz, 1, 0.5, 0.5, 0.5, 0);
            if (i % 3 == 0) Fx.spawn(world, debris, px, py, pz, 14, 1.5, 1.0, 1.5, 0.9);
            if (i % 4 == 0) Fx.spawn(world, ParticleTypes.ELECTRIC_SPARK, px, py, pz, 8, 2, 3, 2, 0.4);
        }
        for (int k = 0; k < 5; k++) {                         // majhkhane akashe uthe jawa pillar
            double y = impact.y + rng.nextDouble() * 90;
            Fx.spawn(world, k % 2 == 0 ? Fx.PURPLE_BIG : Fx.RED_BIG, impact.x, y, impact.z, 8, 2.5, 4.0, 2.5, 0);
        }
        if (t % 8 == 0) {
            double a = rng.nextDouble() * Math.PI * 2;
            Vec3d at = new Vec3d(impact.x + Math.cos(a) * r, impact.y, impact.z + Math.sin(a) * r);
            Fx.sound(world, at, SoundEvents.ENTITY_GENERIC_EXPLODE, 8f, 0.5f);
        }
        if (t % 3 == 0) purge(r);
        if (done) purge(HollowConfig.RADIUS);

        if (p != null) sendState(p, t < HollowConfig.CAMERA_IMPACT_TICKS && !done);
        return done;
    }

    /** Wave jotodur gese tar bhitore thaka sob entity (caster bade) mere fele. */
    private void purge(double r) {
        double R = HollowConfig.RADIUS;
        Box box = new Box(impact.x - r, world.getBottomY(), impact.z - r, impact.x + r, world.getTopY(), impact.z + r);
        Entity caster = world.getEntity(owner);
        for (Entity e : world.getOtherEntities(caster, box)) {
            double dx = e.getX() - impact.x, dz = e.getZ() - impact.z;
            if (dx * dx + dz * dz > r * r) continue;
            if (e.squaredDistanceTo(impact) > R * R) continue;
            if (e instanceof PlayerEntity pl) {
                if (pl.isSpectator() || pl.isCreative()) continue;
                pl.kill();
            } else if (e instanceof LivingEntity le) {
                le.kill();
            } else {
                e.discard();
            }
        }
    }

    // ------------------------------------------------------------------ helpers
    private Vec3d hand(Vec3d eye, int side) {
        return eye.add(right.multiply(side * 1.1)).add(fwd.multiply(0.8)).add(0, -0.5, 0);
    }

    private void hold(ServerPlayerEntity p, double vy) {
        p.setVelocity(0, vy, 0);
        p.velocityModified = true;
        p.fallDistance = 0;
    }

    void release(ServerPlayerEntity p, boolean protect) {
        if (released) return;
        released = true;
        if (p == null) return;
        p.setNoGravity(false);
        p.fallDistance = 0;
        if (protect) {                                         // crater e poreo caster na more
            p.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOW_FALLING, 600, 0, false, false, false));
            p.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 300, 4, false, false, false));
        }
    }

    /** Client er camera ke state pathay. */
    private void sendState(ServerPlayerEntity p, boolean cinematic) {
        PacketByteBuf buf = PacketByteBufs.create();
        Vec3d a = phase == IMPACT ? impact : proj;
        buf.writeByte(phase);
        buf.writeInt(phaseTick);
        buf.writeDouble(a.x);
        buf.writeDouble(a.y);
        buf.writeDouble(a.z);
        buf.writeFloat((float) aim.x);
        buf.writeFloat((float) aim.y);
        buf.writeFloat((float) aim.z);
        buf.writeFloat(wave == null ? 0f : (float) wave.radius());
        buf.writeBoolean(cinematic);
        ServerPlayNetworking.send(p, HollowPowerMod.STATE_PACKET, buf);
    }
}
