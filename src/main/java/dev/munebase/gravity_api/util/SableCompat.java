package dev.munebase.gravity_api.util;

import java.lang.reflect.Constructor;
import java.lang.reflect.Method;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.fml.ModList;

/** Optional Sable (Create: Aeronautics) hooks, looked up reflectively so Sable stays an optional mod. */
public final class SableCompat {
    private static final Hooks HOOKS = ModList.get().isLoaded("sable") ? new Hooks() : null;

    private SableCompat() {}

    private static final class Hooks {
        final Object helper;
        final Method getAllIntersecting, lastPose, toLocal;
        final Constructor<?> boundingBox;

        Hooks() {
            try {
                Class<?> sable = Class.forName("dev.ryanhcode.sable.Sable");
                Class<?> bbc = Class.forName("dev.ryanhcode.sable.companion.math.BoundingBox3dc");
                helper = sable.getField("HELPER").get(null);
                getAllIntersecting = Class.forName("dev.ryanhcode.sable.ActiveSableCompanion").getMethod("getAllIntersecting", Level.class, bbc);
                lastPose = Class.forName("dev.ryanhcode.sable.sublevel.SubLevel").getMethod("lastPose");
                toLocal = Class.forName("dev.ryanhcode.sable.companion.math.Pose3dc").getMethod("transformPositionInverse", Vec3.class);
                boundingBox = Class.forName("dev.ryanhcode.sable.companion.math.BoundingBox3d").getConstructor(AABB.class);
            } catch (ReflectiveOperationException e) {
                // fail loudly: a Sable update changed its API, sneaking on ships under changed gravity would silently break
                throw new IllegalStateException("Sable is loaded but its sub-level API changed", e);
            }
        }
    }

    /**
     * True if a world-space box overlaps a block of a Sable sub-level (ship). Gravity-neutral, unlike Sable's own
     * CanFallAtleastHelper: the box is moved into each ship's block space and checked with vanilla block collisions.
     */
    public static boolean hitsSubLevel(Level level, AABB box) {
        if (HOOKS == null) return false;
        try {
            for (Object subLevel : (Iterable<?>) HOOKS.getAllIntersecting.invoke(HOOKS.helper, level, HOOKS.boundingBox.newInstance(box))) {
                Object pose = HOOKS.lastPose.invoke(subLevel);
                // shortcut: bounds of the rotated box, so slightly generous on tilted ships; exact on level ones
                AABB local = null;
                for (int i = 0; i < 8; i++) {
                    Vec3 corner = new Vec3((i & 1) == 0 ? box.minX : box.maxX, (i & 2) == 0 ? box.minY : box.maxY, (i & 4) == 0 ? box.minZ : box.maxZ);
                    Vec3 p = (Vec3) HOOKS.toLocal.invoke(pose, corner);
                    local = local == null ? new AABB(p, p) : local.minmax(new AABB(p, p));
                }
                for (VoxelShape shape : level.getBlockCollisions(null, local)) {
                    if (!shape.isEmpty()) return true;
                }
            }
            return false;
        } catch (ReflectiveOperationException e) {
            throw new IllegalStateException("Sable sub-level fall check failed", e);
        }
    }
}
