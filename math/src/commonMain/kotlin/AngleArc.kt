package top.ltfan.math

import kotlin.math.abs

/**
 * A directed circular arc.
 *
 * @property start Marks the angular position where traversal begins.
 * @property sweep Specifies the signed traversal. A zero sweep forms a point, and a full turn
 *   covers the circle.
 */
public data class AngleArc(public val start: Angle, public val sweep: Angle) {
    /**
     * Marks the angular position at the end of traversal and preserves complete turns.
     *
     * @throws IllegalArgumentException if the sum of [start] and [sweep] is non-finite
     */
    public val end: Angle
        get() = start + sweep

    /** Indicates whether the sweep covers at least one complete turn in either direction. */
    public val isFull: Boolean
        get() = abs(sweep.radians) >= FullTurnRadians

    /**
     * Evaluates an angular position along the sweep.
     *
     * @param fraction the traversal fraction, where zero is the start and one is the end
     * @return the angular position including complete turns; fractions outside the interval
     *   extrapolate
     * @throws IllegalArgumentException if the scaled sweep or result is non-finite
     */
    public fun at(fraction: Double): Angle = start + sweep * fraction

    /**
     * Tests membership in this closed arc.
     *
     * @param angle the direction to test, modulo one turn
     * @return whether the direction occurs on the arc, including its endpoints
     */
    public operator fun contains(angle: Angle): Boolean = isFull || progressAt(angle) != null

    /**
     * Finds the first occurrence of a direction along the arc.
     *
     * @param angle the direction to locate, modulo one turn
     * @param tolerance the non-negative angular margin around the endpoints
     * @return the traversal fraction in `[0, 1]`, or null if the direction lies outside the arc and
     *   its margin
     * @throws IllegalArgumentException if the tolerance is negative
     */
    public fun progressAt(angle: Angle, tolerance: Angle = Zero): Double? {
        require(tolerance >= Zero) { "Angular tolerance must be non-negative" }
        val span = abs(sweep.radians)
        val distance =
            (if (sweep >= Zero) start.positiveDistanceTo(angle)
                else angle.positiveDistanceTo(start))
                .radians
        if (span > 0.0 && distance <= span) return distance / span
        if (
            span in 0.0..<FullTurnRadians &&
                distance != 0.0 &&
                angle.normalized() == end.normalized()
        )
            return 1.0

        val fromStart = if (distance == 0.0) 0.0 else FullTurnRadians - distance
        val fromEnd = distance - span
        return when {
            span == 0.0 && minOf(distance, fromStart) <= tolerance.radians -> 0.0
            fromStart <= tolerance.radians && fromStart <= fromEnd -> 0.0
            span > 0.0 && fromEnd <= tolerance.radians -> 1.0
            else -> null
        }
    }

    /**
     * Rotates the arc while preserving its sweep.
     *
     * @param delta the signed rotation
     * @return the rotated arc
     * @throws IllegalArgumentException if the rotated start is non-finite
     */
    public fun rotated(delta: Angle): AngleArc = AngleArc(start + delta, sweep)

    /**
     * Reflects the arc while preserving its traversal order.
     *
     * @param axis the direction of the reflection axis
     * @return an arc with a reflected start and a negated sweep
     * @throws IllegalArgumentException if an intermediate or resulting angle is non-finite
     */
    public fun reflected(axis: Angle): AngleArc = AngleArc(axis + (axis - start), -sweep)

    public companion object {
        /** Represents one complete positive turn starting at zero. */
        public val Full: AngleArc = AngleArc(start = Zero, sweep = FullTurn)

        /**
         * Connects two directions along the positive angular direction.
         *
         * @param start the start of traversal
         * @param end the destination direction
         * @return the arc with a sweep shorter than one turn; equivalent endpoints form a point
         */
        public fun positiveBetween(start: Angle, end: Angle): AngleArc =
            AngleArc(start, start.positiveDistanceTo(end))
    }
}
