package dev.munebase.gravity_api.config;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.event.config.ModConfigEvent;
import net.neoforged.neoforge.common.ModConfigSpec;

/**
 * Settings live in NeoForge config specs: CLIENT for camera preferences, SERVER (per world, synced to clients so
 * movement prediction matches) for gameplay. Values are mirrored into these static fields whenever a config loads.
 */
public final class GravityChangerConfig {
    // Client
    public static boolean keepWorldLook = false;
    public static int rotationTime = 500;

    // Server
    public static boolean worldVelocity = false;
    public static double worldDefaultGravityStrength = 1;
    public static boolean resetGravityOnDimensionChange = true;
    public static boolean resetGravityOnRespawn = true;
    public static boolean voidDamageAboveWorld = false;
    public static boolean allowSleepingInChangedGravity = false;

    public static final ModConfigSpec CLIENT_SPEC;
    public static final ModConfigSpec SERVER_SPEC;

    private static final ModConfigSpec.BooleanValue KEEP_WORLD_LOOK;
    private static final ModConfigSpec.IntValue ROTATION_TIME;
    private static final ModConfigSpec.BooleanValue WORLD_VELOCITY;
    private static final ModConfigSpec.DoubleValue WORLD_DEFAULT_GRAVITY_STRENGTH;
    private static final ModConfigSpec.BooleanValue RESET_GRAVITY_ON_DIMENSION_CHANGE;
    private static final ModConfigSpec.BooleanValue RESET_GRAVITY_ON_RESPAWN;
    private static final ModConfigSpec.BooleanValue VOID_DAMAGE_ABOVE_WORLD;
    private static final ModConfigSpec.BooleanValue ALLOW_SLEEPING_IN_CHANGED_GRAVITY;

    static {
        ModConfigSpec.Builder client = new ModConfigSpec.Builder();
        KEEP_WORLD_LOOK = client.comment("Keep your world-relative look direction when gravity changes")
                .define("keepWorldLook", keepWorldLook);
        ROTATION_TIME = client.comment("Time in milliseconds for the camera to rotate from one gravity direction to the next")
                .defineInRange("rotationTime", rotationTime, 0, 10000);
        CLIENT_SPEC = client.build();

        ModConfigSpec.Builder server = new ModConfigSpec.Builder();
        WORLD_VELOCITY = server.comment("Keep world-relative velocity when gravity changes, so you keep moving the same direction")
                .define("worldVelocity", worldVelocity);
        WORLD_DEFAULT_GRAVITY_STRENGTH = server.comment("Gravity strength multiplier for entities that have no strength of their own")
                .defineInRange("worldDefaultGravityStrength", worldDefaultGravityStrength, 0.0, 100.0);
        RESET_GRAVITY_ON_DIMENSION_CHANGE = server.comment("Reset a player's gravity to their default when they change dimension")
                .define("resetGravityOnDimensionChange", resetGravityOnDimensionChange);
        RESET_GRAVITY_ON_RESPAWN = server.comment("Reset a player's gravity when they respawn after dying")
                .define("resetGravityOnRespawn", resetGravityOnRespawn);
        VOID_DAMAGE_ABOVE_WORLD = server.comment("Deal void damage to entities more than 256 blocks above the world's build height")
                .define("voidDamageAboveWorld", voidDamageAboveWorld);
        ALLOW_SLEEPING_IN_CHANGED_GRAVITY = server.comment("Let players sleep in beds while their gravity is not pointing down (they sleep the right way up and wake into their own gravity)")
                .define("allowSleepingInChangedGravity", allowSleepingInChangedGravity);
        SERVER_SPEC = server.build();
    }

    @SubscribeEvent
    public static void onLoad(ModConfigEvent.Loading event) {
        refresh(event);
    }

    @SubscribeEvent
    public static void onReload(ModConfigEvent.Reloading event) {
        refresh(event);
    }

    private static void refresh(ModConfigEvent event) {
        if (event.getConfig().getSpec() == CLIENT_SPEC) {
            keepWorldLook = KEEP_WORLD_LOOK.get();
            rotationTime = ROTATION_TIME.get();
        } else if (event.getConfig().getSpec() == SERVER_SPEC) {
            worldVelocity = WORLD_VELOCITY.get();
            worldDefaultGravityStrength = WORLD_DEFAULT_GRAVITY_STRENGTH.get();
            resetGravityOnDimensionChange = RESET_GRAVITY_ON_DIMENSION_CHANGE.get();
            resetGravityOnRespawn = RESET_GRAVITY_ON_RESPAWN.get();
            voidDamageAboveWorld = VOID_DAMAGE_ABOVE_WORLD.get();
            allowSleepingInChangedGravity = ALLOW_SLEEPING_IN_CHANGED_GRAVITY.get();
        }
    }

    private GravityChangerConfig() {}
}
