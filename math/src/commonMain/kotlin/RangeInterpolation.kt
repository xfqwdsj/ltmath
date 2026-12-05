package top.ltfan.math

/**
 * Finds the position of a value within an integer range.
 *
 * @param value the integer to locate
 * @return the fraction clamped to `[0, 1]`, or zero for a point range
 * @receiver a nonempty integer range
 * @throws IllegalArgumentException if the range is empty
 */
public fun LongRange.fractionOf(value: Long): Double {
    require(!isEmpty()) { "Range must be ordered" }
    if (first == last || value <= first) return 0.0
    if (value >= last) return 1.0
    val start = first.toULong()
    return (value.toULong() - start).toDouble() / (last.toULong() - start).toDouble()
}

/**
 * Interpolates over the full signed Long domain at a rational fraction.
 *
 * @param numerator the fractional numerator, at most [denominator]
 * @param denominator the positive fractional denominator
 * @return the nearest integer, with ties rounded toward the higher endpoint
 * @receiver a nonempty integer range
 * @throws IllegalArgumentException if the range is empty or the fraction is outside `[0, 1]` or
 *   undefined
 */
public fun LongRange.interpolate(numerator: UInt, denominator: UInt): Long {
    require(!isEmpty()) { "Range must be ordered" }
    require(denominator > 0u && numerator <= denominator) {
        "The fraction must be between zero and one"
    }
    val start = first.toULong()
    val span = last.toULong() - start
    val n = numerator.toULong()
    val d = denominator.toULong()
    val offset = (span / d) * n + ((span % d) * n + d / 2uL) / d
    return (start + offset).toLong()
}

/**
 * Finds the position of a value within a floating-point range.
 *
 * @param value the value to locate
 * @return the clamped fraction, zero for a point range with a numeric value, or NaN for a NaN value
 * @receiver a range with finite, ordered bounds
 * @throws IllegalArgumentException if a bound is non-finite or the bounds are reversed
 */
public fun ClosedFloatingPointRange<Double>.fractionOf(value: Double): Double {
    val start = this.start
    val end = endInclusive
    require(start.isFinite() && end.isFinite() && start <= end) {
        "Bounds must be finite and ordered"
    }
    if (value.isNaN()) return Double.NaN
    if (start == end || value <= start) return 0.0
    if (value >= end) return 1.0
    val span = end - start
    return if (span.isFinite()) (value - start) / span
    else (value / 2.0 - start / 2.0) / (end / 2.0 - start / 2.0)
}

/**
 * Interpolates over a finite floating-point range.
 *
 * @param fraction the finite interpolation fraction, clamped to `[0, 1]`
 * @return the interpolated value within the range
 * @receiver a range with finite, ordered bounds
 * @throws IllegalArgumentException if a bound or the fraction is non-finite, or the bounds are
 *   reversed
 */
public fun ClosedFloatingPointRange<Double>.interpolate(fraction: Double): Double {
    val start = this.start
    val end = endInclusive
    require(start.isFinite() && end.isFinite() && start <= end) {
        "Bounds must be finite and ordered"
    }
    require(fraction.isFinite()) { "Fraction must be finite" }
    if (fraction <= 0.0 || start == end) return start
    if (fraction >= 1.0) return end
    return ((1.0 - fraction) * start + fraction * end).coerceIn(start, end)
}
