package dev.munebase.gravity_api.mixin;

import org.spongepowered.asm.mixin.Unique;
import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.munebase.gravity_api.GravityChangerMod;
import dev.munebase.gravity_api.config.GravityChangerConfig;

import dev.munebase.gravity_api.api.GravityChangerAPI;
import dev.munebase.gravity_api.util.CompatMath;
import dev.munebase.gravity_api.util.RotationUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.EntityDimensions;
import net.minecraft.world.entity.Pose;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import org.spongepowered.asm.mixin.injection.invoke.arg.Args;


import java.util.List;
import java.util.Optional;
import net.minecraft.commands.arguments.EntityAnchorArgument;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import it.unimi.dsi.fastutil.doubles.DoubleList;
import it.unimi.dsi.fastutil.floats.FloatArraySet;
import it.unimi.dsi.fastutil.floats.FloatArrays;
import it.unimi.dsi.fastutil.floats.FloatSet;
import java.util.Random;

@Mixin(Entity.class)
public abstract class EntityMixin{
    @Shadow
    private Vec3 position;

    @Shadow
    private EntityDimensions dimensions;

    @Shadow
    private float eyeHeight;

    @Shadow
    public double xo;

    @Shadow
    public double yo;

    @Shadow
    public double zo;

    @Shadow
    public abstract double getX();

    @Shadow
    public abstract Vec3 getEyePosition();

    @Shadow
    public abstract double getY();

    @Shadow
    public abstract double getZ();

    @Shadow
    public Level level;

    @Shadow
    public abstract int getBlockX();

    @Shadow
    public abstract int getBlockZ();

    @Shadow
    public boolean noPhysics;

    @Shadow
    public abstract Vec3 getDeltaMovement();

    @Shadow
    public abstract boolean isVehicle();

    @Shadow
    public abstract AABB getBoundingBox();

    @Shadow
    public abstract Vec3 position();


    @Shadow
    public abstract boolean isPassengerOfSameVehicle(Entity entity);

    @Shadow
    public abstract void push(double deltaX, double deltaY, double deltaZ);

    @Shadow
    protected abstract void onBelowWorld();

    @Shadow
    public abstract double getEyeY();

    @Shadow
    public abstract float getViewYRot(float tickDelta);

    @Shadow
    public abstract float getYRot();

    @Shadow
    public abstract float getXRot();

    @Shadow
    protected static Vec3 collideWithShapes(Vec3 movement, AABB entityBoundingBox, List<VoxelShape> shapes) {
        return null;
    }

    @Shadow @Final protected RandomSource random;

    @Shadow protected abstract boolean isHorizontalCollisionMinor(Vec3 deltaMovement);

    @Inject(
            method = "makeBoundingBox",
            at = @At("RETURN"),
            cancellable = true
    )
    private void inject_calculateBoundingBox(CallbackInfoReturnable<AABB> cir) {
        Entity entity = ((Entity) (Object) this);
        if (entity instanceof Projectile) return;

        Direction gravityDirection = GravityChangerAPI.getGravityDirection((Entity)(Object)this);
        if (gravityDirection == Direction.DOWN) return;

        cir.setReturnValue(RotationUtil.boxAroundOrigin(cir.getReturnValue(), this.position, gravityDirection));
    }

    @Inject(
            method = "calculateViewVector(FF)Lnet/minecraft/world/phys/Vec3;",
            at = @At("RETURN"),
            cancellable = true
    )
    private void inject_getRotationVector(CallbackInfoReturnable<Vec3> cir) {
        // yaw/pitch are in the view frame (tilted onto off-axis gravity), so every look vector and raycast follows the camera
        cir.setReturnValue(RotationUtil.viewPlayerToWorld(cir.getReturnValue(), (Entity)(Object)this));
    }

    @Shadow
    private boolean onGroundNoBlocks;

    // Vanilla 1.21.1 checkSupportingBlock with its thin slab under the feet built in the player frame, so every
    // "what am I standing on" lookup (getOnPos, getBlockStateOn, footsteps, friction, isSupportedBy) follows gravity.
    // movement arrives player-relative: move()'s pop() hooks above convert it before setOnGroundWithMovement.
    @Inject(method = "checkSupportingBlock", at = @At("HEAD"), cancellable = true)
    private void gravity_api$checkSupportingBlock(boolean onGround, @Nullable Vec3 movement, CallbackInfo ci) {
        Entity self = (Entity) (Object) this;
        Direction gravityDirection = GravityChangerAPI.getGravityDirection(self);
        if (gravityDirection == Direction.DOWN) return;
        ci.cancel();

        if (!onGround) {
            this.onGroundNoBlocks = false;
            self.mainSupportingBlockPos = Optional.empty();
            return;
        }
        AABB box = RotationUtil.boxWorldToPlayer(this.getBoundingBox(), gravityDirection);
        AABB feet = new AABB(box.minX, box.minY - 1.0E-6D, box.minZ, box.maxX, box.minY, box.maxZ);
        Optional<BlockPos> found = self.level().findSupportingBlock(self, RotationUtil.boxPlayerToWorld(feet, gravityDirection));
        if (found.isPresent() || this.onGroundNoBlocks) {
            self.mainSupportingBlockPos = found;
        } else if (movement != null) {
            found = self.level().findSupportingBlock(self, RotationUtil.boxPlayerToWorld(feet.move(-movement.x, 0.0D, -movement.z), gravityDirection));
            self.mainSupportingBlockPos = found;
        }
        this.onGroundNoBlocks = found.isEmpty();
    }

    // Vanilla 1.21.1 getOnPos(float) along gravity. Covers getOnPos(), getOnPosLegacy(), getBlockPosBelowThatAffectsMyMovement()
    // and the item / XP orb overrides that call getOnPos(0.999999F). The fence-top (collisionExtendsVertically) case only
    // exists for world-down, so it is skipped here.
    @Inject(method = "getOnPos(F)Lnet/minecraft/core/BlockPos;", at = @At("HEAD"), cancellable = true)
    private void gravity_api$getOnPos(float offset, CallbackInfoReturnable<BlockPos> cir) {
        Entity self = (Entity) (Object) this;
        Direction gravityDirection = GravityChangerAPI.getGravityDirection(self);
        if (gravityDirection == Direction.DOWN) return;

        Optional<BlockPos> supporting = self.mainSupportingBlockPos;
        if (supporting.isPresent() && !(offset > 1.0E-5F)) {
            cir.setReturnValue(supporting.get());
            return;
        }
        BlockPos below = CompatMath.fastBlockPos(this.position.add(Vec3.atLowerCornerOf(gravityDirection.getNormal()).scale(offset)));
        if (supporting.isEmpty()) {
            cir.setReturnValue(below);
            return;
        }
        // vanilla's atY(floor(y - offset)): keep the supporting block's sideways position, take the depth from the offset point
        BlockPos pos = supporting.get();
        cir.setReturnValue(switch (gravityDirection.getAxis()) {
            case X -> new BlockPos(below.getX(), pos.getY(), pos.getZ());
            case Y -> new BlockPos(pos.getX(), below.getY(), pos.getZ());
            case Z -> new BlockPos(pos.getX(), pos.getY(), below.getZ());
        });
    }

    // Rotations are player-relative under changed gravity, but lookAt (/tp facing, /teleport ... facing) builds them from a
    // world vector. Hand vanilla a target whose offset from its anchor point is that vector in the player frame.
    @ModifyVariable(
            method = "lookAt(Lnet/minecraft/commands/arguments/EntityAnchorArgument$Anchor;Lnet/minecraft/world/phys/Vec3;)V",
            at = @At("HEAD"),
            argsOnly = true
    )
    private Vec3 gravity_api$lookAtInPlayerFrame(Vec3 target, @Local(argsOnly = true) EntityAnchorArgument.Anchor anchor) {
        Entity self = (Entity) (Object) this;
        if (RotationUtil.isUpright(GravityChangerAPI.getGravityDirection(self), GravityChangerAPI.getViewGravityVector(self))) return target;

        Vec3 from = anchor == EntityAnchorArgument.Anchor.EYES ? this.getEyePosition() : this.position;
        return anchor.apply(self).add(RotationUtil.viewWorldToPlayer(target.subtract(from), self));
    }

    // yaw is in the view frame; lay the player's walking input flat on the snapped floor (velocity's frame)
    // shortcut: players only; mobs steer from world-space targets, so revisit with mob pathing under off-axis gravity.
    @ModifyExpressionValue(
            method = "moveRelative",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getInputVector(Lnet/minecraft/world/phys/Vec3;FF)Lnet/minecraft/world/phys/Vec3;")
    )
    private Vec3 gravity_api$inputAlongFloor(Vec3 input) {
        return (Object) this instanceof Player ? RotationUtil.viewInputToPlayer(input, (Entity) (Object) this) : input;
    }

    // NeoForge's EntityTickEvent skips passengers, which tick through rideTick
    @Inject(method = "rideTick", at = @At("TAIL"))
    private void gravity_api$tickRiderGravity(CallbackInfo ci) {
        GravityChangerMod.tickGravity((Entity) (Object) this);
    }

    // Bubble columns push along world up/down; velocity is stored player-relative, so do their math in world space
    @ModifyExpressionValue(
            method = {"onAboveBubbleCol", "onInsideBubbleColumn"},
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;getDeltaMovement()Lnet/minecraft/world/phys/Vec3;")
    )
    private Vec3 gravity_api$bubbleVelocityToWorld(Vec3 velocity) {
        Direction gravityDirection = GravityChangerAPI.getGravityDirection((Entity) (Object) this);
        return gravityDirection == Direction.DOWN ? velocity : RotationUtil.vecPlayerToWorld(velocity, gravityDirection);
    }

    @WrapOperation(
            method = {"onAboveBubbleCol", "onInsideBubbleColumn"},
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Entity;setDeltaMovement(DDD)V")
    )
    private void gravity_api$bubbleVelocityFromWorld(Entity entity, double x, double y, double z, Operation<Void> original) {
        Direction gravityDirection = GravityChangerAPI.getGravityDirection(entity);
        if (gravityDirection == Direction.DOWN) {
            original.call(entity, x, y, z);
            return;
        }
        Vec3 velocity = RotationUtil.vecWorldToPlayer(new Vec3(x, y, z), gravityDirection);
        original.call(entity, velocity.x, velocity.y, velocity.z);
    }

    @Inject(method = "getGravity", at = @At("RETURN"), cancellable = true)
    private void gravity_api$scaleGravity(CallbackInfoReturnable<Double> cir) {
        cir.setReturnValue(cir.getReturnValue() * GravityChangerAPI.getGravityStrength((Entity) (Object) this));
    }

    @Inject(
            method = "getEyePosition()Lnet/minecraft/world/phys/Vec3;",
            at = @At("HEAD"),
            cancellable = true
    )
    private void inject_getEyePos(CallbackInfoReturnable<Vec3> cir) {
        Direction gravityDirection = GravityChangerAPI.getGravityDirection((Entity)(Object)this);
        if (gravityDirection == Direction.DOWN) return;

        cir.setReturnValue(RotationUtil.vecPlayerToWorld(0.0D, this.eyeHeight, 0.0D, gravityDirection).add(this.position));
    }

    @Inject(
            method = "getEyePosition(F)Lnet/minecraft/world/phys/Vec3;",
            at = @At("HEAD"),
            cancellable = true
    )
    private void inject_getCameraPosVec(float tickDelta, CallbackInfoReturnable<Vec3> cir) {
        Direction gravityDirection = GravityChangerAPI.getGravityDirection((Entity)(Object)this);
        if (gravityDirection == Direction.DOWN) return;

        Vec3 vec3d = RotationUtil.vecPlayerToWorld(0.0D, this.eyeHeight, 0.0D, gravityDirection);

        double d = Mth.lerp((double) tickDelta, this.xo, this.getX()) + vec3d.x;
        double e = Mth.lerp((double) tickDelta, this.yo, this.getY()) + vec3d.y;
        double f = Mth.lerp((double) tickDelta, this.zo, this.getZ()) + vec3d.z;
        cir.setReturnValue(new Vec3(d, e, f));
    }

    @Inject(
            method = "getLightLevelDependentMagicValue",
            at = @At("HEAD"),
            cancellable = true
    )
    private void inject_getBrightnessAtFEyes(CallbackInfoReturnable<Float> cir) {
        Direction gravityDirection = GravityChangerAPI.getGravityDirection((Entity)(Object)this);
        if (gravityDirection == Direction.DOWN) return;

        cir.setReturnValue(this.level.hasChunkAt(this.getBlockX(), this.getBlockZ()) ? this.level.getLightLevelDependentMagicValue(CompatMath.fastBlockPos(this.getEyePosition())) : 0.0F);
    }

    @ModifyVariable(
            method = "move",
            at = @At("HEAD"),
            ordinal = 0,
            argsOnly = true)
    private Vec3 modify_move_Vec3d_0_0(Vec3 vec3d) {
        Direction gravityDirection = GravityChangerAPI.getGravityDirection((Entity)(Object)this);
        if (gravityDirection == Direction.DOWN) {
            return vec3d;
        }

        return RotationUtil.vecPlayerToWorld(vec3d, gravityDirection);
    }


    @ModifyArg(
            method = "move",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/phys/Vec3;multiply(Lnet/minecraft/world/phys/Vec3;)Lnet/minecraft/world/phys/Vec3;",
                    ordinal = 0
            ),
            index = 0
    )
    private Vec3 modify_move_multiply_0(Vec3 vec3d) {
        Direction gravityDirection = GravityChangerAPI.getGravityDirection((Entity)(Object)this);
        if (gravityDirection == Direction.DOWN) {
            return vec3d;
        }

        return RotationUtil.maskPlayerToWorld(vec3d, gravityDirection);
    }

    @ModifyVariable(
            method = "move",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/util/profiling/ProfilerFiller;pop()V",
                    ordinal = 0
            ),
            ordinal = 0
    )
    private Vec3 modify_move_Vec3d_0_1(Vec3 vec3d) {
        Direction gravityDirection = GravityChangerAPI.getGravityDirection((Entity)(Object)this);
        if (gravityDirection == Direction.DOWN) {
            return vec3d;
        }

        gravity_api$requestedMovement = RotationUtil.vecWorldToPlayer(vec3d, gravityDirection);
        gravity_api$collisionPending = gravity_api$collidedMovement != null; // whichever pop() hook runs second arms it
        return gravity_api$requestedMovement;
    }

    @ModifyVariable(
            method = "move",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/util/profiling/ProfilerFiller;pop()V",
                    ordinal = 0
            ),
            ordinal = 1
    )
    private Vec3 modify_move_Vec3d_1(Vec3 vec3d) {
        Direction gravityDirection = GravityChangerAPI.getGravityDirection((Entity)(Object)this);
        if (gravityDirection == Direction.DOWN) {
            return vec3d;
        }

        gravity_api$collidedMovement = RotationUtil.vecWorldToPlayer(vec3d, gravityDirection);
        gravity_api$collisionPending = gravity_api$requestedMovement != null;
        return gravity_api$collidedMovement;
    }

    // Mods that wrap move()'s setOnGroundWithMovement call (Sable / Create: Aeronautics) overwrite the collision flags with
    // world-space values, so under changed gravity the entity never lands. Re-apply the gravity-relative flags inside
    // setOnGroundWithMovement itself: every call-site wrapper ends by calling the real method, so this runs after them
    // regardless of mixin order. Only for calls made by move(); the movement-packet path keeps the client's onGround.
    @Unique private Vec3 gravity_api$requestedMovement;
    @Unique private Vec3 gravity_api$collidedMovement;
    @Unique private boolean gravity_api$collisionPending;

    @ModifyVariable(method = "setOnGroundWithMovement", at = @At("HEAD"), argsOnly = true)
    private boolean gravity_api$gravityRelativeOnGround(boolean onGround) {
        if (!this.gravity_api$collisionPending) return onGround;
        this.gravity_api$collisionPending = false;
        Entity self = (Entity) (Object) this;
        Vec3 requested = this.gravity_api$requestedMovement;
        Vec3 collided = this.gravity_api$collidedMovement;
        // vanilla 1.21.1 Entity#move, in the player frame
        self.horizontalCollision = !Mth.equal(requested.x, collided.x) || !Mth.equal(requested.z, collided.z);
        self.verticalCollision = requested.y != collided.y;
        self.verticalCollisionBelow = self.verticalCollision && requested.y < 0.0D;
        self.minorHorizontalCollision = self.horizontalCollision && this.isHorizontalCollisionMinor(collided);
        return self.verticalCollisionBelow;
    }

    @Inject(method = "move", at = @At("RETURN"))
    private void gravity_api$clearCollisionPending(CallbackInfo ci) {
        this.gravity_api$collisionPending = false;
        this.gravity_api$requestedMovement = null;
        this.gravity_api$collidedMovement = null;
    }

    @ModifyVariable(
            method = "collide(Lnet/minecraft/world/phys/Vec3;)Lnet/minecraft/world/phys/Vec3;",
            at = @At(
                    value = "INVOKE_ASSIGN",
                    target = "Lnet/minecraft/world/level/Level;getEntityCollisions(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/AABB;)Ljava/util/List;",
                    ordinal = 0
            ),
            ordinal = 0
    )
    private Vec3 modify_adjustMovementForCollisions_Vec3d_0(Vec3 vec3d) {
        Direction gravityDirection = GravityChangerAPI.getGravityDirection((Entity)(Object)this);
        if (gravityDirection == Direction.DOWN) {
            return vec3d;
        }

        return RotationUtil.vecWorldToPlayer(vec3d, gravityDirection);
    }

    @Inject(
            method = "collide(Lnet/minecraft/world/phys/Vec3;)Lnet/minecraft/world/phys/Vec3;",
            at = @At("RETURN"),
            cancellable = true
    )
    private void inject_adjustMovementForCollisions(CallbackInfoReturnable<Vec3> cir) {
        Direction gravityDirection = GravityChangerAPI.getGravityDirection((Entity)(Object)this);
        if (gravityDirection == Direction.DOWN) return;

        cir.setReturnValue(RotationUtil.vecPlayerToWorld(cir.getReturnValue(), gravityDirection));
    }

    @ModifyArgs(
            method = "collide(Lnet/minecraft/world/phys/Vec3;)Lnet/minecraft/world/phys/Vec3;",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/phys/AABB;expandTowards(DDD)Lnet/minecraft/world/phys/AABB;"
            )
    )
    private void redirect_adjustMovementForCollisions_stretch_0(Args args) {
        Vec3 rotate = new Vec3(args.get(0), args.get(1), args.get(2));
        rotate = RotationUtil.vecPlayerToWorld(rotate, GravityChangerAPI.getGravityDirection((Entity)(Object)this));
        args.set(0, rotate.x);
        args.set(1, rotate.y);
        args.set(2, rotate.z);
    }

    // collide() works in player space between its entry/exit hooks; rotate its box offsets back to world space
    @ModifyArgs(
            method = "collide(Lnet/minecraft/world/phys/Vec3;)Lnet/minecraft/world/phys/Vec3;",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/phys/AABB;move(DDD)Lnet/minecraft/world/phys/AABB;"
            )
    )
    private void redirect_adjustMovementForCollisions_offset(Args args) {
        Vec3 rotate = new Vec3(args.get(0), args.get(1), args.get(2));
        rotate = RotationUtil.vecPlayerToWorld(rotate, GravityChangerAPI.getGravityDirection((Entity)(Object)this));
        args.set(0, rotate.x);
        args.set(1, rotate.y);
        args.set(2, rotate.z);
    }

    // Leash pulls add a world-space vector to the player-space velocity. Wrapping the call site (not
    // Leashable's private method, which Sable @Overwrites) also covers Boat and any mod's own pull.
    @WrapOperation(
            method = "baseTick",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/world/entity/Leashable;tickLeash(Lnet/minecraft/world/entity/Entity;)V")
    )
    private void gravity_api$leashPullInEntityFrame(Entity leashed, Operation<Void> original) {
        Direction gravityDirection = GravityChangerAPI.getGravityDirection(leashed);
        if (gravityDirection == Direction.DOWN) {
            original.call(leashed);
            return;
        }
        Vec3 before = leashed.getDeltaMovement();
        original.call(leashed);
        Vec3 pull = leashed.getDeltaMovement().subtract(before);
        leashed.setDeltaMovement(before.add(RotationUtil.vecWorldToPlayer(pull, gravityDirection)));
    }

    // 1.21 step-up tries candidate heights with collideWithShapes directly: player-space in, player-space out
    @WrapOperation(
            method = "collide(Lnet/minecraft/world/phys/Vec3;)Lnet/minecraft/world/phys/Vec3;",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/Entity;collideWithShapes(Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;Ljava/util/List;)Lnet/minecraft/world/phys/Vec3;"
            )
    )
    private Vec3 gravity_api$stepCollide(Vec3 movement, AABB box, List<VoxelShape> shapes, Operation<Vec3> original) {
        Entity entity = (Entity)(Object)this;
        Direction gravityDirection = GravityChangerAPI.getGravityDirection(entity);
        if (gravityDirection == Direction.DOWN) return original.call(movement, box, shapes);
        Vec3 world = redirect_adjustMovementForCollisions_adjustMovementForCollisions_0(RotationUtil.vecPlayerToWorld(movement, gravityDirection), box, shapes, entity);
        return RotationUtil.vecWorldToPlayer(world, gravityDirection);
    }

    // Vanilla measures step heights along world Y; measure along the player's up axis instead.
    @WrapOperation(
            method = "collide(Lnet/minecraft/world/phys/Vec3;)Lnet/minecraft/world/phys/Vec3;",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/Entity;collectCandidateStepUpHeights(Lnet/minecraft/world/phys/AABB;Ljava/util/List;FF)[F"
            )
    )
    private float[] gravity_api$stepHeights(AABB box, List<VoxelShape> colliders, float maxUpStep, float currentY, Operation<float[]> original) {
        Direction gravityDirection = GravityChangerAPI.getGravityDirection((Entity)(Object)this);
        if (gravityDirection == Direction.DOWN) return original.call(box, colliders, maxUpStep, currentY);
        Direction up = RotationUtil.dirPlayerToWorld(Direction.UP, gravityDirection);
        int sign = up.getAxisDirection().getStep();
        double boxBottom = RotationUtil.boxWorldToPlayer(box, gravityDirection).minY;
        FloatSet heights = new FloatArraySet(4);
        for (VoxelShape shape : colliders) {
            DoubleList coords = shape.getCoords(up.getAxis());
            for (int i = 0; i < coords.size(); i++) {
                // iterate in increasing player-up order so the early break matches vanilla
                double coord = coords.getDouble(sign > 0 ? i : coords.size() - 1 - i) * sign;
                float height = (float)(coord - boxBottom);
                if (height < 0.0F || height == currentY) continue;
                if (height > maxUpStep) break;
                heights.add(height);
            }
        }
        float[] result = heights.toFloatArray();
        FloatArrays.unstableSort(result);
        return result;
    }

    // Vanilla subtracts the world-Y offset between the start box and the step box; use the player-up offset.
    @ModifyArg(
            method = "collide(Lnet/minecraft/world/phys/Vec3;)Lnet/minecraft/world/phys/Vec3;",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/phys/Vec3;add(DDD)Lnet/minecraft/world/phys/Vec3;"
            ),
            index = 1
    )
    private double gravity_api$stepOffset(double y, @Local(ordinal = 0) AABB start, @Local(ordinal = 1) AABB stepStart) {
        Direction gravityDirection = GravityChangerAPI.getGravityDirection((Entity)(Object)this);
        if (gravityDirection == Direction.DOWN) return y;
        return -(RotationUtil.boxWorldToPlayer(start, gravityDirection).minY - RotationUtil.boxWorldToPlayer(stepStart, gravityDirection).minY);
    }

    @ModifyVariable(
            method = "collideBoundingBox(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;Lnet/minecraft/world/level/Level;Ljava/util/List;)Lnet/minecraft/world/phys/Vec3;",
            at = @At("HEAD"),
            ordinal = 0
    )
    private static Vec3 modify_adjustMovementForCollisions_Vec3d_0(Vec3 vec3d, Entity entity) {
        if (entity == null) {
            return vec3d;
        }

        Direction gravityDirection = GravityChangerAPI.getGravityDirection(entity);
        if (gravityDirection == Direction.DOWN) {
            return vec3d;
        }

        return RotationUtil.vecPlayerToWorld(vec3d, gravityDirection);
    }

    @Inject(
            method = "collideBoundingBox(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;Lnet/minecraft/world/level/Level;Ljava/util/List;)Lnet/minecraft/world/phys/Vec3;",
            at = @At("RETURN"),
            cancellable = true
    )
    private static void inject_adjustMovementForCollisions(Entity entity, Vec3 movement, AABB entityBoundingBox, Level level, List<VoxelShape> collisions, CallbackInfoReturnable<Vec3> cir) {
        if (entity == null) return;

        Direction gravityDirection = GravityChangerAPI.getGravityDirection(entity);
        if (gravityDirection == Direction.DOWN) return;

        cir.setReturnValue(RotationUtil.vecWorldToPlayer(cir.getReturnValue(), gravityDirection));
    }

    @Redirect(
            method = "collideBoundingBox(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;Lnet/minecraft/world/level/Level;Ljava/util/List;)Lnet/minecraft/world/phys/Vec3;",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/entity/Entity;collideWithShapes(Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;Ljava/util/List;)Lnet/minecraft/world/phys/Vec3;",
                    ordinal = 0
            )
    )
    private static Vec3 redirect_adjustMovementForCollisions_adjustMovementForCollisions_0(Vec3 movement, AABB entityBoundingBox, List<VoxelShape> collisions, Entity entity) {
        Direction gravityDirection;
        if(entity == null || (gravityDirection = GravityChangerAPI.getGravityDirection(entity)) == Direction.DOWN) {
            return collideWithShapes(movement, entityBoundingBox, collisions);
        }

        Vec3 playerMovement = RotationUtil.vecWorldToPlayer(movement, gravityDirection);
        double playerMovementX = playerMovement.x;
        double playerMovementY = playerMovement.y;
        double playerMovementZ = playerMovement.z;
        Direction directionX = RotationUtil.dirPlayerToWorld(Direction.EAST, gravityDirection);
        Direction directionY = RotationUtil.dirPlayerToWorld(Direction.UP, gravityDirection);
        Direction directionZ = RotationUtil.dirPlayerToWorld(Direction.SOUTH, gravityDirection);
        if (playerMovementY != 0.0D) {
            playerMovementY = Shapes.collide(directionY.getAxis(), entityBoundingBox, collisions, playerMovementY * directionY.getAxisDirection().getStep()) * directionY.getAxisDirection().getStep();
            if (playerMovementY != 0.0D) {
                entityBoundingBox = entityBoundingBox.move(RotationUtil.vecPlayerToWorld(0.0D, playerMovementY, 0.0D, gravityDirection));
            }
        }

        boolean isZLargerThanX = Math.abs(playerMovementX) < Math.abs(playerMovementZ);
        if (isZLargerThanX && playerMovementZ != 0.0D) {
            playerMovementZ = Shapes.collide(directionZ.getAxis(), entityBoundingBox, collisions, playerMovementZ * directionZ.getAxisDirection().getStep()) * directionZ.getAxisDirection().getStep();
            if (playerMovementZ != 0.0D) {
                entityBoundingBox = entityBoundingBox.move(RotationUtil.vecPlayerToWorld(0.0D, 0.0D, playerMovementZ, gravityDirection));
            }
        }

        if (playerMovementX != 0.0D) {
            playerMovementX = Shapes.collide(directionX.getAxis(), entityBoundingBox, collisions, playerMovementX * directionX.getAxisDirection().getStep()) * directionX.getAxisDirection().getStep();
            if (!isZLargerThanX && playerMovementX != 0.0D) {
                entityBoundingBox = entityBoundingBox.move(RotationUtil.vecPlayerToWorld(playerMovementX, 0.0D, 0.0D, gravityDirection));
            }
        }

        if (!isZLargerThanX && playerMovementZ != 0.0D) {
            playerMovementZ = Shapes.collide(directionZ.getAxis(), entityBoundingBox, collisions, playerMovementZ * directionZ.getAxisDirection().getStep()) * directionZ.getAxisDirection().getStep();
        }

        return RotationUtil.vecPlayerToWorld(playerMovementX, playerMovementY, playerMovementZ, gravityDirection);
    }

    //@Inject(
    //        method = "collideBoundingBox(Lnet/minecraft/world/entity/Entity;Lnet/minecraft/world/phys/Vec3;Lnet/minecraft/world/phys/AABB;Lnet/minecraft/world/level/Level;Ljava/util/List;)Lnet/minecraft/world/phys/Vec3;",
    //        at = @At(
    //                value = "INVOKE",
    //                target = "Lcom/google/common/collect/ImmutableList$Builder;addAll(Ljava/lang/Iterable;)Lcom/google/common/collect/ImmutableList$Builder;",
    //                ordinal = 1,
    //                shift = At.Shift.AFTER,
    //                remap = false
    //        ),
    //        locals = LocalCapture.CAPTURE_FAILHARD,
    //        cancellable = true)
    //private static void redirect_adjustMovementForCollisions_adjustMovementForCollisions_0(Entity entity, Vec3d movement, Box entityBoundingBox, World level, List<VoxelShape> collisions, CallbackInfoReturnable<Vec3d> cir, ImmutableList.Builder<VoxelShape> builder) {
    //    Direction gravityDirection;
    //    List<VoxelShape> collisionsProper = builder.build();
    //    if(entity == null || (gravityDirection = GravityChangerAPI.getGravityDirection(entity)) == Direction.DOWN) {
    //        return;
    //    }
//
    //    Vec3d playerMovement = RotationUtil.vecWorldToPlayer(movement, gravityDirection);
    //    double playerMovementX = playerMovement.x;
    //    double playerMovementY = playerMovement.y;
    //    double playerMovementZ = playerMovement.z;
    //    Direction directionX = RotationUtil.dirPlayerToWorld(Direction.EAST, gravityDirection);
    //    Direction directionY = RotationUtil.dirPlayerToWorld(Direction.UP, gravityDirection);
    //    Direction directionZ = RotationUtil.dirPlayerToWorld(Direction.SOUTH, gravityDirection);
    //    if (playerMovementY != 0.0D) {
    //        playerMovementY = VoxelShapes.calculateMaxOffset(directionY.getAxis(), entityBoundingBox, collisionsProper, playerMovementY * directionY.getDirection().offset()) * directionY.getDirection().offset();
    //        if (playerMovementY != 0.0D) {
    //            entityBoundingBox = entityBoundingBox.offset(RotationUtil.vecPlayerToWorld(0.0D, playerMovementY, 0.0D, gravityDirection));
    //        }
    //    }
//
    //    boolean isZLargerThanX = Math.abs(playerMovementX) < Math.abs(playerMovementZ);
    //    if (isZLargerThanX && playerMovementZ != 0.0D) {
    //        playerMovementZ = VoxelShapes.calculateMaxOffset(directionZ.getAxis(), entityBoundingBox, collisionsProper, playerMovementZ * directionZ.getDirection().offset()) * directionZ.getDirection().offset();
    //        if (playerMovementZ != 0.0D) {
    //            entityBoundingBox = entityBoundingBox.offset(RotationUtil.vecPlayerToWorld(0.0D, 0.0D, playerMovementZ, gravityDirection));
    //        }
    //    }
//
    //    if (playerMovementX != 0.0D) {
    //        playerMovementX = VoxelShapes.calculateMaxOffset(directionX.getAxis(), entityBoundingBox, collisionsProper, playerMovementX * directionX.getDirection().offset()) * directionX.getDirection().offset();
    //        if (!isZLargerThanX && playerMovementX != 0.0D) {
    //            entityBoundingBox = entityBoundingBox.offset(RotationUtil.vecPlayerToWorld(playerMovementX, 0.0D, 0.0D, gravityDirection));
    //        }
    //    }
//
    //    if (!isZLargerThanX && playerMovementZ != 0.0D) {
    //        playerMovementZ = VoxelShapes.calculateMaxOffset(directionZ.getAxis(), entityBoundingBox, collisionsProper, playerMovementZ * directionZ.getDirection().offset()) * directionZ.getDirection().offset();
    //    }
    //    cir.setReturnValue(RotationUtil.vecPlayerToWorld(playerMovementX, playerMovementY, playerMovementZ, gravityDirection));
    //}

    @ModifyArgs(
            method = "isInWall",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/phys/AABB;ofSize(Lnet/minecraft/world/phys/Vec3;DDD)Lnet/minecraft/world/phys/AABB;",
                    ordinal = 0
            )
    )
    private void modify_isInsideWall_of_0(Args args) {
        Vec3 rotate = new Vec3(args.get(1), args.get(2), args.get(3));
        rotate = RotationUtil.vecPlayerToWorld(rotate, GravityChangerAPI.getGravityDirection((Entity)(Object)this));
        args.set(1, rotate.x);
        args.set(2, rotate.y);
        args.set(3, rotate.z);
    }

    @ModifyArg(
            method = "getDirection",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/core/Direction;fromYRot(D)Lnet/minecraft/core/Direction;"
            )
    )
    private double redirect_getHorizontalFacing_getYaw_0(double rotation) {
        return RotationUtil.rotPlayerToWorld((float) rotation, this.getXRot(), (Entity)(Object)this).x;
    }

    @Inject(
            method = "spawnSprintParticle",
            at = @At("HEAD"),
            cancellable = true
    )
    private void inject_spawnSprintingParticles(CallbackInfo ci) {
        Direction gravityDirection = GravityChangerAPI.getGravityDirection((Entity)(Object)this);
        if (gravityDirection == Direction.DOWN) return;

        ci.cancel();

        Vec3 floorPos = this.position().subtract(RotationUtil.vecPlayerToWorld(0.0D, 0.20000000298023224D, 0.0D, gravityDirection));

        BlockPos blockPos = CompatMath.fastBlockPos(floorPos);
        BlockState blockState = this.level.getBlockState(blockPos);
        if (blockState.getRenderShape() != RenderShape.INVISIBLE) {
            Vec3 particlePos = this.position().add(RotationUtil.vecPlayerToWorld((this.random.nextDouble() - 0.5D) * (double) this.dimensions.width(), 0.1D, (this.random.nextDouble() - 0.5D) * (double) this.dimensions.width(), gravityDirection));
            Vec3 playerVelocity = this.getDeltaMovement();
            Vec3 particleVelocity = RotationUtil.vecPlayerToWorld(playerVelocity.x * -4.0D, 1.5D, playerVelocity.z * -4.0D, gravityDirection);
            this.level.addParticle(new BlockParticleOption(ParticleTypes.BLOCK, blockState), particlePos.x, particlePos.y, particlePos.z, particleVelocity.x, particleVelocity.y, particleVelocity.z);
        }
    }

    // NeoForge applies fluid pushing per fluid type in this lambda of updateFluidHeightAndDoFluidPushing(); recheck on NeoForge updates
    @ModifyVariable(
            method = "lambda$updateFluidHeightAndDoFluidPushing$22",
            at = @At(
                    value = "INVOKE_ASSIGN",
                    target = "Lnet/minecraft/world/entity/Entity;getDeltaMovement()Lnet/minecraft/world/phys/Vec3;",
                    ordinal = 0
            ),
            ordinal = 0
    )
    private Vec3 modify_updateMovementInFluid_Vec3d_0(Vec3 vec3d) {
        Direction gravityDirection = GravityChangerAPI.getGravityDirection((Entity)(Object)this);
        if (gravityDirection == Direction.DOWN) {
            return vec3d;
        }

        return RotationUtil.vecPlayerToWorld(vec3d, gravityDirection);
    }

    @ModifyArg(
            method = "lambda$updateFluidHeightAndDoFluidPushing$22",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/phys/Vec3;add(Lnet/minecraft/world/phys/Vec3;)Lnet/minecraft/world/phys/Vec3;",
                    ordinal = 0
            ),
            index = 0
    )
    private Vec3 modify_updateMovementInFluid_add_0(Vec3 vec3d) {
        Direction gravityDirection = GravityChangerAPI.getGravityDirection((Entity)(Object)this);
        if (gravityDirection == Direction.DOWN) {
            return vec3d;
        }

        return RotationUtil.vecWorldToPlayer(vec3d, gravityDirection);
    }


    @Inject(
            method = "push(Lnet/minecraft/world/entity/Entity;)V",
            at = @At("HEAD"),
            cancellable = true
    )
    private void inject_pushAwayFrom(Entity entity, CallbackInfo ci) {
        Direction gravityDirection = GravityChangerAPI.getGravityDirection((Entity)(Object)this);
        Direction otherGravityDirection = GravityChangerAPI.getGravityDirection(entity);

        if (gravityDirection == Direction.DOWN && otherGravityDirection == Direction.DOWN) return;

        ci.cancel();

        if (!this.isPassengerOfSameVehicle(entity)) {
            if (!entity.noPhysics && !this.noPhysics) {
                Vec3 entityOffset = entity.getBoundingBox().getCenter().subtract(this.getBoundingBox().getCenter());

                {
                    Vec3 playerEntityOffset = RotationUtil.vecWorldToPlayer(entityOffset, gravityDirection);
                    double dx = playerEntityOffset.x;
                    double dz = playerEntityOffset.z;
                    double f = Mth.absMax(dx, dz);
                    if (f >= 0.009999999776482582D) {
                        f = Math.sqrt(f);
                        dx /= f;
                        dz /= f;
                        double g = 1.0D / f;
                        if (g > 1.0D) {
                            g = 1.0D;
                        }

                        dx *= g;
                        dz *= g;
                        dx *= 0.05000000074505806D;
                        dz *= 0.05000000074505806D;
                        if (!this.isVehicle() && ((Entity) (Object) this).isPushable()) {
                            this.push(-dx, 0.0D, -dz);
                        }
                    }
                }

                {
                    Vec3 entityEntityOffset = RotationUtil.vecWorldToPlayer(entityOffset, otherGravityDirection);
                    double dx = entityEntityOffset.x;
                    double dz = entityEntityOffset.z;
                    double f = Mth.absMax(dx, dz);
                    if (f >= 0.009999999776482582D) {
                        f = Math.sqrt(f);
                        dx /= f;
                        dz /= f;
                        double g = 1.0D / f;
                        if (g > 1.0D) {
                            g = 1.0D;
                        }

                        dx *= g;
                        dz *= g;
                        dx *= 0.05000000074505806D;
                        dz *= 0.05000000074505806D;
                        if (!entity.isVehicle() && entity.isPushable()) {
                            entity.push(dx, 0.0D, dz);
                        }
                    }
                }
            }
        }
    }

    @Inject(
            method = "checkBelowWorld",
            at = @At("HEAD")
    )
    private void inject_attemptTickInVoid(CallbackInfo ci) {
        if (GravityChangerConfig.voidDamageAboveWorld && this.getY() > (double) (this.level.getMaxBuildHeight() + 256)) {
            this.onBelowWorld();
        }
    }

    @ModifyArgs(
            method = "isFree(DDD)Z",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/world/phys/AABB;move(DDD)Lnet/minecraft/world/phys/AABB;",
                    ordinal = 0
            )
    )
    private void redirect_doesNotCollide_offset_0(Args args) {
        Vec3 rotate = new Vec3(args.get(0), args.get(1), args.get(2));
        rotate = RotationUtil.vecPlayerToWorld(rotate, GravityChangerAPI.getGravityDirection((Entity)(Object)this));
        args.set(0, rotate.x);
        args.set(1, rotate.y);
        args.set(2, rotate.z);
    }


    @ModifyVariable(
            method = "updateFluidOnEyes",
            at = @At(
                    value = "STORE"
            ),
            ordinal = 0
    )
    private double submergedInWaterEyeFix(double d) {
        d = this.getEyePosition().y();
        return d;
    }

    @ModifyVariable(
            method = "updateFluidOnEyes",
            at = @At(
                    value = "STORE"
            ),
            ordinal = 0
    )
    private BlockPos submergedInWaterPosFix(BlockPos blockpos) {
        blockpos = CompatMath.fastBlockPos(this.getEyePosition());
        return blockpos;
    }


}
