package com.fusionflux.gravity_api.mixin.client;


import com.fusionflux.gravity_api.api.GravityChangerAPI;
import net.minecraft.client.particle.ItemPickupParticle;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(ItemPickupParticle.class)
public abstract class ItemPickupParticleMixin {
    @Shadow @Final private Entity target;
    @Shadow private double targetX;
    @Shadow private double targetY;
    @Shadow private double targetZ;

    // 1.21 flies picked-up items to the midpoint of the collector's feet and eyes (world Y); use its rotated eye position
    @Inject(method = "updatePosition", at = @At("TAIL"))
    private void gravity_api$updatePosition(CallbackInfo ci) {
        Direction gravityDirection = GravityChangerAPI.getGravityDirection(this.target);
        if (gravityDirection == Direction.DOWN) return;

        Vec3 midpoint = this.target.position().add(this.target.getEyePosition()).scale(0.5D);
        this.targetX = midpoint.x;
        this.targetY = midpoint.y;
        this.targetZ = midpoint.z;
    }
}
