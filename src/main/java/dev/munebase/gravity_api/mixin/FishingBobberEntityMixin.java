package dev.munebase.gravity_api.mixin;


import dev.munebase.gravity_api.api.GravityChangerAPI;
import dev.munebase.gravity_api.util.RotationUtil;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.FishingHook;
import net.minecraft.world.level.Level;
import org.joml.Vector2f;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Constant;
import org.spongepowered.asm.mixin.injection.ModifyConstant;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(FishingHook.class)
public abstract class FishingBobberEntityMixin extends Entity {



    public FishingBobberEntityMixin(EntityType<?> type, Level world) {
        super(type, world);
    }


    @WrapOperation(
            method = "<init>(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/level/Level;II)V",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/projectile/FishingHook;moveTo(DDDFF)V",
                    ordinal = 0
            )
    )
    private void wrapOperation_init_(FishingHook fishingBobberEntity, double x, double y, double z, float yaw, float pitch, Operation<Void> original, Player thrower, Level world, int lureLevel, int luckOfTheSeaLevel) {
        Direction gravityDirection = GravityChangerAPI.getGravityDirection(thrower);
        if(gravityDirection == Direction.DOWN) {
            original.call(fishingBobberEntity, x, y, z, yaw, pitch);
            return;
        }

        Vec3 pos = thrower.getEyePosition();
        Vector2f rot = RotationUtil.rotPlayerToWorld(yaw, pitch, gravityDirection);
        original.call(fishingBobberEntity, pos.x, pos.y, pos.z, rot.x, rot.y);
    }

    @ModifyVariable(
            method = "<init>(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/level/Level;II)V",
            at = @At(
                    value = "INVOKE_ASSIGN",
                    target = "Lnet/minecraft/world/phys/Vec3;multiply(DDD)Lnet/minecraft/world/phys/Vec3;",
                    ordinal = 0
            ),
            ordinal = 0
    )
    private Vec3 modify_init_Vec3d_1(Vec3 vec3d, Player thrower, Level world, int lureLevel, int luckOfTheSeaLevel) {
        Direction gravityDirection = GravityChangerAPI.getGravityDirection(thrower);
        if(gravityDirection == Direction.DOWN) {
            return vec3d;
        }

        return RotationUtil.vecPlayerToWorld(vec3d, gravityDirection);
    }

    @ModifyConstant(method = "tick", constant = @Constant(doubleValue = -0.03))
    private double multiplyGravity(double constant) {
        return constant * GravityChangerAPI.getGravityStrength(this);
    }

    // pullEntity adds a world-space pull to the hooked entity's velocity, which is stored player-relative
    @ModifyArg(
            method = "pullEntity",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/phys/Vec3;add(Lnet/minecraft/world/phys/Vec3;)Lnet/minecraft/world/phys/Vec3;")
    )
    private Vec3 gravity_api$pullInTargetFrame(Vec3 pull, @Local(argsOnly = true) Entity pulled) {
        return RotationUtil.vecWorldToPlayer(pull, GravityChangerAPI.getGravityDirection(pulled));
    }
}
