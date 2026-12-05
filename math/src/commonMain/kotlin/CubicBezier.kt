package top.ltfan.math

/**
 * A parametric cubic Bézier curve in the plane.
 *
 * @property start Marks the first endpoint.
 * @property control1 Sets the first control point.
 * @property control2 Sets the second control point.
 * @property end Marks the last endpoint.
 * @throws IllegalArgumentException if any coordinate is non-finite
 */
public data class CubicBezier(
    public val start: Point,
    public val control1: Point,
    public val control2: Point,
    public val end: Point,
) {
    init {
        require(start.isFinite && control1.isFinite && control2.isFinite && end.isFinite) {
            "Bézier coordinates must be finite"
        }
    }

    /**
     * Evaluates the planar position on this curve.
     *
     * @param t the curve parameter, from zero at [start] to one at [end]
     * @return the position at [t]
     * @throws IllegalArgumentException if [t] is outside `[0, 1]`
     */
    public fun pointAt(t: Double): Point {
        require(t in 0.0..1.0) { "Bézier parameter must be within 0..1" }
        if (t == 0.0) return start
        if (t == 1.0) return end
        return Point(
            cubicCoordinate(t, start.x, control1.x, control2.x, end.x),
            cubicCoordinate(t, start.y, control1.y, control2.y, end.y),
        )
    }

    /**
     * Evaluates the derivative with respect to the curve parameter.
     *
     * @param t the curve parameter in `[0, 1]`
     * @return the tangent scaled by the speed of traversal, using one-sided derivatives at the
     *   endpoints
     * @throws IllegalArgumentException if [t] is outside `[0, 1]`
     */
    public fun derivativeAt(t: Double): Point {
        require(t in 0.0..1.0) { "Bézier parameter must be within 0..1" }
        if (t == 0.0) return (control1 - start) * 3.0
        if (t == 1.0) return (end - control2) * 3.0
        return Point(
            cubicVelocity(t, start.x, control1.x, control2.x, end.x),
            cubicVelocity(t, start.y, control1.y, control2.y, end.y),
        )
    }

    /**
     * Creates a bounded response that evaluates y at the requested x.
     *
     * @return a response view of this geometry
     * @throws IllegalArgumentException if the endpoints differ from `(0, 0)` and `(1, 1)`, an x
     *   control is outside `[0, 1]`, or the y response leaves `[0, 1]`
     */
    public fun asUnitCurve(): CubicBezierResponse = CubicBezierResponse(this)

    /**
     * Approximates the curve by emitting chords in traversal order.
     *
     * @param flatness the finite, non-negative subdivision tolerance in coordinate units
     * @param emit receives the start and end of each line segment
     * @throws IllegalArgumentException if flatness is negative or non-finite
     */
    public fun flatten(flatness: Double, emit: (Point, Point) -> Unit) {
        flattenCubic(
            start.x,
            start.y,
            control1.x,
            control1.y,
            control2.x,
            control2.y,
            end.x,
            end.y,
            flatness,
        ) { x0, y0, x1, y1 ->
            emit(Point(x0, y0), Point(x1, y1))
        }
    }

    public companion object {
        /**
         * Creates a parametric curve from `(0, 0)` to `(1, 1)`.
         *
         * @param x1 the first control point's x coordinate
         * @param y1 the first control point's y coordinate
         * @param x2 the second control point's x coordinate
         * @param y2 the second control point's y coordinate
         * @return the planar Bézier curve with those control points
         * @throws IllegalArgumentException if a coordinate is non-finite
         */
        public fun unit(x1: Double, y1: Double, x2: Double, y2: Double): CubicBezier =
            CubicBezier(Point.Zero, Point(x1, y1), Point(x2, y2), Point(1.0, 1.0))

        /**
         * Creates a parametric curve with unit endpoints from single-precision coordinates.
         *
         * @param x1 the first control point's x coordinate
         * @param y1 the first control point's y coordinate
         * @param x2 the second control point's x coordinate
         * @param y2 the second control point's y coordinate
         * @return the planar Bézier curve with those control points
         * @throws IllegalArgumentException if a coordinate is non-finite
         */
        public fun unit(x1: Float, y1: Float, x2: Float, y2: Float): CubicBezier =
            unit(x1.toDouble(), y1.toDouble(), x2.toDouble(), y2.toDouble())
    }
}

internal fun unitCubicCoordinate(t: Double, first: Double, second: Double): Double {
    val u = 1.0 - t
    return 3.0 * u * u * t * first + 3.0 * u * t * t * second + t * t * t
}

internal fun cubicAxisVelocity(t: Double, first: Double, middle: Double, last: Double): Double {
    val u = 1.0 - t
    return 3.0 * (u * u * first + 2.0 * u * t * middle + t * t * last)
}

internal fun cubicCoordinate(t: Double, a: Double, b: Double, c: Double, d: Double): Double {
    val u = 1.0 - t
    val startWeight = u * u * u
    val firstWeight = 3.0 * u * u * t
    val secondWeight = 3.0 * u * t * t
    val endWeight = t * t * t
    val value =
        if (a == 0.0 && d == 1.0) unitCubicCoordinate(t, b, c)
        else a * startWeight + b * firstWeight + c * secondWeight + d * endWeight
    if (value.isFinite()) return value
    return (a * (startWeight * 0.5) +
            b * (firstWeight * 0.5) +
            c * (secondWeight * 0.5) +
            d * (endWeight * 0.5))
        .coerceIn(minOf(a, b, c, d) * 0.5, maxOf(a, b, c, d) * 0.5) * 2.0
}

internal fun cubicVelocity(t: Double, a: Double, b: Double, c: Double, d: Double): Double {
    val u = 1.0 - t
    val velocity = cubicAxisVelocity(t, b - a, c - b, d - c)
    if (velocity.isFinite()) return velocity
    // Scale the differences before forming them so opposing large terms can cancel.
    val halfA = a * 0.5
    val halfB = b * 0.5
    val halfC = c * 0.5
    val halfD = d * 0.5
    return ((halfB - halfA) * (u * u * 0.5) +
        (halfC - halfB) * (u * t) +
        (halfD - halfC) * (t * t * 0.5)) * 12.0
}

private val Point.isFinite: Boolean
    get() = x.isFinite() && y.isFinite()
