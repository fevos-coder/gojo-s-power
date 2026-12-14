package com.hollowpower;

/** Sob setting ekhane. Change korle abar build korte hobe. (20 tick = 1 second) */
public final class HollowConfig {
    private HollowConfig() {}

    /** Destroy radius (block). 511 er beshi dio na. Komale (jemon 100) onek fast hobe. */
    public static final int RADIUS = 200;

    public static final int LIFT_TICKS = 30;     // haoa te uthe jawa
    public static final int BLUE_TICKS = 30;     // ek pase BLUE power ashe
    public static final int RED_TICKS = 30;      // pichone theke RED power ashe, ghure pase ashe
    public static final int MERGE_TICKS = 40;    // pose + duita power mile PURPLE hoy
    public static final int PURPLE_TICKS = 30;   // hat samne, jholok, launch

    public static final double PROJECTILE_SPEED = 2.5; // block / tick
    public static final double MAX_RANGE = 320;

    /** Prottek tick e shockwave er jonno max nanosecond (25ms). */
    public static final long WAVE_NANOS_PER_TICK = 25_000_000L;

    /** true dile bedrock o destroy hobe (niche void hoye jabe!) */
    public static final boolean DESTROY_UNBREAKABLE = false;

    /** Impact er por koto tick camera cinematic cholbe (300 = 15 sec) */
    public static final int CAMERA_IMPACT_TICKS = 300;
}
