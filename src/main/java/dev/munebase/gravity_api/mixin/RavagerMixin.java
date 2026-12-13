package dev.munebase.gravity_api.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.munebase.gravity_api.api.GravityChangerAPI;
import dev.munebase.gravity_api.util.RotationUtil;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.monster.Ravager;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(Ravager.class)
public abstract class RavagerMixin {
    // Ravager roar / stun knockback pushes by a world-space vector; push() adds to velocity, which is stored player-relative
    @WrapOperation(
            method = "strongKnockback",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;push(DDD)V")
    )
    private void gravity_api$pushInTargetFrame(Entity target, double x, double y, double z, Operation<Void> original) {
        Vec3 push = RotationUtil.vecWorldToPlayer(x, y, z, GravityChangerAPI.getGravityDirection(target));
        original.call(target, push.x, push.y, push.z);
    }
}
