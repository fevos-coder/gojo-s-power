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

/**
 * Ekta player er "H" use er puro timeline:
 * LIFT (uthe jay) -> BLUE (ek pase blue) -> RED (pichone theke red, pase ashe)
 * -> MERGE (pose + duita mile purple) -> PURPLE (hat samne jholok, launch)
 * -> FLIGHT -> IMPACT (200 block destroy)
 */
final class Ability {
    static final int LIFT = 0, BLUE = 1, RED = 2, MERGE = 3, PURPLE = 4, FLIGHT = 5, IMPACT = 6;

    private static final double ORB_SIDE = 2.8;      // body theke orb er doorotto (pase)

    private final UUID owner;
    private final ServerWorld world;
    private final Vec3d aim;     // H chapar somoy je dike takiye chile
    private final Vec3d fwd;     // horizontal samne
    private final Vec3d right;   // horizontal dan
    private final Vec3d up2;     // aim er lombo
    private final Random rng;
    private final BlockStateParticleEffect debris =
            new BlockStateParticleEffect(ParticleTypes.BLOCK, Blocks.STONE.getDefaultState());

    int phase = LIFT;
    private int phaseTick = 0;
    private int pose = 0;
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
            clearPose();
            if (p != null) sendState(p, false);
            return true;
        }
        switch (phase) {
            case LIFT -> lift(p);
            case BLUE -> blue(p);
            case RED -> red(p);
            case MERGE -> merge(p);
            case PURPLE -> purple(p);
            case FLIGHT -> flight(p);
            default -> {
                return impactStep(valid ? p : null);
            }
        }
        sendState(p, true);
        return false;
    }

    // ------------------------------------------------------------------ 0 LIFT
    private void lift(ServerPlayerEntity p) {
        int t = phaseTick++;
        setPose(1);
        hold(p, t < 22 ? 0.12 : 0.0);                          // haoa te uthe jay, tarpor hover
        Vec3d body = body(p);
        if (t < 22) Fx.spawn(world, ParticleTypes.POOF, p.getX(), p.getY() + 0.1, p.getZ(), 6, 0.9, 0.05, 0.9, 0.05);
        Fx.spawn(world, ParticleTypes.END_ROD, body, 3, 0.9, 0.02);
        if (t % 10 == 0) Fx.sound(world, body, SoundEvents.BLOCK_BEACON_AMBIENT, 3f, 0.6f + t * 0.01f);
        if (t >= HollowConfig.LIFT_TICKS) next(BLUE);
    }

    // ------------------------------------------------------------------ 1 BLUE
    private void blue(ServerPlayerEntity p) {
        int t = phaseTick++;
        setPose(1);
        hold(p, 0.0);
        double u = Math.min(1.0, t / (double) HollowConfig.BLUE_TICKS);
        Vec3d b = bluePos(body(p));
        double r = 0.2 + 1.0 * u;
        Fx.orb(world, b, r, Fx.BLUE, Fx.BLUE_BIG);
        Fx.spawn(world, ParticleTypes.SOUL_FIRE_FLAME, b, 4, 1.4, 0.05);
        Fx.spawn(world, ParticleTypes.PORTAL, b, 8, 1.8, 0.7);          // charo dik theke tane
        spiral(b, 1.0 + 0.6 * (1 - u), t, Fx.BLUE, Fx.BLUE_BIG);
        if (t == 0) Fx.sound(world, b, SoundEvents.BLOCK_BEACON_POWER_SELECT, 4f, 1.4f);
        if (t % 8 == 0) Fx.sound(world, b, SoundEvents.BLOCK_BEACON_AMBIENT, 3f, 1.2f);
        if (t >= HollowConfig.BLUE_TICKS) next(RED);
    }

    // ------------------------------------------------------------------ 2 RED
    private void red(ServerPlayerEntity p) {
        int t = phaseTick++;
        setPose(1);
        hold(p, 0.0);
        double u = Math.min(1.0, t / (double) HollowConfig.RED_TICKS);
        double e = u * u * (3 - 2 * u);
        Vec3d body = body(p);
        Vec3d b = bluePos(body);
        Vec3d rd = redPos(body, e);                              // pichone theke ghure pase
        Fx.orb(world, b, 1.2, Fx.BLUE, Fx.BLUE_BIG);
        Fx.spawn(world, ParticleTypes.SOUL_FIRE_FLAME, b, 3, 1.2, 0.05);

        double r = 0.2 + 1.0 * u;
        Fx.orb(world, rd, r, Fx.RED, Fx.RED_BIG);
        Fx.spawn(world, Fx.RED_BIG, rd.subtract(fwd.multiply(0.3)), 6, 0.6, 0);   // ghurar somoy lej
        Fx.spawn(world, ParticleTypes.PORTAL, rd, 8, 1.8, 0.7);
        spiral(rd, 1.0 + 0.6 * (1 - u), t, Fx.RED, Fx.RED_BIG);
        if (t == 0) {
            Fx.sound(world, rd, SoundEvents.ENTITY_ENDERMAN_TELEPORT, 4f, 0.5f);
            Fx.spawn(world, ParticleTypes.ELECTRIC_SPARK, rd, 24, 1.0, 0.5);
        }
        if (t % 8 == 0) Fx.sound(world, rd, SoundEvents.BLOCK_BEACON_AMBIENT, 3f, 0.7f);
        if (t >= HollowConfig.RED_TICKS) next(MERGE);
    }

    // ------------------------------------------------------------------ 3 MERGE
    private void merge(ServerPlayerEntity p) {
        int t = phaseTick++;
        setPose(1);                                              // dui hat chest e jora (Gojo pose)
        hold(p, 0.0);
        int T = HollowConfig.MERGE_TICKS;
        double u = Math.min(1.0, t / (double) T);
        double e = u * u * (3 - 2 * u);

        Vec3d body = body(p);
        Vec3d center = p.getEyePos().add(aim.multiply(3.0));
        Vec3d bp = bluePos(body).lerp(center, e);
        Vec3d rp = redPos(body, 1.0).lerp(center, e);
        double r = 1.2;
        Fx.orb(world, bp, r, Fx.BLUE, Fx.BLUE_BIG);
        Fx.orb(world, rp, r, Fx.RED, Fx.RED_BIG);
        Fx.spawn(world, ParticleTypes.SOUL_FIRE_FLAME, bp, 3, 1.0, 0.05);
        if (u > 0.8) {                                           // mishe purple hoye jay
            Fx.orb(world, center, 0.8 + 1.0 * u, Fx.PURPLE, Fx.PURPLE_BIG);
        }
        spiral(center, 2.4 - 1.6 * u, t, Fx.BLUE, Fx.RED);
        Fx.spawn(world, ParticleTypes.ELECTRIC_SPARK, center, 6, 1.2, 0.3);
        if (t % 6 == 0) Fx.sound(world, center, SoundEvents.ENTITY_WARDEN_SONIC_CHARGE, 2f, 0.8f + 0.5f * (float) u);

        if (t >= T) {
            Fx.sound(world, center, SoundEvents.BLOCK_BEACON_ACTIVATE, 5f, 1.6f);
            Fx.spawn(world, ParticleTypes.FLASH, center, 2, 0.3, 0);
            next(PURPLE);
        }
    }

    // ------------------------------------------------------------------ 4 PURPLE
    private void purple(ServerPlayerEntity p) {
        int t = phaseTick++;
        int T = HollowConfig.PURPLE_TICKS;
        boolean glint = t >= T - 12;
        setPose(glint ? 3 : 2);                                  // age hat mukher kache tola, tarpor samne extend
        hold(p, 0.0);
        double u = Math.min(1.0, t / (double) T);

        Vec3d center = p.getEyePos().add(aim.multiply(3.0));
        double r = 1.0 + 0.9 * u;
        Fx.orb(world, center, r, Fx.PURPLE, Fx.PURPLE_BIG);
        Fx.orb(world, center, r * 0.6, Fx.VOID, Fx.VOID);
        spiral(center, r + 0.8, t, Fx.RED, Fx.BLUE);             // lal + neel ghurche
        Fx.spawn(world, ParticleTypes.ELECTRIC_SPARK, center, 8, r, 0.3);
        if (t % 5 == 0) Fx.sound(world, center, SoundEvents.BLOCK_BEACON_AMBIENT, 4f, 0.5f + (float) u);

        if (glint) {                                             // hat er samne alor jholok + bijli
            Vec3d tip = handTip(p);
            Vec3d shoulder = p.getPos().add(0, 1.4, 0).add(right.multiply(0.35));
            int k = t - (T - 12);
            Fx.spawn(world, ParticleTypes.END_ROD, tip, 4 + k, 0.25, 0.06);
            Fx.spawn(world, Fx.PURPLE_BIG, tip, 6, 0.2, 0);
            Fx.spawn(world, ParticleTypes.ELECTRIC_SPARK, tip, 10, 0.3, 0.6);
            for (int i = 0; i < 8; i++) {                        // hat theke sharir porjonto bijli
                Vec3d pt = shoulder.lerp(tip, rng.nextDouble()).add(
                        (rng.nextDouble() - 0.5) * 0.5, (rng.nextDouble() - 0.5) * 0.5, (rng.nextDouble() - 0.5) * 0.5);
                Fx.spawn(world, ParticleTypes.ELECTRIC_SPARK, pt, 1, 0.05, 0.1);
            }
            if (k == 6 || k == 11) Fx.spawn(world, ParticleTypes.FLASH, tip.add(aim.multiply(0.4)), 1, 0, 0);
            if (k == 6) Fx.sound(world, tip, SoundEvents.ENTITY_FIREWORK_ROCKET_TWINKLE, 5f, 1.5f);
        }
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

    // ------------------------------------------------------------------ 5 FLIGHT
    private void flight(ServerPlayerEntity p) {
        phaseTick++;
        setPose(3);
        hold(p, 0.0);
        Vec3d from = proj;
        Vec3d to = from.add(aim.multiply(HollowConfig.PROJECTILE_SPEED));
        BlockHitResult hit = world.raycast(new RaycastContext(from, to,
                RaycastContext.ShapeType.COLLIDER, RaycastContext.FluidHandling.NONE, p));
        boolean blocked = hit.getType() == HitResult.Type.BLOCK;
        Vec3d end = blocked ? hit.getPos() : to;

        for (int i = 0; i < 4; i++) {                            // lej (trail)
            Vec3d c = from.lerp(end, i / 4.0);
            boolean red = (i & 1) == 0;
            Fx.orb(world, c, 1.2, red ? Fx.RED : Fx.BLUE, red ? Fx.RED_BIG : Fx.BLUE_BIG);
        }
        Fx.orb(world, end, 1.9, Fx.PURPLE, Fx.PURPLE_BIG);
        Fx.orb(world, end, 1.2, Fx.VOID, Fx.VOID);               // kalo core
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

    // ------------------------------------------------------------------ 6 IMPACT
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
        Fx.spawn(world, Fx.RED_BIG, impact, 200, 7, 0);
        Fx.spawn(world, Fx.BLUE_BIG, impact, 200, 7, 0);
        Fx.spawn(world, ParticleTypes.EXPLOSION, impact, 300, 10, 0);
    }

    private boolean impactStep(ServerPlayerEntity p) {
        int t = phaseTick++;
        wave.step();
        double r = wave.radius();
        boolean done = wave.done();

        for (int i = 0; i < 10; i++) {                           // wave er samner ring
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
        for (int k = 0; k < 5; k++) {                            // majhkhane akashe uthe jawa pillar
            double y = impact.y + rng.nextDouble() * 90;
            Fx.spawn(world, k % 2 == 0 ? Fx.PURPLE_BIG : Fx.RED_BIG, impact.x, y, impact.z, 8, 2.5, 4.0, 2.5, 0);
        }
        if (t % 8 == 0) {
            double a = rng.nextDouble() * Math.PI * 2;
            Vec3d at = new Vec3d(impact.x + Math.cos(a) * r, impact.y, impact.z + Math.sin(a) * r);
            Fx.sound(world, at, SoundEvents.ENTITY_GENERIC_EXPLODE, 8f, 0.5f);
        }
        if (t % 3 == 0) purge(r);
        if (t == 40 || done) clearPose();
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
    private void next(int newPhase) {
        phase = newPhase;
        phaseTick = 0;
    }

    private Vec3d body(ServerPlayerEntity p) {
        return p.getPos().add(0, 1.4, 0);
    }

    /** Blue orb: character er bam pase. */
    private Vec3d bluePos(Vec3d body) {
        return body.add(right.multiply(-ORB_SIDE)).add(fwd.multiply(0.8));
    }

    /** Red orb: u=0 e pichone, u=1 e dan pase. Majhe ghure ashe. */
    private Vec3d redPos(Vec3d body, double u) {
        double a = Math.PI - (Math.PI / 2) * u;
        Vec3d dir = fwd.multiply(Math.cos(a)).add(right.multiply(Math.sin(a)));
        return body.add(dir.multiply(ORB_SIDE)).add(fwd.multiply(0.8 * u));
    }

    /** Dan hater agha (approximate). */
    private Vec3d handTip(ServerPlayerEntity p) {
        return p.getPos().add(0, 1.35, 0).add(right.multiply(0.4)).add(aim.multiply(0.9));
    }

    private void spiral(Vec3d c, double radius, int t, ParticleEffect a, ParticleEffect b) {
        for (int i = 0; i < 8; i++) {
            double ang = t * 0.5 + i * Math.PI / 4;
            Vec3d pt = c.add(right.multiply(Math.cos(ang) * radius)).add(up2.multiply(Math.sin(ang) * radius));
            Fx.spawn(world, (i & 1) == 0 ? a : b, pt, 1, 0, 0);
        }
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
        if (protect) {                                           // crater e poreo caster na more
            p.addStatusEffect(new StatusEffectInstance(StatusEffects.SLOW_FALLING, 600, 0, false, false, false));
            p.addStatusEffect(new StatusEffectInstance(StatusEffects.RESISTANCE, 300, 4, false, false, false));
        }
    }

    /** Character er hat er pose sobar client e pathay (jate onno player rao dekhte pay). */
    private void setPose(int id) {
        if (id == pose) return;
        pose = id;
        for (ServerPlayerEntity pl : world.getServer().getPlayerManager().getPlayerList()) {
            if (pl.getServerWorld() != world) continue;
            try {
                PacketByteBuf buf = PacketByteBufs.create();
                buf.writeUuid(owner);
                buf.writeByte(id);
                ServerPlayNetworking.send(pl, HollowPowerMod.POSE_PACKET, buf);
            } catch (Exception ignored) {
                // player disconnect hocche, ignore
            }
        }
    }

    void clearPose() {
        setPose(0);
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
