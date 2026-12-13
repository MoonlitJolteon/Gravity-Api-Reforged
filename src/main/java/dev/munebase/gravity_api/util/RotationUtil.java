package dev.munebase.gravity_api.util;

import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import java.util.concurrent.ConcurrentHashMap;
import java.util.Map;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.util.Mth;
import dev.munebase.gravity_api.api.GravityChangerAPI;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.joml.Quaternionf;
import org.joml.Vector2f;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.List;
import org.jetbrains.annotations.Nullable;

public abstract class RotationUtil {
    record VecTransform(Vec3i pos, Vec3i sign){}

    public static boolean equal(Vector3f a, Vector3f b){
        return Mth.equal(a.x(), b.x()) &&
                Mth.equal(a.y(), b.y()) &&
                Mth.equal(a.z(), b.z());
    }

    private static final Vec3i[] ALL_TRANSFORMATIONS = {
            new Vec3i(0, 1, 2),
            new Vec3i(0, 2, 1),
            new Vec3i(2, 1, 0),
            new Vec3i(2, 0, 1),
            new Vec3i(1, 2, 0),
            new Vec3i(1, 0, 2)
    };
    private static final Vec3i[] ALL_SIGNS = {
            new Vec3i(1, 1, 1),
            new Vec3i(1, 1, -1),
            new Vec3i(1, -1, 1),
            new Vec3i(1, -1, -1),
            new Vec3i(-1, 1, 1),
            new Vec3i(-1, 1, -1),
            new Vec3i(-1, -1, 1),
            new Vec3i(-1, -1, -1)
    };
    private static Vector3f transform(Vector3f v, VecTransform t){
        Vec3i position = t.pos;
        Vec3i sign = t.sign;
        float[] a = {v.x(), v.y(), v.z()};
        return new Vector3f((float)a[position.getX()]*(float)sign.getX(), (float)a[position.getY()]*(float)sign.getY(), (float)a[position.getZ()]*(float)sign.getZ());
    }

    private static Vec3 transform(Vec3 v, VecTransform t){
        Vec3i position = t.pos;
        Vec3i sign = t.sign;
        double[] a = {v.x(), v.y(), v.z()};
        return new Vec3((float)a[position.getX()]*(float)sign.getX(), (float)a[position.getY()]*(float)sign.getY(), (float)a[position.getZ()]*(float)sign.getZ());
    }

    private static final List<VecTransform> VEC_WORLD_TO_PLAYER = new ArrayList<>();
    private static final List<VecTransform> VEC_PLAYER_TO_WORLD = new ArrayList<>();
    static {
        for(Direction d : Direction.values()) {
            //Camera Rotation
            Vector3f cameraRotation = new Vector3f(1,2,3);
            cameraRotation.rotate(getCameraRotationQuaternion(d));
            //Camera Rotation
            Vector3f worldRotation = new Vector3f(1,2,3);
            worldRotation.rotate(getWorldRotationQuaternion(d));
            //Test Vector (Before rotation)
            Vector3f test = new Vector3f(1,2,3);
            for (Vec3i pos : ALL_TRANSFORMATIONS) {
                for (Vec3i sign : ALL_SIGNS) {
                    VecTransform vt = new VecTransform(pos, sign);
                    if(equal(worldRotation, transform(test, vt))){
                        VEC_WORLD_TO_PLAYER.add(vt);
                    }
                    if(equal(cameraRotation, transform(test, vt))){
                        VEC_PLAYER_TO_WORLD.add(vt);
                    }
                }
            }
        }
    }

    private static final Direction[][] DIR_WORLD_TO_PLAYER = new Direction[6][];
    static {
        for(Direction gravityDirection : Direction.values()) {
            DIR_WORLD_TO_PLAYER[gravityDirection.get3DDataValue()] = new Direction[6];
            for(Direction direction : Direction.values()) {
                Vec3 directionVector = Vec3.atLowerCornerOf(direction.getNormal());
                directionVector = RotationUtil.vecWorldToPlayer(directionVector, gravityDirection);
                DIR_WORLD_TO_PLAYER[gravityDirection.get3DDataValue()][direction.get3DDataValue()] = Direction.getNearest(directionVector.x, directionVector.y, directionVector.z);
            }
        }
    }

    /**
     * The axis collision uses for an off-axis gravity vector: the nearest one, except that current is kept until
     * another axis is clearly closer, so a vector near 45° doesn't flip the hitbox back and forth.
     */
    public static Direction snapGravity(Vec3 gravity, Direction current) {
        Direction nearest = Direction.getNearest(gravity.x, gravity.y, gravity.z);
        Vec3 unit = gravity.normalize();
        double margin = 0.05D; // dot product, about 3° either side of the 45° boundary
        return unit.dot(Vec3.atLowerCornerOf(current.getNormal())) + margin >= unit.dot(Vec3.atLowerCornerOf(nearest.getNormal())) ? current : nearest;
    }

    public static Direction dirWorldToPlayer(Direction direction, Direction gravityDirection) {
        return DIR_WORLD_TO_PLAYER[gravityDirection.get3DDataValue()][direction.get3DDataValue()];
    }

    private static final Direction[][] DIR_PLAYER_TO_WORLD = new Direction[6][];
    static {
        for(Direction gravityDirection : Direction.values()) {
            DIR_PLAYER_TO_WORLD[gravityDirection.get3DDataValue()] = new Direction[6];
            for(Direction direction : Direction.values()) {
                Vec3 directionVector = Vec3.atLowerCornerOf(direction.getNormal());
                directionVector = RotationUtil.vecPlayerToWorld(directionVector, gravityDirection);
                DIR_PLAYER_TO_WORLD[gravityDirection.get3DDataValue()][direction.get3DDataValue()] = Direction.getNearest(directionVector.x, directionVector.y, directionVector.z);
            }
        }
    }

    public static Direction dirPlayerToWorld(Direction direction, Direction gravityDirection) {
        return DIR_PLAYER_TO_WORLD[gravityDirection.get3DDataValue()][direction.get3DDataValue()];
    }

    public static Vec3 vecWorldToPlayer(double x, double y, double z, Direction gravityDirection) {
        return vecWorldToPlayer(new Vec3(x, y, z), gravityDirection);
    }

    public static Vec3 vecWorldToPlayer(Vec3 vec3d, Direction gravityDirection) {
        return transform(vec3d, VEC_WORLD_TO_PLAYER.get(gravityDirection.get3DDataValue()));
    }

    public static Vec3 vecPlayerToWorld(double x, double y, double z, Direction gravityDirection) {
        return vecPlayerToWorld(new Vec3(x, y, z), gravityDirection);
    }

    public static Vec3 vecPlayerToWorld(Vec3 vec3d, Direction gravityDirection) {
        return transform(vec3d, VEC_PLAYER_TO_WORLD.get(gravityDirection.get3DDataValue()));
    }

    public static Vector3f vecWorldToPlayer(float x, float y, float z, Direction gravityDirection) {
        return vecWorldToPlayer(new Vector3f(x, y, z), gravityDirection);
    }

    public static Vector3f vecWorldToPlayer(Vector3f vec3f, Direction gravityDirection) {
        return transform(vec3f, VEC_WORLD_TO_PLAYER.get(gravityDirection.get3DDataValue()));
    }

    public static Vector3f vecPlayerToWorld(float x, float y, float z, Direction gravityDirection) {
        return vecPlayerToWorld(new Vector3f(x, y, z), gravityDirection);
    }

    public static Vector3f vecPlayerToWorld(Vector3f vec3f, Direction gravityDirection) {
        return transform(vec3f, VEC_PLAYER_TO_WORLD.get(gravityDirection.get3DDataValue()));
    }

    public static Vec3 maskWorldToPlayer(double x, double y, double z, Direction gravityDirection) {
        VecTransform vt = VEC_WORLD_TO_PLAYER.get(gravityDirection.get3DDataValue());
        vt = new VecTransform(vt.pos, new Vec3i(1,1,1));
        return transform(new Vec3(x, y, z), vt);
    }

    public static Vec3 maskWorldToPlayer(Vec3 vec3d, Direction gravityDirection) {
        return maskWorldToPlayer(vec3d.x, vec3d.y, vec3d.z, gravityDirection);
    }

    public static Vec3 maskPlayerToWorld(double x, double y, double z, Direction gravityDirection) {
        VecTransform vt = VEC_PLAYER_TO_WORLD.get(gravityDirection.get3DDataValue());
        vt = new VecTransform(vt.pos, new Vec3i(1,1,1));
        return transform(new Vec3(x, y, z), vt);
    }

    public static Vec3 maskPlayerToWorld(Vec3 vec3d, Direction gravityDirection) {
        return maskPlayerToWorld(vec3d.x, vec3d.y, vec3d.z, gravityDirection);
    }

    public static AABB boxWorldToPlayer(AABB box, Direction gravityDirection) {
        return new AABB(
                RotationUtil.vecWorldToPlayer(box.minX, box.minY, box.minZ, gravityDirection),
                RotationUtil.vecWorldToPlayer(box.maxX, box.maxY, box.maxZ, gravityDirection)
        );
    }

    /** Rotates a box built around {@code origin} for normal gravity into {@code gravityDirection}, still anchored at origin. */
    public static AABB boxAroundOrigin(AABB box, Vec3 origin, Direction gravityDirection) {
        box = box.move(origin.reverse());
        if (gravityDirection.getAxisDirection() == Direction.AxisDirection.POSITIVE) {
            box = box.move(0.0D, -1.0E-6D, 0.0D);
        }
        return boxPlayerToWorld(box, gravityDirection).move(origin);
    }

    private static final Map<VoxelShape, VoxelShape[]> ROTATED_BLOCK_SHAPES = new ConcurrentHashMap<>();

    /** A block-local shape built for normal gravity, turned so its "up" is the given gravity's up. Cached: callers pass constant shapes. */
    public static VoxelShape blockShapePlayerToWorld(VoxelShape shape, Direction gravityDirection) {
        if (gravityDirection == Direction.DOWN || shape.isEmpty()) return shape;
        VoxelShape[] byDirection = ROTATED_BLOCK_SHAPES.computeIfAbsent(shape, s -> new VoxelShape[6]);
        VoxelShape rotated = byDirection[gravityDirection.ordinal()];
        if (rotated == null) byDirection[gravityDirection.ordinal()] = rotated = rotateBlockShape(shape, gravityDirection); // racing threads compute the same value
        return rotated;
    }

    private static VoxelShape rotateBlockShape(VoxelShape shape, Direction gravityDirection) {
        VoxelShape rotated = Shapes.empty();
        for (AABB box : shape.toAabbs()) {
            AABB turned = boxPlayerToWorld(box.move(-0.5D, -0.5D, -0.5D), gravityDirection).move(0.5D, 0.5D, 0.5D);
            rotated = Shapes.or(rotated, Shapes.create(turned));
        }
        return rotated.optimize();
    }

    public static AABB boxPlayerToWorld(AABB box, Direction gravityDirection) {
        return new AABB(
                RotationUtil.vecPlayerToWorld(box.minX, box.minY, box.minZ, gravityDirection),
                RotationUtil.vecPlayerToWorld(box.maxX, box.maxY, box.maxZ, gravityDirection)
        );
    }

    public static Vector2f rotWorldToPlayer(float yaw, float pitch, Direction gravityDirection) {
        Vec3 vec3d = RotationUtil.vecWorldToPlayer(rotToVec(yaw, pitch), gravityDirection);
        return vecToRot(vec3d.x, vec3d.y, vec3d.z);
    }

    public static Vector2f rotWorldToPlayer(Vector2f vec2f, Direction gravityDirection) {
        return rotWorldToPlayer(vec2f.x, vec2f.y, gravityDirection);
    }

    public static Vector2f rotPlayerToWorld(float yaw, float pitch, Direction gravityDirection) {
        Vec3 vec3d = RotationUtil.vecPlayerToWorld(rotToVec(yaw, pitch), gravityDirection);
        return vecToRot(vec3d.x, vec3d.y, vec3d.z);
    }

    public static Vector2f rotPlayerToWorld(Vector2f vec2f, Direction gravityDirection) {
        return rotPlayerToWorld(vec2f.x, vec2f.y, gravityDirection);
    }

    public static Vec3 rotToVec(float yaw, float pitch) {
        double radPitch = pitch * 0.017453292;
        double radNegYaw = -yaw * 0.017453292;
        double cosNegYaw = Math.cos(radNegYaw);
        double sinNegYaw = Math.sin(radNegYaw);
        double cosPitch = Math.cos(radPitch);
        double sinPitch = Math.sin(radPitch);
        return new Vec3(sinNegYaw * cosPitch, -sinPitch, cosNegYaw * cosPitch);
    }

    public static Vector2f vecToRot(double x, double y, double z) {
        double sinPitch = -y;
        double radPitch = Math.asin(sinPitch);
        double cosPitch = Math.cos(radPitch);
        double sinNegYaw = x / cosPitch;
        double cosNegYaw = Mth.clamp(z / cosPitch, -1, 1);
        double radNegYaw = Math.acos(cosNegYaw);
        if(sinNegYaw < 0) radNegYaw = Math.PI * 2 - radNegYaw;

        return new Vector2f(Mth.wrapDegrees((float)(-radNegYaw) / 0.017453292F), (float)(radPitch) / 0.017453292F);
    }

    public static Vector2f vecToRot(Vec3 vec3d) {
        return vecToRot(vec3d.x, vec3d.y, vec3d.z);
    }

    public static Quaternionf getWorldRotationQuaternion(Direction gravityDirection) {
        return getRotationBetween(gravityDirection, Direction.DOWN);
    }

    /*
     * Off-axis gravity has two frames. The snapped frame (gravityDirection) holds velocity, collision and positions.
     * The view frame is the snapped frame tilted onto the gravity vector; yaw/pitch, the camera and the model live in it.
     * The tilt is the world rotation taking the vector onto the snapped axis; snapGravity's hysteresis keeps it under ~48°.
     */

    /** The tilt from gravityVector onto gravityDirection's axis, or null when the vector is on that axis. */
    public static @Nullable Quaternionf getTilt(Vec3 gravityVector, Direction gravityDirection) {
        Vec3 axis = Vec3.atLowerCornerOf(gravityDirection.getNormal());
        if (gravityVector.dot(axis) > 0.9999999D) return null;
        return QuaternionUtil.getRotationBetween(gravityVector, axis);
    }

    /** getWorldRotationQuaternion for the view frame: takes gravityVector (not just the axis) onto world down. */
    public static Quaternionf getWorldRotationQuaternion(Direction gravityDirection, Vec3 gravityVector) {
        Quaternionf rotation = getWorldRotationQuaternion(gravityDirection);
        Quaternionf tilt = getTilt(gravityVector, gravityDirection);
        return tilt == null ? rotation : rotation.mul(tilt); // tilt first, then the snapped rotation
    }

    public static Vec3 viewPlayerToWorld(Vec3 vec, Direction gravityDirection, Vec3 gravityVector) {
        Vec3 world = vecPlayerToWorld(vec, gravityDirection);
        Quaternionf tilt = getTilt(gravityVector, gravityDirection);
        return tilt == null ? world : new Vec3(world.toVector3f().rotate(tilt.conjugate()));
    }

    public static Vec3 viewWorldToPlayer(Vec3 vec, Direction gravityDirection, Vec3 gravityVector) {
        Quaternionf tilt = getTilt(gravityVector, gravityDirection);
        return vecWorldToPlayer(tilt == null ? vec : new Vec3(vec.toVector3f().rotate(tilt)), gravityDirection);
    }

    public static Vec3 viewPlayerToWorld(Vec3 vec, Entity entity) {
        Direction gravityDirection = GravityChangerAPI.getGravityDirection(entity);
        Vec3 gravityVector = GravityChangerAPI.getGravityVector(entity);
        return isUpright(gravityDirection, gravityVector) ? vec : viewPlayerToWorld(vec, gravityDirection, gravityVector);
    }

    public static Vec3 viewWorldToPlayer(Vec3 vec, Entity entity) {
        Direction gravityDirection = GravityChangerAPI.getGravityDirection(entity);
        Vec3 gravityVector = GravityChangerAPI.getGravityVector(entity);
        return isUpright(gravityDirection, gravityVector) ? vec : viewWorldToPlayer(vec, gravityDirection, gravityVector);
    }

    /** An entity's yaw/pitch (view frame) as world yaw/pitch. Unchanged under normal gravity. */
    public static Vector2f rotPlayerToWorld(float yaw, float pitch, Entity entity) {
        Direction gravityDirection = GravityChangerAPI.getGravityDirection(entity);
        Vec3 gravityVector = GravityChangerAPI.getGravityVector(entity);
        if (isUpright(gravityDirection, gravityVector)) return new Vector2f(yaw, pitch);
        return vecToRot(viewPlayerToWorld(rotToVec(yaw, pitch), gravityDirection, gravityVector));
    }

    /**
     * Walking input, built from the view-frame yaw, as snapped-frame velocity: turned into the view frame, then laid
     * flat on the snapped floor at its original length, so you walk where you look at full speed. y passes through.
     */
    public static Vec3 viewInputToPlayer(Vec3 input, Entity entity) {
        return viewInputToPlayer(input, GravityChangerAPI.getGravityDirection(entity), GravityChangerAPI.getGravityVector(entity));
    }

    public static Vec3 viewInputToPlayer(Vec3 input, Direction gravityDirection, Vec3 gravityVector) {
        if (getTilt(gravityVector, gravityDirection) == null) return input;
        Vec3 horizontal = new Vec3(input.x, 0, input.z);
        Vec3 turned = vecWorldToPlayer(viewPlayerToWorld(horizontal, gravityDirection, gravityVector), gravityDirection);
        Vec3 flat = new Vec3(turned.x, 0, turned.z);
        double flatLength = flat.length();
        if (flatLength < 1.0E-7D) return input; // can't happen while the tilt stays under ~48°
        return flat.scale(horizontal.length() / flatLength).add(0, input.y, 0);
    }

    /** The view frame's up (away from the gravity vector) in snapped-frame coordinates: the direction a jump goes. */
    public static Vec3 viewUpInPlayer(Entity entity) {
        Direction gravityDirection = GravityChangerAPI.getGravityDirection(entity);
        return vecWorldToPlayer(GravityChangerAPI.getGravityVector(entity).reverse(), gravityDirection);
    }

    /**
     * Per unit of gravity, what to add to vanilla's pull (snapped-frame -y) so the total is along gravityVector,
     * in snapped-frame coordinates; null for on-axis gravity, where there is nothing to add.
     */
    public static @Nullable Vec3 missingPull(Direction gravityDirection, Vec3 gravityVector) {
        Vec3 pull = vecWorldToPlayer(gravityVector, gravityDirection);
        Vec3 missing = new Vec3(pull.x, pull.y + 1, pull.z);
        return missing.lengthSqr() < 1.0E-8D ? null : missing;
    }

    public static boolean isUpright(Direction gravityDirection, Vec3 gravityVector) {
        return gravityDirection == Direction.DOWN && getTilt(gravityVector, gravityDirection) == null;
    }

    public static Quaternionf getCameraRotationQuaternion(Direction gravityDirection) {
        return getRotationBetween(Direction.DOWN, gravityDirection);
    }

    public static Quaternionf getRotationBetween(Direction d1, Direction d2){
        Vec3 start = new Vec3(d1.step());
        Vec3 end = new Vec3(d2.step());
        if(d1.getOpposite() == d2){
            return new Quaternionf().fromAxisAngleDeg(new Vector3f(0.0F, 0.0F, -1.0F), 180.0f);
        }else{
            return QuaternionUtil.getRotationBetween(start, end);
        }
    }

    public static Quaternionf multiply(Quaternionf quat ,float val) {
        return new Quaternionf(
                quat.x() * val, quat.y() * val, quat.z() * val, quat.w() * val
        );
    }

    public static Quaternionf add(Quaternionf a , Quaternionf q) {
        return new Quaternionf(
                a.x() + q.x(), a.y() + q.y(), a.z() + q.z(), a.w() + q.w()
        );
    }

    public static float dotProduct(Quaternionf a,Quaternionf q) {
        return a.x() * q.x() +
                a.y() * q.y() +
                a.z() * q.z() +
                a.w() * q.w();
    }

    public static Quaternionf getNormalized(Quaternionf a) {
        float lenSq = dotProduct(a,a);
        if (lenSq != 0) {
            // no fastInverseSqrt. precision is the most important
            double len = Math.sqrt(lenSq);
            return multiply(a,1.0F / (float)len);
        }
        else {
            return new Quaternionf(0, 0, 0, 0);
        }
    }

    public static Quaternionf interpolate(Quaternionf a, Quaternionf b, float t) {

        float dot = dotProduct(a,b);

        if (dot < 0.0f) {
            a = multiply(a,-1f);

            dot = -dot;
        }

        float DOT_THRESHOLD = 0.9995F;
        if (dot > DOT_THRESHOLD) {
            // If the inputs are too close for comfort, linearly interpolate
            // and normalize the result.
            //add(multiply(a,1 - t),multiply(b,t));
            return getNormalized(add(multiply(a,1 - t),multiply(b,t)));
        }

        float theta_0 = (float)Math.acos(dot);
        float theta = theta_0 * t;
        float sin_theta = (float)Math.sin(theta);
        float sin_theta_0 = (float)Math.sin(theta_0);

        float s0 = (float)Math.cos(theta) - dot * sin_theta / sin_theta_0;
        float s1 = sin_theta / sin_theta_0;
        return add(multiply(a,s0),multiply(b,s1));
    }
}
