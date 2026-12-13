package dev.munebase.gravity_api.mixin;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import dev.munebase.gravity_api.api.GravityChangerAPI;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.windcharge.WindCharge;
import net.minecraft.world.item.WindChargeItem;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(WindChargeItem.class)
public abstract class WindChargeItemMixin {
    // Vanilla spawns at feet X/Z with the eye's world Y; under changed gravity that is off to the side, so use the eyes
    @WrapOperation(
            method = "use",
            at = @At(value = "NEW", target = "(Lnet/minecraft/world/entity/player/Player;Lnet/minecraft/world/level/Level;DDD)Lnet/minecraft/world/entity/projectile/windcharge/WindCharge;")
    )
    private WindCharge gravity_api$spawnAtEyes(Player player, Level level, double x, double y, double z, Operation<WindCharge> original) {
        if (GravityChangerAPI.getGravityDirection(player) == Direction.DOWN) return original.call(player, level, x, y, z);
        Vec3 eyes = player.getEyePosition();
        return original.call(player, level, eyes.x, eyes.y, eyes.z);
    }
}
