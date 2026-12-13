package com.hollowpower;

/** Sob setting ekhane. Change korle abar build korte hobe. */
public final class HollowConfig {
    private HollowConfig() {}

    /** Destroy radius (block). 511 er beshi dio na. Komale (jemon 100) onek fast hobe. */
    public static final int RADIUS = 200;

    public static final int CHARGE_TICKS = 70;      // haoa te uthe + duita power banano (20 tick = 1 sec)
    public static final int MERGE_TICKS = 40;       // duita power merge hoy
    public static final double PROJECTILE_SPEED = 2.5; // block / tick
    public static final double MAX_RANGE = 320;     // kisu na lagle eto dur giye explode

    /** Prottek tick e shockwave block vangar jonno max koto nanosecond (25ms). Barale wave fast, kintu lag beshi. */
    public static final long WAVE_NANOS_PER_TICK = 25_000_000L;

    /** true dile bedrock o destroy hobe (world er niche void hoye jabe!) */
    public static final boolean DESTROY_UNBREAKABLE = false;

    /** Impact er por koto tick camera cinematic cholbe (300 = 15 sec) */
    public static final int CAMERA_IMPACT_TICKS = 300;
}
