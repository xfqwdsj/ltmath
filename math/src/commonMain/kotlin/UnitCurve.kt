package top.ltfan.math

/**
 * A deterministic response over the unit interval.
 *
 * Implementations map zero to zero and one to one, clamp finite inputs to `[0, 1]`, and return a
 * finite value in that interval. The response may rise and fall between the endpoints.
 */
public fun interface UnitCurve {
    /**
     * Evaluates the response at a finite position in double precision.
     *
     * @param input the position, clamped to `[0, 1]`
     * @return the response in `[0, 1]`
     */
    public fun transform(input: Double): Double

    /**
     * Evaluates the response for a single-precision input.
     *
     * The default implementation evaluates in double precision and rounds the result to `Float`.
     *
     * @param input the position, clamped to `[0, 1]`
     * @return the response in `[0, 1]`
     */
    public fun transform(input: Float): Float = transform(input.toDouble()).toFloat()

    /**
     * Reflects the response through the midpoint of the unit square.
     *
     * @return the response whose value at `x` is `1 - transform(1 - x)`
     */
    public fun reversed(): UnitCurve = ReflectedUnitCurve(this)

    /** A linear response equal to the clamped input position. */
    public data object Linear : DifferentiableUnitCurve, UnitCurveWithExtrema {
        override fun transform(input: Float): Float = input.coerceIn(0f, 1f)

        override fun transform(input: Double): Double = input.coerceIn(0.0, 1.0)

        override fun slope(input: Float): Float = if (input in 0f..1f) 1f else 0f

        override fun slope(input: Double): Double = if (input in 0.0..1.0) 1.0 else 0.0

        override fun minimumOn(start: Float, end: Float): Float = transform(minOf(start, end))

        override fun maximumOn(start: Float, end: Float): Float = transform(maxOf(start, end))

        override fun minimumOn(start: Double, end: Double): Double = transform(minOf(start, end))

        override fun maximumOn(start: Double, end: Double): Double = transform(maxOf(start, end))

        override fun reversed(): Linear = this
    }
}

private data class ReflectedUnitCurve(private val curve: UnitCurve) : UnitCurve {
    override fun transform(input: Float): Float = 1f - curve.transform(1f - input)

    override fun transform(input: Double): Double = 1.0 - curve.transform(1.0 - input)

    override fun reversed(): UnitCurve = curve
}

/** A unit response that can evaluate its derivative with respect to the input. */
public interface DifferentiableUnitCurve : UnitCurve {
    /**
     * Evaluates the slope in double precision.
     *
     * @param input the finite position
     * @return the derivative inside the interval, a one-sided limit at an endpoint, or zero outside
     *   it. A vertical tangent can give infinity. An undefined slope can give `NaN`.
     */
    public fun slope(input: Double): Double

    /**
     * Evaluates the slope for a single-precision input.
     *
     * @param input the finite position
     * @return the derivative with the same endpoint and singularity behavior as the double overload
     */
    public fun slope(input: Float): Float = slope(input.toDouble()).toFloat()
}

/** A unit response that can evaluate local extrema over an input interval. */
public interface UnitCurveWithExtrema : UnitCurve {
    /**
     * Finds the smallest response between two positions.
     *
     * @param start the first position, clamped to `[0, 1]`
     * @param end the second position, clamped to `[0, 1]`
     * @return the minimum response, including any interior minimum
     */
    public fun minimumOn(start: Double, end: Double): Double

    /**
     * Finds the largest response between two positions.
     *
     * @param start the first position, clamped to `[0, 1]`
     * @param end the second position, clamped to `[0, 1]`
     * @return the maximum response, including any interior maximum
     */
    public fun maximumOn(start: Double, end: Double): Double

    /**
     * Finds the smallest response between two single-precision positions.
     *
     * @param start the first position, clamped to `[0, 1]`
     * @param end the second position, clamped to `[0, 1]`
     * @return the minimum response, including any interior minimum
     */
    public fun minimumOn(start: Float, end: Float): Float =
        minimumOn(start.toDouble(), end.toDouble()).toFloat()

    /**
     * Finds the largest response between two single-precision positions.
     *
     * @param start the first position, clamped to `[0, 1]`
     * @param end the second position, clamped to `[0, 1]`
     * @return the maximum response, including any interior maximum
     */
    public fun maximumOn(start: Float, end: Float): Float =
        maximumOn(start.toDouble(), end.toDouble()).toFloat()
}

/**
 * Evaluates the cubic Hermite transition between zero and one.
 *
 * @param input the position, clamped to `[0, 1]`
 * @return the response in `[0, 1]`
 */
public fun smoothstep(input: Float): Float {
    val t = input.coerceIn(0f, 1f)
    return t * t * (3f - 2f * t)
}

/**
 * Evaluates the derivative of [smoothstep].
 *
 * @param input the position at which to evaluate the slope
 * @return the slope, with zero at and beyond either endpoint
 */
public fun smoothstepDerivative(input: Float): Float {
    val t = input.coerceIn(0f, 1f)
    return 6f * t * (1f - t)
}

/**
 * Evaluates the cubic Hermite transition between zero and one in double precision.
 *
 * @param input the position, clamped to `[0, 1]`
 * @return the response in `[0, 1]`
 */
public fun smoothstep(input: Double): Double {
    val t = input.coerceIn(0.0, 1.0)
    return t * t * (3.0 - 2.0 * t)
}

/**
 * Evaluates the derivative of [smoothstep] in double precision.
 *
 * @param input the position at which to evaluate the slope
 * @return the slope, with zero at and beyond either endpoint
 */
public fun smoothstepDerivative(input: Double): Double {
    val t = input.coerceIn(0.0, 1.0)
    return 6.0 * t * (1.0 - t)
}
