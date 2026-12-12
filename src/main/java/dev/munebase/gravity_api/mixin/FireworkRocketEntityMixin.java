package dev.munebase.gravity_api.mixin;


import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.munebase.gravity_api.api.GravityChangerAPI;
import dev.munebase.gravity_api.util.RotationUtil;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.FireworkRocketEntity;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(FireworkRocketEntity.class)
public abstract class FireworkRocketEntityMixin extends Entity{

    @Shadow private @Nullable LivingEntity attachedToEntity;


    public FireworkRocketEntityMixin(EntityType<?> type, Level world) {
        super(type, world);
    }

    /*@Override
    public Direction gravitychanger$getAppliedGravityDirection() {
        Entity vehicle = this.getVehicle();
        if(vehicle != null) {
            return GravityChangerAPI.getGravityDirection(vehicle);
        }

        return GravityChangerAPI.getGravityDirection((FireworkRocketEntity)(Object)this);
    }*/
    // Elytra boost: the look angle (world space) steers the flyer's player-space velocity. 1.21 also stores a
    // hand-offset Vec3 in this method, so convert the look angle at its call instead of by local ordinal.
    @ModifyExpressionValue(
            method = "tick",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/LivingEntity;getLookAngle()Lnet/minecraft/world/phys/Vec3;")
    )
    private Vec3 gravity_api$lookAngleInPlayerSpace(Vec3 value) {
        if(attachedToEntity != null) {
            value = RotationUtil.vecWorldToPlayer(value, GravityChangerAPI.getGravityDirection(attachedToEntity));
        }
        return value;
    }

   // @ModifyVariable(
   //         method = "tick",
   //         at = @At(
   //                 value = "INVOKE_ASSIGN",
   //                 target = "Lnet/minecraft/world/entity/LivingEntity;getLookAngle()Lnet/minecraft/world/phys/Vec3;",
   //                 ordinal = 0
   //         )
   // )
   // private Vec3d modify_tick_Vec3d_0(Vec3d vec3d) {
   //     assert this.attachedToEntity != null;
   //     Direction gravityDirection = ((EntityAccessor) this.attachedToEntity).gravitychanger$getAppliedGravityDirection();
   //     if(gravityDirection == Direction.DOWN) {
   //         return vec3d;
   //     }
//
   //     return RotationUtil.vecWorldToPlayer(vec3d, gravityDirection);
   // }
}
