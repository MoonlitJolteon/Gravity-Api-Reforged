package dev.munebase.gravity_api.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.munebase.gravity_api.api.GravityChangerAPI;
import dev.munebase.gravity_api.util.RotationUtil;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.ExperienceOrb;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ExperienceOrb.class)
public abstract class ExperienceOrbMixin {
    @Shadow
    private Player followingPlayer;

    // Orbs home on getY() + eyeHeight / 2 (world up) and add the result to their own player-relative velocity
    @ModifyExpressionValue(method = "tick", at = @At(value = "NEW", target = "(DDD)Lnet/minecraft/world/phys/Vec3;"))
    private Vec3 gravity_api$homeAlongGravity(Vec3 toPlayer) {
        Direction playerGravity = GravityChangerAPI.getGravityDirection(this.followingPlayer);
        if (playerGravity != Direction.DOWN) {
            double half = this.followingPlayer.getEyeHeight() / 2.0D;
            toPlayer = toPlayer.subtract(0.0D, half, 0.0D).add(RotationUtil.vecPlayerToWorld(0.0D, half, 0.0D, playerGravity));
        }
        return RotationUtil.vecWorldToPlayer(toPlayer, GravityChangerAPI.getGravityDirection((ExperienceOrb) (Object) this));
    }
}
