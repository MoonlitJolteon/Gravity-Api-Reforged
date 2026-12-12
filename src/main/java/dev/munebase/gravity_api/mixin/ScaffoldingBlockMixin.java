package dev.munebase.gravity_api.mixin;

import dev.munebase.gravity_api.api.GravityChangerAPI;
import dev.munebase.gravity_api.util.RotationUtil;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.sugar.Local;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.ScaffoldingBlock;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.EntityCollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ScaffoldingBlock.class)
public abstract class ScaffoldingBlockMixin {
    // The platform (STABLE_SHAPE) sits at the top of the block for normal gravity; turn it to face the entity's up
    @ModifyReturnValue(method = "getCollisionShape", at = @At("RETURN"))
    private VoxelShape gravity_api$rotateCollision(VoxelShape shape, @Local(argsOnly = true) CollisionContext context) {
        if (shape.isEmpty() || !(context instanceof EntityCollisionContext entityContext)) return shape;
        Entity entity = entityContext.getEntity();
        if (entity == null) return shape;
        return RotationUtil.blockShapePlayerToWorld(shape, GravityChangerAPI.getGravityDirection(entity));
    }
}
