package dev.munebase.gravity_api.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.munebase.gravity_api.api.GravityChangerAPI;
import dev.munebase.gravity_api.util.RotationUtil;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.behavior.warden.SonicBoom;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(SonicBoom.class)
public abstract class SonicBoomMixin {
    // Warden sonic boom knockback pushes by a world-space vector; push() adds to velocity, which is stored player-relative
    @WrapOperation(
            method = "lambda$tick$2",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;push(DDD)V")
    )
    private static void gravity_api$pushInTargetFrame(LivingEntity target, double x, double y, double z, Operation<Void> original) {
        Vec3 push = RotationUtil.vecWorldToPlayer(x, y, z, GravityChangerAPI.getGravityDirection(target));
        original.call(target, push.x, push.y, push.z);
    }
}
