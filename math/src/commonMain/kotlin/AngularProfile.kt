package top.ltfan.math

/**
 * A response interpolated along a directed arc.
 *
 * @property arc Specifies where this response is defined.
 * @property from Gives the response at fraction zero, including for a point arc.
 * @property to Gives the response at fraction one.
 * @property curve Maps the traversal fraction to an interpolation weight.
 * @throws IllegalArgumentException if either response value is non-finite
 */
public data class AngularResponse(
    public val arc: AngleArc,
    public val from: Double,
    public val to: Double = from,
    public val curve: UnitCurve = UnitCurve.Linear,
) {
    init {
        require(from.isFinite() && to.isFinite()) { "Angular responses must be finite" }
    }

    /**
     * Creates a response from single-precision endpoint values.
     *
     * @param arc the arc on which the response is defined
     * @param from the starting response
     * @param to the final response
     * @param curve the response curve used for interpolation
     * @throws IllegalArgumentException if either response value is non-finite
     */
    public constructor(
        arc: AngleArc,
        from: Float,
        to: Float = from,
        curve: UnitCurve = UnitCurve.Linear,
    ) : this(arc, from.toDouble(), to.toDouble(), curve)
}

/**
 * An ordered piecewise function on the circle. The last matching response takes precedence.
 *
 * @param responses the response declarations to snapshot in declaration order
 * @property defaultValue Supplies the response when no declaration matches.
 * @throws IllegalArgumentException if the default response is non-finite
 */
public class AngularProfile(
    responses: List<AngularResponse>,
    public val defaultValue: Double = 0.0,
) {
    private val values = responses.toList()

    /** Lists the responses in declaration order. */
    public val responses: List<AngularResponse> =
        object : AbstractList<AngularResponse>() {
            override val size: Int
                get() = values.size

            override fun get(index: Int): AngularResponse = values[index]
        }

    init {
        require(defaultValue.isFinite()) { "The default response must be finite" }
    }

    /**
     * Creates a profile from a single-precision default.
     *
     * @param responses the declarations to snapshot
     * @param defaultValue the response for unmatched directions
     * @throws IllegalArgumentException if the default response is non-finite
     */
    public constructor(
        responses: List<AngularResponse>,
        defaultValue: Float,
    ) : this(responses, defaultValue.toDouble())

    /**
     * Evaluates the last matching angular response in single precision.
     *
     * @param angle the direction to evaluate
     * @param tolerance the non-negative angular margin at arc endpoints
     * @return the interpolated response or [defaultValue]
     * @throws IllegalArgumentException if the tolerance is negative
     */
    public fun evaluateFloat(angle: Angle, tolerance: Angle = Zero): Float =
        interpolate(angle, tolerance) { curve, progress ->
                curve.transform(progress.toFloat()).toDouble()
            }
            .toFloat()

    /**
     * Evaluates the last matching response in double precision.
     *
     * @param angle the direction to evaluate
     * @param tolerance the non-negative angular margin at arc endpoints
     * @return the interpolated response or [defaultValue]
     * @throws IllegalArgumentException if the tolerance is negative
     */
    public fun evaluate(angle: Angle, tolerance: Angle = Zero): Double =
        interpolate(angle, tolerance) { curve, progress -> curve.transform(progress) }

    private inline fun interpolate(
        angle: Angle,
        tolerance: Angle,
        weightAt: (UnitCurve, Double) -> Double,
    ): Double {
        require(tolerance >= Zero) { "Angular tolerance must be non-negative" }
        for (index in values.indices.reversed()) {
            val (arc, from, to, curve) = values[index]
            val progress = arc.progressAt(angle, tolerance) ?: continue
            if (from == to || progress == 0.0) return from
            if (progress == 1.0) return to
            val weight = weightAt(curve, progress)
            val delta = to - from
            return if (delta.isFinite()) from + delta * weight
            else from * (1.0 - weight) + to * weight
        }
        return defaultValue
    }

    /**
     * Rotates the arcs while preserving declaration order and their responses.
     *
     * @param delta the signed rotation
     * @return the rotated profile
     * @throws IllegalArgumentException if an intermediate or resulting angle is non-finite
     */
    public fun rotated(delta: Angle): AngularProfile =
        AngularProfile(values.map { it.copy(arc = it.arc.rotated(delta)) }, defaultValue)

    /**
     * Reflects the arcs while preserving declaration order and their responses.
     *
     * @param axis the direction of the reflection axis
     * @return the reflected profile
     * @throws IllegalArgumentException if an intermediate or resulting angle is non-finite
     */
    public fun reflected(axis: Angle): AngularProfile =
        AngularProfile(values.map { it.copy(arc = it.arc.reflected(axis)) }, defaultValue)

    override fun equals(other: Any?): Boolean =
        this === other ||
            (other is AngularProfile &&
                defaultValue.toBits() == other.defaultValue.toBits() &&
                values == other.values)

    override fun hashCode(): Int = 31 * values.hashCode() + defaultValue.toBits().hashCode()

    override fun toString(): String =
        "AngularProfile(responses=$values, defaultValue=$defaultValue)"
}
