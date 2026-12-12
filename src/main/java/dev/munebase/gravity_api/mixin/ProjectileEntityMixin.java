package dev.munebase.gravity_api.mixin;

import dev.munebase.gravity_api.api.GravityChangerAPI;
import dev.munebase.gravity_api.util.RotationUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.Vec3;
import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.projectile.Projectile;
import org.spongepowered.asm.mixin.Mixin;

@Mixin(Projectile.class)
public abstract class ProjectileEntityMixin {
    /**
     * The shooter's pitch/yaw (with any multishot yaw offset) and the item's pitch offset (-20 for potions and
     * XP bottles) are player-relative; aim along the same direction vanilla would, rotated into the world.
     */
    @WrapMethod(method = "shootFromRotation(Lnet/minecraft/world/entity/Entity;FFFFF)V")
    private void gravity_api$shootFromRotation(Entity shooter, float pitch, float yaw, float pitchOffset, float velocity, float inaccuracy, Operation<Void> original) {
        Direction gravityDirection = GravityChangerAPI.getGravityDirection(shooter);
        if (gravityDirection == Direction.DOWN) {
            original.call(shooter, pitch, yaw, pitchOffset, velocity, inaccuracy);
            return;
        }
        // Vanilla's (unnormalised) direction, with the offset only on the vertical part, built in player space
        float rad = Mth.DEG_TO_RAD;
        Vec3 playerDir = new Vec3(
                -Mth.sin(yaw * rad) * Mth.cos(pitch * rad),
                -Mth.sin((pitch + pitchOffset) * rad),
                Mth.cos(yaw * rad) * Mth.cos(pitch * rad));
        Vec3 worldDir = RotationUtil.vecPlayerToWorld(playerDir, gravityDirection).normalize();
        // world angles whose vanilla direction (offset 0) is worldDir
        float worldPitch = (float) -Math.toDegrees(Math.asin(Mth.clamp(worldDir.y, -1.0, 1.0)));
        float worldYaw = (float) Math.toDegrees(Math.atan2(-worldDir.x, worldDir.z));
        original.call(shooter, worldPitch, worldYaw, 0.0F, velocity, inaccuracy);
    }
}
