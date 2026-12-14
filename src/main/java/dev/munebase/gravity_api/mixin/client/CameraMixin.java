package dev.munebase.gravity_api.mixin.client;

import java.util.Optional;
import net.minecraft.client.Camera;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.Vec3;
import dev.munebase.gravity_api.RotationAnimation;
import dev.munebase.gravity_api.api.GravityChangerAPI;
import dev.munebase.gravity_api.util.CompatMath;
import dev.munebase.gravity_api.util.RotationUtil;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;

import org.joml.Quaternionf;
import org.joml.Vector3f;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = Camera.class, priority = 1001)
public abstract class CameraMixin {
    @Shadow protected abstract void setPosition(double x, double y, double z);

    @Shadow private Entity entity;

    @Shadow @Final private Quaternionf rotation;
    
    @Shadow private float eyeHeightOld;
    
    @Shadow private float eyeHeight;

    private float storedTickDelta = 0.f;

    @Inject(method="setup", at=@At("HEAD"))
    private void inject_update(BlockGetter area, Entity entity, boolean thirdPerson, boolean inverseView, float tickDelta, CallbackInfo ci){
        storedTickDelta = tickDelta;
    }

    @WrapOperation(
            method = "setup",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/Camera;setPosition(DDD)V",
                    ordinal = 0
            )
    )
    private void wrapOperation_update_setPos_0(Camera camera, double x, double y, double z, Operation<Void> original, BlockGetter area, Entity entity, boolean thirdPerson, boolean inverseView, float tickDelta) {
        Direction gravityDirection = GravityChangerAPI.getGravityDirection(entity);;
        Optional<RotationAnimation> animationOptional = GravityChangerAPI.getGravityAnimation(entity);
        if(animationOptional.isEmpty()){
            original.call(this, x, y, z);
            return;
        }
        RotationAnimation animation = animationOptional.get();
        Vec3 gravityVector = GravityChangerAPI.getViewGravityVector(entity);
        if (RotationUtil.isUpright(gravityDirection, gravityVector) && !animation.isInAnimation()) {
            original.call(this, x, y, z);
            return;
        }
        long timeMs = entity.level().getGameTime()*50+(long)(storedTickDelta*50);
        // the eye stays on the snapped axis, like getEyePosition: a tilted eye could poke out of the hitbox into walls
        Quaternionf gravityRotation = animation.getCurrentGravityRotation(gravityDirection, gravityVector, timeMs);
        Quaternionf tilt = RotationUtil.getTilt(gravityVector, gravityDirection);
        if (tilt != null) gravityRotation.mul(tilt.conjugate());
        gravityRotation.conjugate();

        // vanilla (and Sable) put the eye straight up in world space; move it along the gravity-relative up instead
        double currentCameraY = Mth.lerp(tickDelta, this.eyeHeightOld, this.eyeHeight);
        Vector3f eyeOffset = new Vector3f(0, (float) currentCameraY, 0).rotate(gravityRotation);
        double dx = eyeOffset.x(), dy = eyeOffset.y() - currentCameraY, dz = eyeOffset.z();

        double wantX = x + dx, wantY = y + dy, wantZ = z + dz;
        original.call(camera, wantX, wantY, wantZ);
        // an inner wrapper that ignores our args (Sable's ship camera) recomputed the position with a world-up eye: correct it again
        Vec3 actual = camera.getPosition();
        if (actual.x != wantX || actual.y != wantY || actual.z != wantZ) {
            this.setPosition(actual.x + dx, actual.y + dy, actual.z + dz);
        }
    }

    @Inject(
            method = "setRotation(FFF)V", // NeoForge adds roll; setRotation(FF) just forwards here
            at = @At(
                    value = "INVOKE",
                    target = "Lorg/joml/Quaternionf;rotationYXZ(FFF)Lorg/joml/Quaternionf;",
                    shift = At.Shift.AFTER
            )
    )
    private void inject_setRotation(CallbackInfo ci) {
        if(this.entity !=null) {
            Direction gravityDirection = GravityChangerAPI.getGravityDirection(this.entity);
            Optional<RotationAnimation> animationOptional = GravityChangerAPI.getGravityAnimation(entity);
            if(animationOptional.isEmpty()) return;
            RotationAnimation animation = animationOptional.get();
            Vec3 gravityVector = GravityChangerAPI.getViewGravityVector(this.entity);
            if (RotationUtil.isUpright(gravityDirection, gravityVector) && !animation.isInAnimation()) return;
            long timeMs = entity.level().getGameTime()*50+(long)(storedTickDelta*50);
            Quaternionf rotation = animation.getCurrentGravityRotation(gravityDirection, gravityVector, timeMs).conjugate();
            Quaternionf product = CompatMath.hamiltonProduct(rotation,this.rotation);
            this.rotation.set(product.x(), product.y(), product.z(), product.w());
        }
    }
}
