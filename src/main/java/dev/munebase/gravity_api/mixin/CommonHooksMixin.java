package dev.munebase.gravity_api.mixin;

import dev.munebase.gravity_api.api.GravityChangerAPI;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.common.CommonHooks;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(CommonHooks.class)
public abstract class CommonHooksMixin {
    // NeoForge moved LivingEntity#baseTick's "eye in a bubble column" breathing check here; look at the rotated eye
    @WrapOperation(
            method = "onLivingBreathe",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/core/BlockPos;containing(DDD)Lnet/minecraft/core/BlockPos;")
    )
    private static BlockPos gravity_api$eyeBlock(double x, double y, double z, Operation<BlockPos> original, LivingEntity entity) {
        if (GravityChangerAPI.getGravityDirection(entity) == Direction.DOWN) return original.call(x, y, z);
        return BlockPos.containing(entity.getEyePosition());
    }
}
