package com.hollowpower;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.util.math.BlockPos;

import java.util.Arrays;

/**
 * Impact point theke bahire expand howa wave. Prottek column (x,z) center theke dur onujayi
 * ekta ekta kore, sphere er moddhe thaka sob block ke air kore dey.
 * Time-sliced: ek tick e sudhu WAVE_NANOS_PER_TICK porjonto kaj kore, tai server hang hoy na.
 */
final class Shockwave {
    private static long[] cache;
    private static int cacheR = -1;

    private final ServerWorld world;
    private final BlockPos center;
    private final long[] cols;
    private int idx = 0;
    private double radius = 0;

    Shockwave(ServerWorld world, BlockPos center) {
        this.world = world;
        this.center = center;
        this.cols = columns();
    }

    /** (dx,dz) column list, center theke doorotto onujayi sorted. key = d2<<20 | (dx+R)<<10 | (dz+R) */
    private static synchronized long[] columns() {
        int R = HollowConfig.RADIUS;
        if (cache == null || cacheR != R) {
            long[] arr = new long[(2 * R + 1) * (2 * R + 1)];
            int n = 0;
            for (int dx = -R; dx <= R; dx++) {
                for (int dz = -R; dz <= R; dz++) {
                    int d2 = dx * dx + dz * dz;
                    if (d2 > R * R) continue;
                    arr[n++] = ((long) d2 << 20) | ((long) (dx + R) << 10) | (long) (dz + R);
                }
            }
            arr = Arrays.copyOf(arr, n);
            Arrays.sort(arr);
            cache = arr;
            cacheR = R;
        }
        return cache;
    }

    double radius() { return radius; }

    boolean done() { return idx >= cols.length; }

    void step() {
        final int R = HollowConfig.RADIUS;
        final int bottom = world.getBottomY();
        final int top = world.getTopY();
        final long deadline = System.nanoTime() + HollowConfig.WAVE_NANOS_PER_TICK;
        BlockPos.Mutable m = new BlockPos.Mutable();
        int lastCx = Integer.MIN_VALUE, lastCz = Integer.MIN_VALUE;
        boolean chunkOk = false;
        int n = 0;

        while (idx < cols.length) {
            long key = cols[idx++];
            int d2 = (int) (key >>> 20);
            int x = center.getX() + (int) ((key >>> 10) & 1023L) - R;
            int z = center.getZ() + (int) (key & 1023L) - R;
            radius = Math.sqrt(d2);

            int cx = x >> 4, cz = z >> 4;
            if (cx != lastCx || cz != lastCz) {
                lastCx = cx;
                lastCz = cz;
                chunkOk = world.getChunkManager().getWorldChunk(cx, cz) != null;   // unloaded chunk skip
            }
            if (chunkOk) {
                int dy = (int) Math.sqrt((double) R * R - d2);
                int yMax = Math.min(top - 1, center.getY() + dy);
                int yMin = Math.max(bottom, center.getY() - dy);
                for (int y = yMax; y >= yMin; y--) {
                    m.set(x, y, z);
                    remove(world, m);
                }
            }
            if ((++n & 3) == 0 && System.nanoTime() > deadline) break;
        }
    }

    static boolean remove(ServerWorld w, BlockPos.Mutable m) {
        BlockState s = w.getBlockState(m);
        if (s.isAir()) return false;
        if (!HollowConfig.DESTROY_UNBREAKABLE && s.getHardness(w, m) < 0) return false;
        if (s.hasBlockEntity()) w.removeBlockEntity(m);   // chest er item drop hoye lag na hok
        // NOTIFY_LISTENERS: client ke pathao. FORCE_STATE: neighbour update/physics off.
        return w.setBlockState(m, Blocks.AIR.getDefaultState(), Block.NOTIFY_LISTENERS | Block.FORCE_STATE);
    }

    /** Projectile jawar pothe tunnel kate. */
    static void carve(ServerWorld w, BlockPos c, int r) {
        BlockPos.Mutable m = new BlockPos.Mutable();
        for (int x = -r; x <= r; x++) {
            for (int z = -r; z <= r; z++) {
                if (!loaded(w, c.getX() + x, c.getZ() + z)) continue;
                for (int y = -r; y <= r; y++) {
                    if (x * x + y * y + z * z > r * r) continue;
                    int by = c.getY() + y;
                    if (by < w.getBottomY() || by >= w.getTopY()) continue;
                    m.set(c.getX() + x, by, c.getZ() + z);
                    remove(w, m);
                }
            }
        }
    }

    static boolean loaded(ServerWorld w, int x, int z) {
        return w.getChunkManager().getWorldChunk(x >> 4, z >> 4) != null;
    }
}
