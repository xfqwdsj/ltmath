package top.ltfan.math

import kotlin.math.hypot

/**
 * A point or displacement in a double-precision plane.
 *
 * @property x Locates the point along the horizontal axis.
 * @property y Locates the point along the vertical axis.
 */
public data class Point(public val x: Double, public val y: Double) {
    /**
     * Negates both coordinates.
     *
     * @return the reflection through the origin
     */
    public operator fun unaryMinus(): Point {
        return Point(-x, -y)
    }

    /**
     * Subtracts coordinates.
     *
     * @param other the point to subtract
     * @return the displacement from [other] to this point
     */
    public operator fun minus(other: Point): Point {
        return Point(x - other.x, y - other.y)
    }

    /**
     * Adds coordinates.
     *
     * @param other the point or displacement to add
     * @return the coordinate sum
     */
    public operator fun plus(other: Point): Point {
        return Point(x + other.x, y + other.y)
    }

    /**
     * Scales both coordinates.
     *
     * @param operand the scale factor
     * @return the scaled point
     */
    public operator fun times(operand: Double): Point {
        return Point(x * operand, y * operand)
    }

    /**
     * Divides both coordinates using floating-point division.
     *
     * @param operand the divisor
     * @return the coordinate quotients
     */
    public operator fun div(operand: Double): Point {
        return Point(x / operand, y / operand)
    }

    /**
     * Treats the coordinates as a displacement and scales them to unit length.
     *
     * @return the normalized displacement, or [Zero] for a zero vector
     */
    public fun normalized(): Point {
        val length = hypot(x, y)
        return if (length != 0.0) this / length else Zero
    }

    public companion object {
        /** Represents the origin or zero displacement. */
        public val Zero: Point = Point(0.0, 0.0)
    }
}

/**
 * Interpolates both coordinates of a point independently.
 *
 * @param start the value at fraction zero
 * @param stop the value at fraction one
 * @param fraction the interpolation fraction; values outside `[0, 1]` extrapolate
 * @return the interpolated value at [fraction]
 */
public fun lerp(start: Point, stop: Point, fraction: Double): Point {
    return Point(
        lerp(start.x, stop.x, fraction),
        lerp(start.y, stop.y, fraction),
    )
}

/**
 * Linearly interpolates between two scalar values.
 *
 * @param start the value at fraction zero
 * @param stop the value at fraction one
 * @param fraction the interpolation fraction; values outside `[0, 1]` extrapolate
 * @return the interpolated value at [fraction]
 */
public fun lerp(start: Double, stop: Double, fraction: Double): Double =
    start + (stop - start) * fraction
