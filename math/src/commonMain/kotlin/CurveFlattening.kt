package top.ltfan.math

import kotlin.math.hypot
import kotlin.math.sqrt

/**
 * Approximates a cubic Bézier curve by emitting line segments in traversal order.
 *
 * Subdivision stops when the chord meets the flatness test or further subdivision makes no progress
 * at the available precision.
 *
 * @param x0 the start x coordinate
 * @param y0 the start y coordinate
 * @param c1x the first control point x coordinate
 * @param c1y the first control point y coordinate
 * @param c2x the second control point x coordinate
 * @param c2y the second control point y coordinate
 * @param x1 the end x coordinate
 * @param y1 the end y coordinate
 * @param flatness the finite, non-negative distance tolerance for subdivision
 * @param add receives each chord as start x, start y, end x, and end y
 * @throws IllegalArgumentException if flatness is invalid or an input coordinate is non-finite
 */
public fun flattenCubic(
    x0: Float,
    y0: Float,
    c1x: Float,
    c1y: Float,
    c2x: Float,
    c2y: Float,
    x1: Float,
    y1: Float,
    flatness: Float,
    add: (Float, Float, Float, Float) -> Unit,
) {
    require(flatness.isFinite() && flatness >= 0f) { "Flatness must be finite and non-negative" }
    val stack = ArrayList<FloatArray>()
    stack += floatArrayOf(x0, y0, c1x, c1y, c2x, c2y, x1, y1)
    while (stack.isNotEmpty()) {
        val curve = stack.removeAt(stack.lastIndex)
        require(curve.all(Float::isFinite)) { "Subdivision coordinates must be finite" }
        if (
            maxOf(
                distanceToChord(curve[2], curve[3], curve[0], curve[1], curve[6], curve[7]),
                distanceToChord(curve[4], curve[5], curve[0], curve[1], curve[6], curve[7]),
            ) <= flatness
        ) {
            add(curve[0], curve[1], curve[6], curve[7])
        } else {
            val ax = midpoint(curve[0], curve[2])
            val ay = midpoint(curve[1], curve[3])
            val bx = midpoint(curve[2], curve[4])
            val by = midpoint(curve[3], curve[5])
            val dx = midpoint(curve[4], curve[6])
            val dy = midpoint(curve[5], curve[7])
            val ex = midpoint(ax, bx)
            val ey = midpoint(ay, by)
            val fx = midpoint(bx, dx)
            val fy = midpoint(by, dy)
            val mx = midpoint(ex, fx)
            val my = midpoint(ey, fy)
            val left = floatArrayOf(curve[0], curve[1], ax, ay, ex, ey, mx, my)
            val right = floatArrayOf(mx, my, fx, fy, dx, dy, curve[6], curve[7])
            if (left.contentEquals(curve) || right.contentEquals(curve)) {
                add(curve[0], curve[1], curve[6], curve[7])
            } else {
                stack += right
                stack += left
            }
        }
    }
}

/**
 * Approximates a rational quadratic Bézier curve by emitting line segments in traversal order.
 *
 * Subdivision stops when the chord meets the flatness test or further subdivision makes no progress
 * at the available precision.
 *
 * @param x0 the start x coordinate
 * @param y0 the start y coordinate
 * @param cx the control point x coordinate
 * @param cy the control point y coordinate
 * @param weight the finite, positive control point weight
 * @param x1 the end x coordinate
 * @param y1 the end y coordinate
 * @param flatness the finite, non-negative distance tolerance for subdivision
 * @param add receives each chord as start x, start y, end x, and end y
 * @throws IllegalArgumentException if weight or flatness is invalid, or an input coordinate is
 *   non-finite
 */
public fun flattenConic(
    x0: Float,
    y0: Float,
    cx: Float,
    cy: Float,
    x1: Float,
    y1: Float,
    weight: Float,
    flatness: Float,
    add: (Float, Float, Float, Float) -> Unit,
) {
    require(weight.isFinite() && weight > 0f) {
        "Conic weight must be finite and positive"
    }
    require(flatness.isFinite() && flatness >= 0f) { "Flatness must be finite and non-negative" }
    val stack = ArrayList<FloatArray>()
    stack += floatArrayOf(x0, y0, cx, cy, x1, y1, weight)
    while (stack.isNotEmpty()) {
        val conic = stack.removeAt(stack.lastIndex)
        require(conic.all(Float::isFinite)) { "Subdivision coordinates must be finite" }
        if (
            distanceToChord(conic[2], conic[3], conic[0], conic[1], conic[4], conic[5]) <= flatness
        ) {
            add(conic[0], conic[1], conic[4], conic[5])
        } else {
            val w = conic[6]
            val midX = conicMidpoint(conic[0], conic[2], conic[4], w)
            val midY = conicMidpoint(conic[1], conic[3], conic[5], w)
            val leftControlX = conicControl(conic[0], conic[2], w)
            val leftControlY = conicControl(conic[1], conic[3], w)
            val rightControlX = conicControl(conic[4], conic[2], w)
            val rightControlY = conicControl(conic[5], conic[3], w)
            val childWeight = sqrt((1.0 + w.toDouble()) * .5).toFloat()
            val left =
                floatArrayOf(
                    conic[0],
                    conic[1],
                    leftControlX,
                    leftControlY,
                    midX,
                    midY,
                    childWeight,
                )
            val right =
                floatArrayOf(
                    midX,
                    midY,
                    rightControlX,
                    rightControlY,
                    conic[4],
                    conic[5],
                    childWeight,
                )
            if (left.contentEquals(conic) || right.contentEquals(conic)) {
                add(conic[0], conic[1], conic[4], conic[5])
            } else {
                stack += right
                stack += left
            }
        }
    }
}

private fun distanceToChord(
    px: Float,
    py: Float,
    x0: Float,
    y0: Float,
    x1: Float,
    y1: Float,
): Float {
    val dx = x1 - x0
    val dy = y1 - y0
    val denominator = dx * dx + dy * dy
    if (dx == 0f && dy == 0f) return hypot(px - x0, py - y0)
    val numerator = (px - x0) * dx + (py - y0) * dy
    if (denominator == 0f || !denominator.isFinite() || !numerator.isFinite()) {
        return distanceToChord(
                px.toDouble(),
                py.toDouble(),
                x0.toDouble(),
                y0.toDouble(),
                x1.toDouble(),
                y1.toDouble(),
            )
            .toFloat()
    }
    val projection = (numerator / denominator).coerceIn(0f, 1f)
    return hypot(px - (x0 + projection * dx), py - (y0 + projection * dy))
}

/**
 * Approximates a cubic Bézier curve by emitting line segments in traversal order using
 * double-precision coordinates.
 *
 * Subdivision stops when the chord meets the flatness test or further subdivision makes no progress
 * at the available precision.
 *
 * @param x0 the start x coordinate
 * @param y0 the start y coordinate
 * @param c1x the first control point x coordinate
 * @param c1y the first control point y coordinate
 * @param c2x the second control point x coordinate
 * @param c2y the second control point y coordinate
 * @param x1 the end x coordinate
 * @param y1 the end y coordinate
 * @param flatness the finite, non-negative distance tolerance for subdivision
 * @param add receives each chord as start x, start y, end x, and end y
 * @throws IllegalArgumentException if flatness is invalid or an input coordinate is non-finite
 */
public fun flattenCubic(
    x0: Double,
    y0: Double,
    c1x: Double,
    c1y: Double,
    c2x: Double,
    c2y: Double,
    x1: Double,
    y1: Double,
    flatness: Double,
    add: (Double, Double, Double, Double) -> Unit,
) {
    require(flatness.isFinite() && flatness >= 0.0) { "Flatness must be finite and non-negative" }
    val stack = ArrayList<DoubleArray>()
    stack += doubleArrayOf(x0, y0, c1x, c1y, c2x, c2y, x1, y1)
    while (stack.isNotEmpty()) {
        val curve = stack.removeAt(stack.lastIndex)
        require(curve.all(Double::isFinite)) { "Subdivision coordinates must be finite" }
        if (
            maxOf(
                distanceToChord(curve[2], curve[3], curve[0], curve[1], curve[6], curve[7]),
                distanceToChord(curve[4], curve[5], curve[0], curve[1], curve[6], curve[7]),
            ) <= flatness
        ) {
            add(curve[0], curve[1], curve[6], curve[7])
        } else {
            val ax = midpoint(curve[0], curve[2])
            val ay = midpoint(curve[1], curve[3])
            val bx = midpoint(curve[2], curve[4])
            val by = midpoint(curve[3], curve[5])
            val dx = midpoint(curve[4], curve[6])
            val dy = midpoint(curve[5], curve[7])
            val ex = midpoint(ax, bx)
            val ey = midpoint(ay, by)
            val fx = midpoint(bx, dx)
            val fy = midpoint(by, dy)
            val mx = midpoint(ex, fx)
            val my = midpoint(ey, fy)
            val left = doubleArrayOf(curve[0], curve[1], ax, ay, ex, ey, mx, my)
            val right = doubleArrayOf(mx, my, fx, fy, dx, dy, curve[6], curve[7])
            if (left.contentEquals(curve) || right.contentEquals(curve)) {
                add(curve[0], curve[1], curve[6], curve[7])
            } else {
                stack += right
                stack += left
            }
        }
    }
}

/**
 * Approximates a rational quadratic Bézier curve by emitting line segments in traversal order using
 * double-precision coordinates.
 *
 * Subdivision stops when the chord meets the flatness test or further subdivision makes no progress
 * at the available precision.
 *
 * @param x0 the start x coordinate
 * @param y0 the start y coordinate
 * @param cx the control point x coordinate
 * @param cy the control point y coordinate
 * @param weight the finite, positive control point weight
 * @param x1 the end x coordinate
 * @param y1 the end y coordinate
 * @param flatness the finite, non-negative distance tolerance for subdivision
 * @param add receives each chord as start x, start y, end x, and end y
 * @throws IllegalArgumentException if weight or flatness is invalid, or an input coordinate is
 *   non-finite
 */
public fun flattenConic(
    x0: Double,
    y0: Double,
    cx: Double,
    cy: Double,
    x1: Double,
    y1: Double,
    weight: Double,
    flatness: Double,
    add: (Double, Double, Double, Double) -> Unit,
) {
    require(weight.isFinite() && weight > 0.0) {
        "Conic weight must be finite and positive"
    }
    require(flatness.isFinite() && flatness >= 0.0) { "Flatness must be finite and non-negative" }
    val stack = ArrayList<DoubleArray>()
    stack += doubleArrayOf(x0, y0, cx, cy, x1, y1, weight)
    while (stack.isNotEmpty()) {
        val conic = stack.removeAt(stack.lastIndex)
        require(conic.all(Double::isFinite)) { "Subdivision coordinates must be finite" }
        if (
            distanceToChord(conic[2], conic[3], conic[0], conic[1], conic[4], conic[5]) <= flatness
        ) {
            add(conic[0], conic[1], conic[4], conic[5])
        } else {
            val w = conic[6]
            val midX = conicMidpoint(conic[0], conic[2], conic[4], w)
            val midY = conicMidpoint(conic[1], conic[3], conic[5], w)
            val leftControlX = conicControl(conic[0], conic[2], w)
            val leftControlY = conicControl(conic[1], conic[3], w)
            val rightControlX = conicControl(conic[4], conic[2], w)
            val rightControlY = conicControl(conic[5], conic[3], w)
            val childWeight = sqrt((1.0 + w) * .5)
            val left =
                doubleArrayOf(
                    conic[0],
                    conic[1],
                    leftControlX,
                    leftControlY,
                    midX,
                    midY,
                    childWeight,
                )
            val right =
                doubleArrayOf(
                    midX,
                    midY,
                    rightControlX,
                    rightControlY,
                    conic[4],
                    conic[5],
                    childWeight,
                )
            if (left.contentEquals(conic) || right.contentEquals(conic)) {
                add(conic[0], conic[1], conic[4], conic[5])
            } else {
                stack += right
                stack += left
            }
        }
    }
}

private fun distanceToChord(
    px: Double,
    py: Double,
    x0: Double,
    y0: Double,
    x1: Double,
    y1: Double,
): Double {
    val dx = x1 - x0
    val dy = y1 - y0
    val denominator = dx * dx + dy * dy
    if (dx == 0.0 && dy == 0.0) return hypot(px - x0, py - y0)
    val numerator = (px - x0) * dx + (py - y0) * dy
    if (denominator == 0.0 || !denominator.isFinite() || !numerator.isFinite()) {
        return scaledPointSegmentDistance(px, py, x0, y0, x1, y1)
    }
    val projection = (numerator / denominator).coerceIn(0.0, 1.0)
    return hypot(px - (x0 + projection * dx), py - (y0 + projection * dy))
}

private fun midpoint(a: Float, b: Float): Float {
    val sum = a + b
    return if (sum.isFinite()) sum * .5f else a * .5f + b * .5f
}

private fun midpoint(a: Double, b: Double): Double {
    val sum = a + b
    return if (sum.isFinite()) sum * .5 else a * .5 + b * .5
}

private fun conicMidpoint(start: Float, control: Float, end: Float, weight: Float): Float {
    val numerator = start + 2f * weight * control + end
    val denominator = 2f + 2f * weight
    return if (numerator.isFinite() && denominator.isFinite()) numerator / denominator
    else
        conicMidpoint(start.toDouble(), control.toDouble(), end.toDouble(), weight.toDouble())
            .toFloat()
}

private fun conicMidpoint(start: Double, control: Double, end: Double, weight: Double): Double {
    val numerator = start + 2.0 * weight * control + end
    val denominator = 2.0 + 2.0 * weight
    return if (numerator.isFinite() && denominator.isFinite()) numerator / denominator
    else conicControl(midpoint(start, end), control, weight)
}

private fun conicControl(endpoint: Float, control: Float, weight: Float): Float {
    val numerator = endpoint + weight * control
    return if (numerator.isFinite()) numerator / (1f + weight)
    else conicControl(endpoint.toDouble(), control.toDouble(), weight.toDouble()).toFloat()
}

private fun conicControl(endpoint: Double, control: Double, weight: Double): Double {
    val numerator = endpoint + weight * control
    val denominator = 1.0 + weight
    if (numerator.isFinite()) return numerator / denominator
    return (endpoint / denominator + (weight / denominator) * control).coerceIn(
        minOf(endpoint, control),
        maxOf(endpoint, control),
    )
}
