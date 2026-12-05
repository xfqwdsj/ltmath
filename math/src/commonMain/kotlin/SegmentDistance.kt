package top.ltfan.math

import kotlin.math.abs
import kotlin.math.hypot

/**
 * Computes the squared Euclidean distance between two closed line segments.
 *
 * @param ax the x coordinate of the first endpoint of the first segment
 * @param ay the y coordinate of the first endpoint of the first segment
 * @param bx the x coordinate of the second endpoint of the first segment
 * @param by the y coordinate of the second endpoint of the first segment
 * @param cx the x coordinate of the first endpoint of the second segment
 * @param cy the y coordinate of the first endpoint of the second segment
 * @param dx the x coordinate of the second endpoint of the second segment
 * @param dy the y coordinate of the second endpoint of the second segment
 * @return the squared minimum distance between the segments
 */
public fun distanceSquaredBetweenSegments(
    ax: Double,
    ay: Double,
    bx: Double,
    by: Double,
    cx: Double,
    cy: Double,
    dx: Double,
    dy: Double,
): Double {
    val o1 = orientation(ax, ay, bx, by, cx, cy)
    val o2 = orientation(ax, ay, bx, by, dx, dy)
    val o3 = orientation(cx, cy, dx, dy, ax, ay)
    val o4 = orientation(cx, cy, dx, dy, bx, by)
    val firstStraddles = (o1 > 0.0 && o2 < 0.0) || (o2 > 0.0 && o1 < 0.0)
    val secondStraddles = (o3 > 0.0 && o4 < 0.0) || (o4 > 0.0 && o3 < 0.0)
    if (firstStraddles && secondStraddles) return 0.0
    var minimum = pointSegmentDistanceSquared(ax, ay, cx, cy, dx, dy)
    val distance = pointSegmentDistanceSquared(bx, by, cx, cy, dx, dy)
    if (distance < minimum) minimum = distance
    val reverseDistance = pointSegmentDistanceSquared(cx, cy, ax, ay, bx, by)
    if (reverseDistance < minimum) minimum = reverseDistance
    val otherReverseDistance = pointSegmentDistanceSquared(dx, dy, ax, ay, bx, by)
    if (otherReverseDistance < minimum) minimum = otherReverseDistance
    return minimum
}

/**
 * Computes the squared Euclidean distance from a point to a closed line segment.
 *
 * @param px the x coordinate of the query point
 * @param py the y coordinate of the query point
 * @param ax the x coordinate of the first endpoint of the segment
 * @param ay the y coordinate of the first endpoint of the segment
 * @param bx the x coordinate of the second endpoint of the segment
 * @param by the y coordinate of the second endpoint of the segment
 * @return the squared minimum distance from the point to the segment
 */
public fun pointSegmentDistanceSquared(
    px: Double,
    py: Double,
    ax: Double,
    ay: Double,
    bx: Double,
    by: Double,
): Double {
    val dx = bx - ax
    val dy = by - ay
    val denominator = dx * dx + dy * dy
    val relativeX = px - ax
    val relativeY = py - ay
    if (dx == 0.0 && dy == 0.0) return relativeX * relativeX + relativeY * relativeY
    val numerator = relativeX * dx + relativeY * dy
    if (denominator == 0.0 || !denominator.isFinite() || !numerator.isFinite()) {
        val distance = scaledPointSegmentDistance(px, py, ax, ay, bx, by)
        return distance * distance
    }
    val amount = (numerator / denominator).coerceIn(0.0, 1.0)
    val x = px - (ax + amount * dx)
    val y = py - (ay + amount * dy)
    return x * x + y * y
}

private fun orientation(
    ax: Double,
    ay: Double,
    bx: Double,
    by: Double,
    px: Double,
    py: Double,
): Double {
    val dx = bx - ax
    val dy = by - ay
    val pxFromA = px - ax
    val pyFromA = py - ay
    val determinant = dx * pyFromA - dy * pxFromA
    if (!determinant.isNaN()) return determinant

    // Only the sign is needed. Normalize both vectors before multiplying.
    val directionFinite = dx.isFinite() && dy.isFinite()
    val relFinite = pxFromA.isFinite() && pyFromA.isFinite()
    val x = if (directionFinite) dx else bx * .5 - ax * .5
    val y = if (directionFinite) dy else by * .5 - ay * .5
    val relX = if (relFinite) pxFromA else px * .5 - ax * .5
    val relY = if (relFinite) pyFromA else py * .5 - ay * .5
    val directionScale = maxOf(abs(x), abs(y))
    val relScale = maxOf(abs(relX), abs(relY))
    if (directionScale == 0.0 || relScale == 0.0) return 0.0
    return (x / directionScale) * (relY / relScale) - (y / directionScale) * (relX / relScale)
}

// Use a unit direction when squared lengths or dot products exceed the numeric range.
internal fun scaledPointSegmentDistance(
    px: Double,
    py: Double,
    x0: Double,
    y0: Double,
    x1: Double,
    y1: Double,
): Double {
    val dx = x1 - x0
    val dy = y1 - y0
    val finiteX = if (dx.isFinite() && dy.isFinite()) dx else x1 * .5 - x0 * .5
    val finiteY = if (dx.isFinite() && dy.isFinite()) dy else y1 * .5 - y0 * .5
    val scale = maxOf(abs(finiteX), abs(finiteY))
    val sx = finiteX / scale
    val sy = finiteY / scale
    val length = hypot(sx, sy)
    val ux = sx / length
    val uy = sy / length

    val ax = px - x0
    val ay = py - y0
    val finiteA = ax.isFinite() && ay.isFinite()
    val relAX = if (finiteA) ax else px * .5 - x0 * .5
    val relAY = if (finiteA) ay else py * .5 - y0 * .5
    if (ux * relAX + uy * relAY <= 0.0) return hypot(ax, ay)

    val bx = px - x1
    val by = py - y1
    val finiteB = bx.isFinite() && by.isFinite()
    val relBX = if (finiteB) bx else px * .5 - x1 * .5
    val relBY = if (finiteB) by else py * .5 - y1 * .5
    if (ux * relBX + uy * relBY >= 0.0) return hypot(bx, by)

    return if (finiteA && (!finiteB || maxOf(abs(ax), abs(ay)) <= maxOf(abs(bx), abs(by)))) {
        abs(ux * ay - uy * ax)
    } else {
        abs(ux * relBY - uy * relBX) * if (finiteB) 1.0 else 2.0
    }
}
