package dev.munebase.gravity_api.mixin.compat;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.munebase.gravity_api.api.GravityChangerAPI;
import dev.munebase.gravity_api.util.RotationUtil;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3d;
import org.joml.Vector3dc;
import org.objectweb.asm.Opcodes;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Sable (Create: Aeronautics) collides entities against ships in its own code, which assumes "up" is world up.
 * Under changed gravity the deck you stand on looked like a wall: no landing, no ship tracking, and the wall handling
 * removed velocity along the wrong axis (it read Gravity API's player-relative velocity as world space), so you bounced.
 *
 * Written against Sable 1.1.3 (dev.ryanhcode.sable.sublevel.entity_collision.SubLevelEntityCollision). @Pseudo: skipped
 * when Sable isn't installed, no compile dependency. Every injection is required, so a Sable update that moves these
 * calls fails loudly at startup instead of misbehaving.
 */
@Pseudo
@Mixin(targets = "dev.ryanhcode.sable.sublevel.entity_collision.SubLevelEntityCollision")
public abstract class SableSubLevelEntityCollisionMixin {
    /** Sable's floor/wall test, on-ground, ship tracking and step-up all measure against this "up". */
    @ModifyExpressionValue(
            method = "collide",
            at = @At(value = "FIELD", target = "Ldev/ryanhcode/sable/api/math/OrientedBoundingBox3d;UP:Lorg/joml/Vector3dc;", opcode = Opcodes.GETSTATIC)
    )
    private static Vector3dc gravity_api$entityUp(Vector3dc worldUp, @Local(argsOnly = true) Entity entity) {
        Direction gravityDirection = GravityChangerAPI.getGravityDirection(entity);
        if (gravityDirection == Direction.DOWN) return worldUp;
        Direction up = gravityDirection.getOpposite();
        return new Vector3d(up.getStepX(), up.getStepY(), up.getStepZ());
    }

    /**
     * Where Sable uses the entity box's world-Y size as its height (feet and eye placement along "up"), use the size
     * along the gravity axis. getYsize #0 in collide is the box's dimensions for the oriented box, which must stay
     * world-aligned, so it is not touched.
     */
    @WrapOperation(
            method = "collide",
            at = {
                    @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/AABB;getYsize()D", ordinal = 1),
                    @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/AABB;getYsize()D", ordinal = 2),
                    @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/AABB;getYsize()D", ordinal = 3),
                    @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/AABB;getYsize()D", ordinal = 4)
            }
    )
    private static double gravity_api$heightInCollide(AABB box, Operation<Double> original, @Local(argsOnly = true) Entity entity) {
        return gravity_api$heightAlongGravity(box, original, entity);
    }

    @WrapOperation(
            method = "getSubLevelEntityCollisionShape",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/AABB;getYsize()D")
    )
    private static double gravity_api$heightInCollisionShape(AABB box, Operation<Double> original, @Local(argsOnly = true) Entity entity) {
        return gravity_api$heightAlongGravity(box, original, entity);
    }

    private static double gravity_api$heightAlongGravity(AABB box, Operation<Double> original, Entity entity) {
        Direction gravityDirection = GravityChangerAPI.getGravityDirection(entity);
        if (gravityDirection == Direction.DOWN) return original.call(box);
        return box.max(gravityDirection.getAxis()) - box.min(gravityDirection.getAxis());
    }

    /**
     * The wall-hit velocity adjustment works against world-space surface normals; Gravity API stores velocity in the
     * player frame. Convert around it (getDeltaMovement #2 / setDeltaMovement #1). The earlier "stop falling onto the
     * ship" pair (#0/#1, #0) reads velocity's y as down-relative, which is already right in the player frame.
     */
    @ModifyExpressionValue(
            method = "collide",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getDeltaMovement()Lnet/minecraft/world/phys/Vec3;", ordinal = 2)
    )
    private static Vec3 gravity_api$wallVelocityToWorld(Vec3 velocity, @Local(argsOnly = true) Entity entity) {
        Direction gravityDirection = GravityChangerAPI.getGravityDirection(entity);
        return gravityDirection == Direction.DOWN ? velocity : RotationUtil.vecPlayerToWorld(velocity, gravityDirection);
    }

    @WrapOperation(
            method = "collide",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;setDeltaMovement(Lnet/minecraft/world/phys/Vec3;)V", ordinal = 1)
    )
    private static void gravity_api$wallVelocityFromWorld(Entity target, Vec3 velocity, Operation<Void> original) {
        Direction gravityDirection = GravityChangerAPI.getGravityDirection(target);
        original.call(target, gravityDirection == Direction.DOWN ? velocity : RotationUtil.vecWorldToPlayer(velocity, gravityDirection));
    }
}
