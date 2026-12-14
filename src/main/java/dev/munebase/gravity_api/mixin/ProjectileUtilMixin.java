package dev.munebase.gravity_api.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.munebase.gravity_api.util.RotationUtil;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

import java.util.List;
import java.util.Optional;

/**
 * Both getEntityHitResult overloads (projectiles, and crosshair picking) clip a ray against each candidate's bounding
 * box. A tilted model leans out of that box, so clip against its hit slices instead.
 */
@Mixin(ProjectileUtil.class)
public abstract class ProjectileUtilMixin {
    @Unique
    private static final String PICK = "getEntityHitResult(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;D)Lnet/minecraft/world/phys/EntityHitResult;";
    @Unique
    private static final String PROJECTILE = "getEntityHitResult(Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;F)Lnet/minecraft/world/phys/EntityHitResult;";

    // the candidate whose box is about to be clipped; the loop variable can't be captured robustly, so note it here
    @Unique
    private static final ThreadLocal<Entity> gravity_api$candidate = new ThreadLocal<>();

    // candidates are found by their (snapped) bounding box; a leaning head can reach ~1.3 blocks past it
    @ModifyArg(method = {PICK, PROJECTILE}, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/level/Level;getEntities(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/AABB;Ljava/util/function/Predicate;)Ljava/util/List;"), index = 1)
    private static AABB gravity_api$searchPastLean(AABB searchBox) {
        return searchBox.inflate(1.0D);
    }

    @WrapOperation(method = {PICK, PROJECTILE}, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getBoundingBox()Lnet/minecraft/world/phys/AABB;"))
    private static AABB gravity_api$noteCandidate(Entity candidate, Operation<AABB> original) {
        gravity_api$candidate.set(candidate);
        return original.call(candidate);
    }

    @WrapOperation(method = {PICK, PROJECTILE}, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/AABB;clip(Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/Vec3;)Ljava/util/Optional;"))
    private static Optional<Vec3> gravity_api$clipHitSlices(AABB inflatedBox, Vec3 from, Vec3 to, Operation<Optional<Vec3>> original) {
        Entity candidate = gravity_api$candidate.get(); // kept for the PICK contains check below; the next candidate overwrites it
        List<AABB> slices = candidate == null ? null : RotationUtil.hitSlices(candidate);
        if (slices == null) return original.call(inflatedBox, from, to);
        double inflation = inflatedBox.maxX - candidate.getBoundingBox().maxX; // the margin vanilla added (pick radius / 0.3)
        Optional<Vec3> nearest = Optional.empty();
        for (AABB slice : slices) {
            Optional<Vec3> hit = original.call(slice.inflate(inflation), from, to);
            if (hit.isPresent() && (nearest.isEmpty() || from.distanceToSqr(hit.get()) < from.distanceToSqr(nearest.get()))) {
                nearest = hit;
            }
        }
        return nearest;
    }

    // crosshair picking also takes any entity whose box holds the eye; check the slices, not the upright box
    @WrapOperation(method = PICK, at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/AABB;contains(Lnet/minecraft/world/phys/Vec3;)Z"))
    private static boolean gravity_api$eyeInHitSlices(AABB inflatedBox, Vec3 eye, Operation<Boolean> original) {
        Entity candidate = gravity_api$candidate.get();
        gravity_api$candidate.remove();
        List<AABB> slices = candidate == null ? null : RotationUtil.hitSlices(candidate);
        if (slices == null) return original.call(inflatedBox, eye);
        double inflation = inflatedBox.maxX - candidate.getBoundingBox().maxX;
        for (AABB slice : slices) {
            if (original.call(slice.inflate(inflation), eye)) return true;
        }
        return false;
    }
}
