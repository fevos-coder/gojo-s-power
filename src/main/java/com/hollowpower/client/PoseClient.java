package com.hollowpower.client;

import net.minecraft.client.model.ModelPart;
import net.minecraft.entity.LivingEntity;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Ability cholar somoy player er hat er pose. Server pose id pathay, ekhane smooth bhabe hat ghure jay.
 * Pose: 0 none, 1 lift, 2 blue (bam hat pase), 3 red (dui hat pase), 4 merge (dui hat samne), 5 launch (dan hat samne).
 * Prottek pose = { R pitch, R yaw, R roll,  L pitch, L yaw, L roll }  (radian)
 */
public final class PoseClient {
    private static final float[][] POSES = {
            {0f, 0f, 0f, 0f, 0f, 0f},
            {-0.2f, 0f, 0.6f, -0.2f, 0f, -0.6f},          // 1 lift: hat ektu pase
            {-0.1f, 0f, 0.35f, -0.5f, 0f, -1.35f},         // 2 blue: bam hat blue er dike
            {-0.5f, 0f, 1.35f, -0.5f, 0f, -1.35f},         // 3 red: dui hat dui pase
            {-1.45f, -0.45f, 0f, -1.45f, 0.45f, 0f},       // 4 merge: dui hat samne mile
            {-1.57f, -0.05f, 0.1f, -0.5f, 0.5f, -0.2f}     // 5 launch: dan hat samne
    };

    private static final Map<UUID, Integer> TARGET = new HashMap<>();
    private static final Map<UUID, float[]> CURRENT = new HashMap<>();

    private PoseClient() {}

    public static void set(UUID id, int pose) {
        if (pose <= 0 || pose >= POSES.length) {
            TARGET.remove(id);
            CURRENT.remove(id);
        } else {
            TARGET.put(id, pose);
        }
    }

    public static void clear() {
        TARGET.clear();
        CURRENT.clear();
    }

    public static void apply(LivingEntity e, ModelPart right, ModelPart left) {
        Integer pose = TARGET.get(e.getUuid());
        if (pose == null) return;
        float[] cur = CURRENT.computeIfAbsent(e.getUuid(),
                k -> new float[]{right.pitch, right.yaw, right.roll, left.pitch, left.yaw, left.roll});
        float[] tgt = POSES[pose];
        for (int i = 0; i < 6; i++) cur[i] += (tgt[i] - cur[i]) * 0.25f;
        right.pitch = cur[0];
        right.yaw = cur[1];
        right.roll = cur[2];
        left.pitch = cur[3];
        left.yaw = cur[4];
        left.roll = cur[5];
    }
}
