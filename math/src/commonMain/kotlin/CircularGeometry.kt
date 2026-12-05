package top.ltfan.math

import kotlin.math.abs
import kotlin.math.acos
import kotlin.math.ceil

/**
 * Evaluates a circular position with positive angles from the x axis toward the y axis.
 *
 * @param center the circle center
 * @param radius the radial offset; a negative value points opposite the supplied direction
 * @param angle the direction from the center
 * @return the resulting point
 */
public fun pointOnCircle(center: Point, radius: Double, angle: Angle): Point =
    when (val direction = angle.normalized()) {
        Zero -> Point(center.x + radius, center.y)
        QuarterTurn -> Point(center.x, center.y + radius)
        HalfTurn -> Point(center.x - radius, center.y)
        Angle.QuarterTurn * 3 -> Point(center.x, center.y - radius)
        else -> Point(center.x + direction.cos * radius, center.y + direction.sin * radius)
    }

/**
 * Estimates the chord count for a circular sweep.
 *
 * The count uses the magnitude of the sweep. A radius at or below the tolerance uses quarter-turn
 * steps.
 *
 * @param radius the finite, non-negative circle radius
 * @param sweep the signed angular sweep
 * @param flatness the finite, non-negative maximum chord deviation
 * @return a whole-valued count of at least one, or positive infinity when the computed step is zero
 * @throws IllegalArgumentException if the radius or flatness is negative or non-finite
 */
public fun circularSubdivisionCount(radius: Double, sweep: Angle, flatness: Double): Double {
    require(radius.isFinite() && radius >= 0.0 && flatness.isFinite() && flatness >= 0.0) {
        "Circle radius and flatness must be finite and non-negative"
    }
    if (radius == 0.0 || sweep == Zero) return 1.0
    val maximumStep =
        if (radius <= flatness) Angle.QuarterTurn.radians
        else 2.0 * acos((1.0 - flatness / radius).coerceIn(-1.0, 1.0))
    return ceil(abs(sweep.radians) / maximumStep).coerceAtLeast(1.0)
}
