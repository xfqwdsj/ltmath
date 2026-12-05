package top.ltfan.math

import kotlin.math.abs
import kotlin.math.hypot
import kotlin.math.sqrt

/** A distance function that uses the sign to distinguish the interior from the exterior. */
public fun interface SignedDistanceField {
    /**
     * Evaluates the signed distance at a point.
     *
     * @param x the query x coordinate
     * @param y the query y coordinate
     * @return the distance in coordinate units, negative inside, zero on the boundary, and positive
     *   outside
     */
    public fun distanceAt(x: Float, y: Float): Float
}

/**
 * A double-precision distance function that uses the sign to distinguish the interior from the
 * exterior.
 */
public fun interface DoubleSignedDistanceField {
    /**
     * Evaluates the signed distance at a point.
     *
     * @param x the query x coordinate
     * @param y the query y coordinate
     * @return the distance in coordinate units, negative inside, zero on the boundary, and positive
     *   outside
     */
    public fun distanceAt(x: Double, y: Double): Double
}

/** Determines whether a point lies inside a set of closed polygon boundaries. */
public enum class PolygonFillRule {
    /** Treats a nonzero winding number as interior. */
    NonZero,
    /** Treats an odd number of crossings as interior. */
    EvenOdd,
}

/**
 * Creates the analytic signed distance field of a circle.
 *
 * @param x the finite center x coordinate
 * @param y the finite center y coordinate
 * @param radius the finite, non-negative radius
 * @return the circle distance field
 * @throws IllegalArgumentException if the center is non-finite or the radius is negative or
 *   non-finite
 */
public fun circleDistanceField(x: Float, y: Float, radius: Float): SignedDistanceField {
    require(x.isFinite() && y.isFinite() && radius.isFinite() && radius >= 0f) {
        "Circle center and radius must be finite, with a non-negative radius"
    }
    return CircleDistance(x, y, radius)
}

/**
 * Creates the analytic signed distance field of a circle in double precision.
 *
 * @param x the finite center x coordinate
 * @param y the finite center y coordinate
 * @param radius the finite, non-negative radius
 * @return the circle distance field
 * @throws IllegalArgumentException if the center is non-finite or the radius is negative or
 *   non-finite
 */
public fun circleDistanceField(x: Double, y: Double, radius: Double): DoubleSignedDistanceField {
    require(x.isFinite() && y.isFinite() && radius.isFinite() && radius >= 0.0) {
        "Circle center and radius must be finite, with a non-negative radius"
    }
    return DoubleCircleDistance(x, y, radius)
}

/**
 * Evaluates signed distance to a rounded rectangle centered at the origin.
 *
 * @param x the query x coordinate
 * @param y the query y coordinate
 * @param halfWidth half the rectangle width
 * @param halfHeight half the rectangle height
 * @param radius the corner radius from zero through the smaller half extent
 * @return the signed distance in coordinate units
 */
public fun roundedRectangleDistance(
    x: Float,
    y: Float,
    halfWidth: Float,
    halfHeight: Float,
    radius: Float,
): Float {
    val cornerX = abs(x) - (halfWidth - radius)
    val cornerY = abs(y) - (halfHeight - radius)
    val outsideX = maxOf(cornerX, 0f)
    val outsideY = maxOf(cornerY, 0f)
    return sqrt(outsideX * outsideX + outsideY * outsideY) - radius +
        minOf(maxOf(cornerX, cornerY), 0f)
}

/**
 * Evaluates signed distance to a rounded rectangle centered at the origin in double precision.
 *
 * @param x the query x coordinate
 * @param y the query y coordinate
 * @param halfWidth half the rectangle width
 * @param halfHeight half the rectangle height
 * @param radius the corner radius from zero through the smaller half extent
 * @return the signed distance in coordinate units
 */
public fun roundedRectangleDistance(
    x: Double,
    y: Double,
    halfWidth: Double,
    halfHeight: Double,
    radius: Double,
): Double {
    val cornerX = abs(x) - (halfWidth - radius)
    val cornerY = abs(y) - (halfHeight - radius)
    val outsideX = maxOf(cornerX, 0.0)
    val outsideY = maxOf(cornerY, 0.0)
    return hypot(outsideX, outsideY) - radius + minOf(maxOf(cornerX, cornerY), 0.0)
}

private class CircleDistance(
    private val x: Float,
    private val y: Float,
    private val radius: Float,
) : SignedDistanceField {
    override fun distanceAt(x: Float, y: Float): Float {
        val dx = x - this.x
        val dy = y - this.y
        return sqrt(dx * dx + dy * dy) - radius
    }
}

private class PolygonDistance(
    private val edges: FloatArray,
    private val evenOdd: Boolean,
) : SignedDistanceField {
    override fun distanceAt(x: Float, y: Float): Float {
        var bestSquared = Float.POSITIVE_INFINITY
        var winding = 0
        for (index in edges.indices step EdgeStride) {
            val ax = edges[index]
            val ay = edges[index + 1]
            val dx = edges[index + 2]
            val dy = edges[index + 3]
            val by = edges[index + 4]
            val relX = x - ax
            val relY = y - ay
            val t = ((relX * dx + relY * dy) * edges[index + 5]).coerceIn(0f, 1f)
            val distanceX = relX - dx * t
            val distanceY = relY - dy * t
            bestSquared = minOf(bestSquared, distanceX * distanceX + distanceY * distanceY)
            if ((ay > y) != (by > y)) {
                val cross = dx * relY - dy * relX
                if (dy > 0f && cross > 0f) winding++
                if (dy < 0f && cross < 0f) winding--
            }
        }
        val distance = sqrt(bestSquared)
        val inside = if (evenOdd) winding % 2 != 0 else winding != 0
        return if (inside) -distance else distance
    }
}

private const val EdgeStride = 6

/** Collects directed edges of closed polygon boundaries for a signed distance field. */
public class PolygonDistanceFieldBuilder {
    private var edges = FloatArray(16 * EdgeStride)
    private var used = 0

    /**
     * Adds one directed edge to the boundary, skipping edges of zero length.
     *
     * @param ax the start x coordinate
     * @param ay the start y coordinate
     * @param bx the end x coordinate
     * @param by the end y coordinate
     */
    public fun line(ax: Float, ay: Float, bx: Float, by: Float) {
        val dx = bx - ax
        val dy = by - ay
        val squaredLength = dx * dx + dy * dy
        if (squaredLength == 0f) return
        if (used == edges.size) edges = edges.copyOf(edges.size * 2)
        edges[used++] = ax
        edges[used++] = ay
        edges[used++] = dx
        edges[used++] = dy
        edges[used++] = by
        edges[used++] = 1f / squaredLength
    }

    /**
     * Snapshots the current boundary.
     *
     * @param fillRule the rule for determining the interior
     * @return an independent signed distance field, or null if no edges were collected
     */
    public fun build(fillRule: PolygonFillRule): SignedDistanceField? =
        if (used == 0) null
        else PolygonDistance(edges.copyOf(used), fillRule == PolygonFillRule.EvenOdd)
}

private class DoubleCircleDistance(
    private val x: Double,
    private val y: Double,
    private val radius: Double,
) : DoubleSignedDistanceField {
    override fun distanceAt(x: Double, y: Double): Double {
        val dx = x - this.x
        val dy = y - this.y
        return hypot(dx, dy) - radius
    }
}

private class DoublePolygonDistance(
    private val edges: DoubleArray,
    private val evenOdd: Boolean,
) : DoubleSignedDistanceField {
    override fun distanceAt(x: Double, y: Double): Double {
        var best = Double.POSITIVE_INFINITY
        var winding = 0
        for (index in edges.indices step EdgeStride) {
            val ax = edges[index]
            val ay = edges[index + 1]
            val bx = edges[index + 2]
            val by = edges[index + 3]
            val unitX = edges[index + 4]
            val unitY = edges[index + 5]
            val relAX = x - ax
            val relAY = y - ay
            val relBX = x - bx
            val relBY = y - by
            val scaleA = if (relAX.isFinite() && relAY.isFinite()) 1.0 else 0.5
            val scaledAX = if (scaleA == 1.0) relAX else x * 0.5 - ax * 0.5
            val scaledAY = if (scaleA == 1.0) relAY else y * 0.5 - ay * 0.5
            val cross = unitX * scaledAY - unitY * scaledAX
            val distance =
                if (unitX * scaledAX + unitY * scaledAY <= 0.0) {
                    hypot(relAX, relAY)
                } else {
                    val scaleB = if (relBX.isFinite() && relBY.isFinite()) 1.0 else 0.5
                    val scaledBX = if (scaleB == 1.0) relBX else x * 0.5 - bx * 0.5
                    val scaledBY = if (scaleB == 1.0) relBY else y * 0.5 - by * 0.5
                    if (unitX * scaledBX + unitY * scaledBY >= 0.0) hypot(relBX, relBY)
                    else if (
                        maxOf(abs(scaledAX), abs(scaledAY)) <= maxOf(abs(scaledBX), abs(scaledBY))
                    )
                        abs(cross) / scaleA
                    else abs(unitX * scaledBY - unitY * scaledBX) / scaleB
                }
            best = minOf(best, distance)
            if ((ay > y) != (by > y)) {
                if (by > ay && cross > 0.0) winding++
                if (by < ay && cross < 0.0) winding--
            }
        }
        val inside = if (evenOdd) winding % 2 != 0 else winding != 0
        return if (inside) -best else best
    }
}

/** Collects directed polygon edges for a double-precision signed distance field. */
public class DoublePolygonDistanceFieldBuilder {
    private var edges = DoubleArray(16 * EdgeStride)
    private var used = 0

    /**
     * Adds one directed edge to the boundary, skipping edges of zero length.
     *
     * @param ax the start x coordinate
     * @param ay the start y coordinate
     * @param bx the end x coordinate
     * @param by the end y coordinate
     * @throws IllegalArgumentException if any coordinate is non-finite
     */
    public fun line(ax: Double, ay: Double, bx: Double, by: Double) {
        require(ax.isFinite() && ay.isFinite() && bx.isFinite() && by.isFinite()) {
            "Polygon coordinates must be finite"
        }
        val dx = bx - ax
        val dy = by - ay
        if (dx == 0.0 && dy == 0.0) return
        val finiteDifference = dx.isFinite() && dy.isFinite()
        val finiteX = if (finiteDifference) dx else bx * 0.5 - ax * 0.5
        val finiteY = if (finiteDifference) dy else by * 0.5 - ay * 0.5
        val scale = maxOf(abs(finiteX), abs(finiteY))
        val scaledX = finiteX / scale
        val scaledY = finiteY / scale
        val length = hypot(scaledX, scaledY)
        if (used == edges.size) edges = edges.copyOf(edges.size * 2)
        edges[used++] = ax
        edges[used++] = ay
        edges[used++] = bx
        edges[used++] = by
        edges[used++] = scaledX / length
        edges[used++] = scaledY / length
    }

    /**
     * Snapshots the current boundary.
     *
     * @param fillRule the rule for determining the interior
     * @return an independent signed distance field, or null if no edges were collected
     */
    public fun build(fillRule: PolygonFillRule): DoubleSignedDistanceField? =
        if (used == 0) null
        else DoublePolygonDistance(edges.copyOf(used), fillRule == PolygonFillRule.EvenOdd)
}
