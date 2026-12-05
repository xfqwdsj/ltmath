package top.ltfan.math

import kotlin.math.cbrt
import kotlin.math.nextUp
import kotlin.math.sqrt

private const val DefaultFloatParameterTolerance = 1f / 65_536f
private const val DefaultDoubleParameterTolerance = 1e-12

/** One axis of a cubic bezier from 0 to 1 through [first] and [second]. */
private fun coordinate(t: Float, first: Float, second: Float): Float {
    val inverse = 1f - t
    return 3f * inverse * inverse * t * first + 3f * inverse * t * t * second + t * t * t
}

/**
 * A response that solves for x along a [CubicBezier] with unit endpoints.
 *
 * @property bezier Supplies the geometry and control points of the response.
 */
public class CubicBezierResponse
internal constructor(
    public val bezier: CubicBezier,
) : DifferentiableUnitCurve, UnitCurveWithExtrema {
    private val x1: Double
        get() = bezier.control1.x

    private val y1: Double
        get() = bezier.control1.y

    private val x2: Double
        get() = bezier.control2.x

    private val y2: Double
        get() = bezier.control2.y

    init {
        require(
            bezier.start.x == 0.0 &&
                bezier.start.y == 0.0 &&
                bezier.end.x == 1.0 &&
                bezier.end.y == 1.0,
        ) {
            "Unit response endpoints must be (0, 0) and (1, 1)"
        }
        require(x1 in 0.0..1.0 && x2 in 0.0..1.0) {
            "Unit response x controls must be within 0..1"
        }
        require(isBoundedResponse(y1, y2)) { "Curve response must stay within 0..1" }
    }

    override fun reversed(): CubicBezierResponse {
        val firstY = 1.0 - y2
        val secondY = 1.0 - y1
        if (isBoundedResponse(firstY, secondY)) {
            return CubicBezier.unit(1.0 - x2, firstY, 1.0 - x1, secondY).asUnitCurve()
        }
        // Reflection can round a control onto an endpoint and consume the available
        // slack. Blend a few ulps toward y(t) = t to keep the rounded controls bounded.
        val blend = 8.0 * (1.0.nextUp() - 1.0)
        return CubicBezier.unit(
                1.0 - x2,
                lerp(firstY, 1.0 / 3.0, blend),
                1.0 - x1,
                lerp(secondY, 2.0 / 3.0, blend),
            )
            .asUnitCurve()
    }

    private val extrema: List<Point> =
        if (y1 <= 1.0 && y2 >= 0.0) emptyList()
        else
            stationaryParameters(y1, y2).map { t ->
                Point(coordinate(t, x1, x2), coordinate(t, y1, y2).coerceIn(0.0, 1.0))
            }

    override fun transform(input: Float): Float = transform(input, DefaultFloatParameterTolerance)

    override fun transform(input: Double): Double =
        transform(input, DefaultDoubleParameterTolerance)

    override fun slope(input: Float): Float = slope(input, DefaultFloatParameterTolerance)

    override fun slope(input: Double): Double = slope(input, DefaultDoubleParameterTolerance)

    override fun minimumOn(start: Float, end: Float): Float = extremeOn(start, end, maximum = false)

    override fun maximumOn(start: Float, end: Float): Float = extremeOn(start, end, maximum = true)

    override fun minimumOn(start: Double, end: Double): Double =
        extremeOn(start, end, maximum = false)

    override fun maximumOn(start: Double, end: Double): Double =
        extremeOn(start, end, maximum = true)

    /**
     * Evaluates the response in single precision with an explicit inversion tolerance.
     *
     * @param input the x position
     * @param parameterTolerance the maximum width of the parameter bracket in `(0, 1]`
     * @return the response in `[0, 1]`
     * @throws IllegalArgumentException if [parameterTolerance] is outside `(0, 1]`
     */
    public fun transform(input: Float, parameterTolerance: Float): Float {
        checkTolerance(parameterTolerance.toDouble())
        if (input <= 0f) return 0f
        if (input >= 1f) return 1f
        val firstY = y1.toFloat()
        val secondY = y2.toFloat()
        if (x1.toFloat() == firstY && x2.toFloat() == secondY) return input
        return coordinate(parameterAt(input, parameterTolerance), firstY, secondY).coerceIn(0f, 1f)
    }

    /**
     * Evaluates the response in double precision with an explicit inversion tolerance.
     *
     * @param input the x position
     * @param parameterTolerance the maximum width of the parameter bracket in `(0, 1]`
     * @return the response in `[0, 1]`
     * @throws IllegalArgumentException if [parameterTolerance] is outside `(0, 1]`
     */
    public fun transform(input: Double, parameterTolerance: Double): Double {
        checkTolerance(parameterTolerance)
        if (input <= 0.0) return 0.0
        if (input >= 1.0) return 1.0
        if (x1 == y1 && x2 == y2) return input
        return coordinate(parameterAt(input, parameterTolerance), y1, y2).coerceIn(0.0, 1.0)
    }

    /**
     * Evaluates the slope with respect to x in single precision with an explicit inversion
     * tolerance.
     *
     * @param input the x position
     * @param parameterTolerance the maximum width of the parameter bracket in `(0, 1]`
     * @return the slope, with one-sided limits at the endpoints
     * @throws IllegalArgumentException if [parameterTolerance] is outside `(0, 1]`
     */
    public fun slope(input: Float, parameterTolerance: Float): Float {
        checkTolerance(parameterTolerance.toDouble())
        if (input !in 0f..1f) return 0f
        val firstX = x1.toFloat()
        val firstY = y1.toFloat()
        val secondX = x2.toFloat()
        val secondY = y2.toFloat()
        if (input == 0f) return endpointSlope(firstX, firstY, secondX, secondY)
        if (input == 1f) return endpointSlope(1f - secondX, 1f - secondY, 1f - firstX, 1f - firstY)
        if (firstX == firstY && secondX == secondY) return 1f
        if (firstX == 1f && secondX == 0f) {
            return stationaryXSlope(input.toDouble(), firstY.toDouble(), secondY.toDouble())
                .toFloat()
        }
        val t = parameterAt(input, parameterTolerance)
        return velocity(t, firstY, secondY) / velocity(t, firstX, secondX)
    }

    /**
     * Evaluates the slope with respect to x in double precision with an explicit inversion
     * tolerance.
     *
     * @param input the x position
     * @param parameterTolerance the maximum width of the parameter bracket in `(0, 1]`
     * @return the slope, with one-sided limits at the endpoints
     * @throws IllegalArgumentException if [parameterTolerance] is outside `(0, 1]`
     */
    public fun slope(input: Double, parameterTolerance: Double): Double {
        checkTolerance(parameterTolerance)
        if (input !in 0.0..1.0) return 0.0
        if (input == 0.0) return endpointSlope(x1, y1, x2, y2)
        if (input == 1.0) return endpointSlope(1.0 - x2, 1.0 - y2, 1.0 - x1, 1.0 - y1)
        if (x1 == y1 && x2 == y2) return 1.0
        if (x1 == 1.0 && x2 == 0.0) return stationaryXSlope(input, y1, y2)
        val t = parameterAt(input, parameterTolerance)
        return velocity(t, y1, y2) / velocity(t, x1, x2)
    }

    private fun parameterAt(x: Float, tolerance: Float): Float {
        val first = x1.toFloat()
        val second = x2.toFloat()
        if (first == 1f && second == 0f) return stationaryXParameter(x.toDouble()).toFloat()
        var low = 0f
        var high = 1f
        do {
            val t = (low + high) * .5f
            if (t == low || t == high) return t
            if (coordinate(t, first, second) < x) low = t else high = t
            if (high - low <= tolerance) return t
        } while (true)
    }

    private fun parameterAt(x: Double, tolerance: Double): Double {
        if (x1 == 1.0 && x2 == 0.0) return stationaryXParameter(x)
        var low = 0.0
        var high = 1.0
        while (high - low > tolerance) {
            val t = low + (high - low) * .5
            if (t == low || t == high) return t
            val position = coordinate(t, x1, x2)
            if (position == x) return t
            if (position < x) low = t else high = t
        }
        return low + (high - low) * .5
    }

    override fun equals(other: Any?): Boolean =
        this === other || (other is CubicBezierResponse && bezier == other.bezier)

    override fun hashCode(): Int = bezier.hashCode()

    override fun toString(): String = "CubicBezierResponse(bezier=$bezier)"

    private fun extremeOn(start: Float, end: Float, maximum: Boolean): Float {
        val low = minOf(start, end).coerceIn(0f, 1f)
        val high = maxOf(start, end).coerceIn(0f, 1f)
        if (extrema.isEmpty()) {
            return transform(if (maximum) high else low)
        }
        val first = transform(low)
        if (low == high) return first
        val last = transform(high)
        var result = if (maximum) maxOf(first, last) else minOf(first, last)
        for (index in extrema.indices) {
            val point = extrema[index]
            if (point.x.toFloat() !in low..high) continue
            val value = point.y.toFloat()
            result = if (maximum) maxOf(result, value) else minOf(result, value)
        }
        return result
    }

    private fun extremeOn(start: Double, end: Double, maximum: Boolean): Double {
        val low = minOf(start, end).coerceIn(0.0, 1.0)
        val high = maxOf(start, end).coerceIn(0.0, 1.0)
        if (extrema.isEmpty()) {
            return transform(if (maximum) high else low)
        }
        val first = transform(low)
        if (low == high) return first
        val last = transform(high)
        var result = if (maximum) maxOf(first, last) else minOf(first, last)
        for (index in extrema.indices) {
            val point = extrema[index]
            if (point.x !in low..high) continue
            val value = point.y
            result = if (maximum) maxOf(result, value) else minOf(result, value)
        }
        return result
    }
}

private const val TwiceInverseSqrtThree = 1.1547005383792517

// Factoring t out of y(t) leaves a homogeneous quadratic in (1 - t, t).
// Its mixed term can be negative up to twice the geometric mean of its diagonal
// coefficients. Apply the same bound to 1 - y(1 - t).
private fun isBoundedResponse(first: Double, second: Double): Boolean =
    first >= 0.0 &&
        second <= 1.0 &&
        (first <= 1.0 && second >= 0.0 ||
            second >= -TwiceInverseSqrtThree * sqrt(first) &&
                first <= 1.0 + TwiceInverseSqrtThree * sqrt(1.0 - second))

@Suppress("UnnecessaryVariable")
private fun stationaryParameters(first: Double, second: Double): List<Double> {
    val a = 1.0 + 3.0 * (first - second)
    val b = 2.0 * (second - 2.0 * first)
    val c = first
    if (a == 0.0)
        return if (b != 0.0) listOf(-c / b).filter { it > 0.0 && it < 1.0 } else emptyList()
    val discriminant = b * b - 4.0 * a * c
    if (discriminant <= 0.0) return emptyList()
    val root = sqrt(discriminant)
    val q = -0.5 * (b + if (b >= 0.0) root else -root)
    return listOf(q / a, c / q).filter { it > 0.0 && it < 1.0 }
}

private fun stationaryXParameter(x: Double): Double {
    val lowerX = minOf(x, 1.0 - x)
    val displacement = cbrt((lowerX - 0.5) * 0.25)
    // Factor x(t) about t = 0 to avoid cancellation near the endpoint.
    val t = lowerX / (4.0 * (displacement * (displacement - 0.5) + 0.25))
    return if (x <= 0.5) t else 1.0 - t
}

private fun stationaryXSlope(x: Double, y1: Double, y2: Double): Double {
    val displacement = cbrt((x - 0.5) / 4.0)
    if (displacement != 0.0) {
        return velocity(stationaryXParameter(x), y1, y2) / (12.0 * displacement * displacement)
    }
    val velocity = (1.0 - y1) + y2
    return when {
        velocity > 0.0 -> Double.POSITIVE_INFINITY
        velocity < 0.0 -> Double.NEGATIVE_INFINITY
        y1 != 1.0 || y2 != 0.0 -> Double.NaN
        else -> 1.0
    }
}

private fun checkTolerance(tolerance: Double) {
    require(tolerance > 0.0 && tolerance <= 1.0) { "Parameter tolerance must be within (0, 1]" }
}

private fun coordinate(t: Double, first: Double, second: Double): Double =
    unitCubicCoordinate(t, first, second)

private fun velocity(t: Double, first: Double, second: Double): Double =
    cubicAxisVelocity(t, first, second - first, 1.0 - second)

private fun endpointSlope(x1: Double, y1: Double, x2: Double, y2: Double): Double =
    when {
        x1 > 0.0 -> y1 / x1
        y1 > 0.0 -> Double.POSITIVE_INFINITY
        x2 > 0.0 -> y2 / x2
        y2 > 0.0 -> Double.POSITIVE_INFINITY
        else -> 1.0
    }

private fun velocity(t: Float, first: Float, second: Float): Float {
    val u = 1f - t
    return 3f * (u * u * first + 2f * u * t * (second - first) + t * t * (1f - second))
}

private fun endpointSlope(x1: Float, y1: Float, x2: Float, y2: Float): Float =
    when {
        x1 > 0f -> y1 / x1
        y1 > 0f -> Float.POSITIVE_INFINITY
        x2 > 0f -> y2 / x2
        y2 > 0f -> Float.POSITIVE_INFINITY
        else -> 1f
    }
