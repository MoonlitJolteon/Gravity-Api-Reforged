package com.fusionflux.gravity_api.mixin;

import net.minecraft.world.entity.Entity;
import com.fusionflux.gravity_api.GravityChangerMod;
import com.fusionflux.gravity_api.api.GravityChangerAPI;
import com.fusionflux.gravity_api.api.RotationParameters;
import com.fusionflux.gravity_api.config.GravityChangerConfig;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ServerPlayer.class)
public abstract class ServerPlayerEntityMixin {

    // 1.21: cross-dimension /tp also goes through changeDimension, so this covers teleports too
    @Inject(
            method = "changeDimension",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/server/network/ServerGamePacketListenerImpl;send(Lnet/minecraft/network/protocol/Packet;)V",
                    ordinal = 1,
                    shift = At.Shift.AFTER
            )
    )
    private void inject_moveToWorld_sendPacket_1(CallbackInfoReturnable<Entity> cir) {
        Direction gravityDirection = GravityChangerAPI.getGravityDirection((ServerPlayer)(Object)this);
        if(gravityDirection != GravityChangerAPI.getDefaultGravityDirection((ServerPlayer)(Object)this) && GravityChangerMod.config.resetGravityOnDimensionChange) {
            GravityChangerAPI.setDefaultGravityDirection((ServerPlayer)(Object)this, Direction.DOWN, new RotationParameters().rotationTime(0));
        } else {
            GravityChangerAPI.setDefaultGravityDirection((ServerPlayer)(Object)this, GravityChangerAPI.getDefaultGravityDirection((ServerPlayer)(Object)this), new RotationParameters().rotationTime(0));
        }
    }


    //@Inject(
    //        method = "restoreFrom",
    //        at = @At("TAIL")
    //)
    //private void inject_copyFrom(ServerPlayerEntity oldPlayer, boolean alive, CallbackInfo ci) {
    //    if(GravityChangerConfig.resetGravityOnRespawn) {
    //        GravityChangerAPI.setDefaultGravityDirection((ServerPlayerEntity)(Object)this, Direction.DOWN, new RotationParameters().rotationTime(0));
    //    } else {
    //        GravityChangerAPI.setDefaultGravityDirection((ServerPlayerEntity)(Object)this, GravityChangerAPI.getDefaultGravityDirection(oldPlayer), new RotationParameters().rotationTime(0));
    //    }
    //}
}
