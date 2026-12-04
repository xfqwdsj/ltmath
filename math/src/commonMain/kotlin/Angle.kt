package top.ltfan.math

import kotlin.math.*

/** Represents an angle in either degrees or radians. */
public sealed class Angle : Comparable<Angle> {
    /**
     * Represents an angle in degrees.
     *
     * @property value The angle value in degrees.
     */
    @ConsistentCopyVisibility
    public data class Degrees internal constructor(val value: Double) : Angle() {
        /** Constructs a [Degrees] instance from a [Number]. */
        internal constructor(value: Number) : this(value.toDouble())

        /** Converts this angle to radians. */
        public fun toRadians(): Radians = Radians(value * (PI / 180))
    }

    /**
     * Represents an angle in radians.
     *
     * @property value The angle value in radians.
     */
    @ConsistentCopyVisibility
    public data class Radians internal constructor(val value: Double) : Angle() {
        /** Constructs a [Radians] instance from a [Number]. */
        internal constructor(value: Number) : this(value.toDouble())

        /** Converts this angle to degrees. */
        public fun toDegrees(): Degrees = Degrees(value * (180 / PI))
    }

    /** Returns the angle's value in degrees. */
    public val degrees: Double
        inline get() =
            when (this) {
                is Degrees -> this
                is Radians -> toDegrees()
            }.value

    /** Returns the angle's value in radians. */
    public val radians: Double
        inline get() =
            when (this) {
                is Degrees -> toRadians()
                is Radians -> this
            }.value

    /**
     * Returns a normalized angle, ensuring the value is within [0, 360) degrees for degrees or [0,
     * 2π) radians for radians.
     *
     * For negative values, the result is wrapped into the positive range.
     */
    public val normalized: Angle
        get() =
            when (this) {
                is Degrees ->
                    Degrees(value % 360).let { if (it.value < 0) Degrees(it.value + 360) else it }
                is Radians ->
                    Radians(value % (2 * PI)).let {
                        if (it.value < 0) Radians(it.value + 2 * PI) else it
                    }
            }

    /** Returns the sine of the angle in radians. */
    public val sin: Double
        inline get() = sin(radians)

    /** Returns the cosine of the angle in radians. */
    public val cos: Double
        inline get() = cos(radians)

    /** Returns the tangent of the angle in radians. */
    public val tan: Double
        inline get() = tan(radians)

    public companion object {
        /** Represents an angle of 0 degrees. */
        public val ZERO: Angle = fromDegrees(0)

        /** Creates an [Angle] from a value in degrees. */
        public fun fromDegrees(value: Number): Angle = Degrees(value)

        /** Creates an [Angle] from a value in radians. */
        public fun fromRadians(value: Number): Angle = Radians(value)
    }

    /** Adds another angle to this angle. */
    public operator fun plus(other: Angle): Angle {
        return when (this) {
            is Degrees ->
                when (other) {
                    is Degrees -> Degrees(this.value + other.value)
                    is Radians -> Degrees(this.value + other.toDegrees().value)
                }

            is Radians ->
                when (other) {
                    is Degrees -> Radians(this.value + other.toRadians().value)
                    is Radians -> Radians(this.value + other.value)
                }
        }
    }

    /** Subtracts another angle from this angle. */
    public operator fun minus(other: Angle): Angle {
        return when (this) {
            is Degrees ->
                when (other) {
                    is Degrees -> Degrees(this.value - other.value)
                    is Radians -> Degrees(this.value - other.toDegrees().value)
                }

            is Radians ->
                when (other) {
                    is Degrees -> Radians(this.value - other.toRadians().value)
                    is Radians -> Radians(this.value - other.value)
                }
        }
    }

    /** Multiplies this angle by a factor. */
    public operator fun times(factor: Number): Angle {
        return when (this) {
            is Degrees -> Degrees(this.value * factor.toDouble())
            is Radians -> Radians(this.value * factor.toDouble())
        }
    }

    /** Divides this angle by another angle, returning the ratio of their values. */
    public operator fun div(divisor: Angle): Double {
        return when (this) {
            is Degrees ->
                when (divisor) {
                    is Degrees -> this.value / divisor.value
                    is Radians -> this.value / divisor.toDegrees().value
                }

            is Radians ->
                when (divisor) {
                    is Degrees -> this.value / divisor.toRadians().value
                    is Radians -> this.value / divisor.value
                }
        }
    }

    /** Divides this angle by a number, returning a new angle. */
    public operator fun div(divisor: Number): Angle {
        return when (this) {
            is Degrees -> Degrees(this.value / divisor.toDouble())
            is Radians -> Radians(this.value / divisor.toDouble())
        }
    }

    /** Calculates the remainder of this angle when divided by another angle. */
    public operator fun rem(other: Angle): Angle {
        return when (this) {
            is Degrees ->
                when (other) {
                    is Degrees -> Degrees(this.value % other.value)
                    is Radians -> Degrees(this.value % other.toDegrees().value)
                }

            is Radians ->
                when (other) {
                    is Degrees -> Radians(this.value % other.toRadians().value)
                    is Radians -> Radians(this.value % other.value)
                }
        }
    }

    /** Returns the negation of this angle. */
    public operator fun unaryMinus(): Angle {
        return when (this) {
            is Degrees -> Degrees(-this.value)
            is Radians -> Radians(-this.value)
        }
    }

    /** Compares this angle with another angle. */
    public override operator fun compareTo(other: Angle): Int {
        val epsilon = 1e-10
        val diff =
            when (this) {
                is Degrees ->
                    when (other) {
                        is Degrees -> this.value - other.value
                        is Radians -> this.value - other.toDegrees().value
                    }

                is Radians ->
                    when (other) {
                        is Degrees -> this.value - other.toRadians().value
                        is Radians -> this.value - other.value
                    }
            }
        return when {
            abs(diff) < epsilon -> 0
            diff > 0 -> 1
            else -> -1
        }
    }

    /** Returns a string representation of the angle. */
    public override fun toString(): String {
        return when (this) {
            is Degrees -> "$value°"
            is Radians -> "${toDegrees()}°"
        }
    }
}

/** Converts a [Number] to an [Angle] in degrees. */
public val Number.degrees: Angle
    inline get() = Angle.fromDegrees(this)

/** Converts a [Number] to an [Angle] in radians. */
public val Number.radians: Angle
    inline get() = Angle.fromRadians(this)

/** Converts a [Number] to an [Angle] in radians, using the value as a multiple of π. */
public val Number.piRadians: Angle
    inline get() = Angle.fromRadians(toDouble() * PI)

/** Multiplies an [Angle] by a [Number], returning a new [Angle]. */
public operator fun Number.times(angle: Angle): Angle = angle * this

/** Calculates the arcsine of a [Number] and returns an [Angle] in radians. */
public val Number.asin: Angle
    inline get() = asin(toDouble()).radians

/** Calculates the arccosine of a [Number] and returns an [Angle] in radians. */
public val Number.acos: Angle
    inline get() = acos(toDouble()).radians

/** Calculates the arctangent of a [Number] and returns an [Angle] in radians. */
public val Number.atan: Angle
    inline get() = atan(toDouble()).radians

/**
 * Calculates the arctangent of the quotient of two [Number] values and returns an [Angle] in
 * radians.
 */
public fun atan2(y: Number, x: Number): Angle =
    kotlin.math.atan2(y.toDouble(), x.toDouble()).radians
