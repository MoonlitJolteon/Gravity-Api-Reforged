package dev.munebase.gravity_api.util;

import dev.munebase.gravity_api.api.RotationParameters;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.Direction;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.phys.Vec3;

import java.util.Objects;
import java.util.Optional;

public class Gravity {
    public static final StreamCodec<ByteBuf, Gravity> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.VECTOR3F.map(Vec3::new, Vec3::toVector3f), Gravity::vector,
            ByteBufCodecs.INT, Gravity::priority,
            ByteBufCodecs.optional(ByteBufCodecs.DOUBLE), g -> Optional.of(g.strength()),
            ByteBufCodecs.INT, Gravity::duration,
            ByteBufCodecs.STRING_UTF8, Gravity::source,
            ByteBufCodecs.optional(RotationParameters.STREAM_CODEC), g -> Optional.of(g.rotationParameters()),
            (vector, priority, strengthOptional, duration, source, rotationParametersOptional) ->
                new Gravity(
                        vector,
                        priority,
                        strengthOptional.orElse(1D),
                        duration,
                        source,
                        rotationParametersOptional.orElse(new RotationParameters())
                )
    );
    
    private final Direction direction; // nearest axis of vector: what hitboxes and collision use
    private final Vec3 vector; // unit, world space; the true pull, which may be off-axis
    private final int priority;
    private int duration;
    private final double strength;
    private final String source;
    private final RotationParameters rotationParameters;
    
    public Gravity(Direction _direction, int _priority, double _strength, int _duration, String _source, RotationParameters _rotationParameters) {
        this(_direction, _direction == null ? null : Vec3.atLowerCornerOf(_direction.getNormal()), _priority, _strength, _duration, _source, _rotationParameters);
    }

    /** Gravity along any vector. Collision snaps to its nearest axis; only the pull itself is off-axis. */
    public Gravity(Vec3 _vector, int _priority, double _strength, int _duration, String _source, RotationParameters _rotationParameters) {
        this(null, unit(_vector), _priority, _strength, _duration, _source, _rotationParameters);
    }

    public Gravity(Vec3 _vector, int _priority, double _strength, int _duration, String _source) {
        this(_vector, _priority, _strength, _duration, _source, new RotationParameters());
    }

    private Gravity(Direction _direction, Vec3 _vector, int _priority, double _strength, int _duration, String _source, RotationParameters _rotationParameters) {
        direction = _direction != null || _vector == null ? _direction : Direction.getNearest(_vector.x, _vector.y, _vector.z);
        vector = _vector;
        priority = _priority;
        duration = _duration;
        source = _source;
        strength = _strength;
        rotationParameters = _rotationParameters;
    }

    public Gravity(Direction _direction, int _priority, int _duration, String _source, RotationParameters _rotationParameters) {
        this(_direction, _priority,1, _duration, _source, _rotationParameters);
    }
    public Gravity(Direction _direction, int _priority, int _duration, String _source) {
        this(_direction, _priority,1, _duration, _source, new RotationParameters());
    }

    public Gravity(Direction _direction, int _priority, double _strength, int _duration, String _source) {
        this(_direction, _priority, _strength, _duration, _source, new RotationParameters());
    }

    public Direction direction() {
        return direction;
    }

    public Vec3 vector() {
        return vector;
    }

    // vectors arrive from packets and NBT: zero, NaN or infinite falls back to plain down
    private static Vec3 unit(Vec3 v) {
        double length = v.length();
        return Double.isFinite(length) && length > 1.0E-6D ? v.scale(1 / length) : new Vec3(0, -1, 0);
    }
    
    public int duration() {
        return duration;
    }
    
    public double strength() {
        return strength;
    }
    
    public int priority() {
        return priority;
    }
    
    public String source() {
        return source;
    }
    
    public RotationParameters rotationParameters(){
        return rotationParameters;
    }

    public void decrementDuration() {
        duration--;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;

        Gravity gravity = (Gravity) o;
        return priority == gravity.priority && duration == gravity.duration && Double.compare(strength, gravity.strength) == 0 && Objects.equals(vector, gravity.vector) && source.equals(gravity.source) && rotationParameters.equals(gravity.rotationParameters);
    }

    @Override
    public int hashCode() {
        int result = Objects.hashCode(vector);
        result = 31 * result + priority;
        result = 31 * result + duration;
        result = 31 * result + Double.hashCode(strength);
        result = 31 * result + source.hashCode();
        result = 31 * result + rotationParameters.hashCode();
        return result;
    }
}
