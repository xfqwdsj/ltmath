package top.ltfan.math

import kotlin.jvm.JvmInline
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.tan

/**
 * A finite, signed angular measurement that preserves complete turns.
 *
 * @property radians Stores the signed angle in radians.
 */
@JvmInline
public value class Angle private constructor(public val radians: Double) : Comparable<Angle> {
    /** Expresses the signed angle in degrees. */
    public val degrees: Double
        inline get() = radians * (180.0 / PI)

    /** Returns the sine of this angle. */
    public val sin: Double
        inline get() = sin(radians)

    /** Returns the cosine of this angle. */
    public val cos: Double
        inline get() = cos(radians)

    /** Returns the tangent of this angle. */
    public val tan: Double
        inline get() = tan(radians)

    /**
     * Wraps the angle into one positive turn.
     *
     * @return the equivalent angle from zero inclusive to one turn exclusive
     */
    public fun normalized(): Angle = Angle(wrapTurn(radians))

    /**
     * Measures a turn in the positive angular direction.
     *
     * @param other the destination angle
     * @return the turn from zero inclusive to one turn exclusive
     */
    public fun positiveDistanceTo(other: Angle): Angle =
        Angle(wrapTurn(other.normalized().radians - normalized().radians))

    /**
     * Measures the shortest signed turn between two directions.
     *
     * @param other the destination angle
     * @return the signed turn, with a positive half turn for opposite directions
     */
    public fun shortestTurnTo(other: Angle): Angle {
        val positive = positiveDistanceTo(other).radians
        return Angle(if (positive > PI) positive - FullTurnRadians else positive)
    }

    /**
     * Adds an angular measurement.
     *
     * @param other the angle to add
     * @return the sum in radians
     * @throws IllegalArgumentException if the result is non-finite
     */
    public operator fun plus(other: Angle): Angle = fromRadians(radians + other.radians)

    /**
     * Subtracts an angular measurement.
     *
     * @param other the angle to subtract
     * @return the difference in radians
     * @throws IllegalArgumentException if the result is non-finite
     */
    public operator fun minus(other: Angle): Angle = fromRadians(radians - other.radians)

    /**
     * Reverses the sign of this angle.
     *
     * @return the negated angular measurement
     */
    public operator fun unaryMinus(): Angle = fromRadians(-radians)

    /**
     * Scales the angular measurement.
     *
     * @param factor the scale converted to double precision
     * @return the scaled angle
     * @throws IllegalArgumentException if the result is non-finite
     */
    public operator fun times(factor: Number): Angle = fromRadians(radians * factor.toDouble())

    /**
     * Divides the angle by a scalar.
     *
     * @param divisor the divisor converted to double precision
     * @return the scaled angle
     * @throws IllegalArgumentException if the result is non-finite
     */
    public operator fun div(divisor: Number): Angle = fromRadians(radians / divisor.toDouble())

    /**
     * Divides two angles in their common radian representation.
     *
     * @param divisor the angular divisor
     * @return the scalar ratio using floating-point division
     */
    public operator fun div(divisor: Angle): Double = radians / divisor.radians

    /**
     * Computes the signed angular remainder.
     *
     * @param divisor the angular divisor
     * @return the remainder of the two radian values
     * @throws IllegalArgumentException if the result is non-finite
     */
    public operator fun rem(divisor: Angle): Angle = fromRadians(radians % divisor.radians)

    /**
     * Compares signed angular measurements.
     *
     * @param other the angle to compare with
     * @return a negative value, zero, or a positive value according to radian order
     */
    public override fun compareTo(other: Angle): Int = radians.compareTo(other.radians)

    /** Formats the signed angle in degrees with a degree symbol. */
    public override fun toString(): String = "${degrees}°"

    public companion object {
        /** Represents an angle of zero radians. */
        public val Zero: Angle = Angle(0.0)
        /** Represents a positive quarter turn. */
        public val QuarterTurn: Angle = Angle(PI / 2.0)
        /** Represents a positive half turn. */
        public val HalfTurn: Angle = Angle(PI)
        /** Represents a complete positive turn. */
        public val FullTurn: Angle = Angle(FullTurnRadians)

        /**
         * Creates an angle from degrees.
         *
         * @param value a finite signed measurement in degrees
         * @return the angle with any complete turns preserved
         * @throws IllegalArgumentException if the converted value is non-finite
         */
        public fun fromDegrees(value: Number): Angle = fromDegrees(value.toDouble())

        /**
         * Creates an angle from degrees.
         *
         * @param value a finite signed measurement in degrees
         * @return the angle with any complete turns preserved
         * @throws IllegalArgumentException if the converted value is non-finite
         */
        public fun fromDegrees(value: Double): Angle = fromRadians(value * (PI / 180.0))

        /**
         * Creates an angle from radians.
         *
         * @param value a finite signed measurement in radians
         * @return the angle with any complete turns preserved
         * @throws IllegalArgumentException if the converted value is non-finite
         */
        public fun fromRadians(value: Number): Angle = fromRadians(value.toDouble())

        /**
         * Creates an angle from radians.
         *
         * @param radians a finite signed measurement in radians
         * @return the angle with any complete turns preserved
         * @throws IllegalArgumentException if the converted value is non-finite
         */
        public fun fromRadians(radians: Double): Angle {
            require(radians.isFinite()) { "Angle must be finite" }
            return Angle(if (radians == 0.0) 0.0 else radians)
        }
    }
}

internal const val FullTurnRadians: Double = 2.0 * PI

private fun wrapTurn(radians: Double): Double {
    val remainder = radians % FullTurnRadians
    if (remainder == 0.0) return 0.0
    val wrapped = if (remainder < 0.0) remainder + FullTurnRadians else remainder
    return if (wrapped == FullTurnRadians) 0.0 else wrapped
}

/**
 * Interprets this finite number as an angle in degrees.
 *
 * @throws IllegalArgumentException if conversion produces a non-finite angle
 */
public val Double.degrees: Angle
    inline get() = Angle.fromDegrees(this)

/**
 * Interprets this finite number as an angle in degrees.
 *
 * @throws IllegalArgumentException if conversion produces a non-finite angle
 */
public val Float.degrees: Angle
    inline get() = Angle.fromDegrees(toDouble())

/**
 * Interprets this finite number as an angle in degrees.
 *
 * @throws IllegalArgumentException if conversion produces a non-finite angle
 */
public val Int.degrees: Angle
    inline get() = Angle.fromDegrees(toDouble())

/**
 * Interprets this finite number as an angle in degrees.
 *
 * @throws IllegalArgumentException if conversion produces a non-finite angle
 */
public val Number.degrees: Angle
    inline get() = Angle.fromDegrees(toDouble())

/**
 * Interprets this finite number as an angle in radians.
 *
 * @throws IllegalArgumentException if conversion produces a non-finite angle
 */
public val Double.radians: Angle
    inline get() = Angle.fromRadians(this)

/**
 * Interprets this finite number as an angle in radians.
 *
 * @throws IllegalArgumentException if conversion produces a non-finite angle
 */
public val Float.radians: Angle
    inline get() = Angle.fromRadians(toDouble())

/**
 * Interprets this finite number as an angle in radians.
 *
 * @throws IllegalArgumentException if conversion produces a non-finite angle
 */
public val Int.radians: Angle
    inline get() = Angle.fromRadians(toDouble())

/**
 * Interprets this finite number as an angle in radians.
 *
 * @throws IllegalArgumentException if conversion produces a non-finite angle
 */
public val Number.radians: Angle
    inline get() = Angle.fromRadians(toDouble())

/**
 * Interprets this finite number as an angle in multiples of π radians.
 *
 * @throws IllegalArgumentException if conversion produces a non-finite angle
 */
public val Double.piRadians: Angle
    inline get() = Angle.fromRadians(this * PI)

/**
 * Interprets this finite number as an angle in multiples of π radians.
 *
 * @throws IllegalArgumentException if conversion produces a non-finite angle
 */
public val Float.piRadians: Angle
    inline get() = Angle.fromRadians(toDouble() * PI)

/**
 * Interprets this finite number as an angle in multiples of π radians.
 *
 * @throws IllegalArgumentException if conversion produces a non-finite angle
 */
public val Int.piRadians: Angle
    inline get() = Angle.fromRadians(toDouble() * PI)

/**
 * Interprets this finite number as an angle in multiples of π radians.
 *
 * @throws IllegalArgumentException if conversion produces a non-finite angle
 */
public val Number.piRadians: Angle
    inline get() = Angle.fromRadians(toDouble() * PI)

/**
 * Scales an angle by this number.
 *
 * @param angle the angle to scale
 * @return the scaled angular measurement
 * @throws IllegalArgumentException if the result is non-finite
 */
public operator fun Number.times(angle: Angle): Angle = angle * this
