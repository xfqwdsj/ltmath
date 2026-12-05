package top.ltfan.math

import kotlin.math.abs
import kotlin.math.pow

/**
 * Multiplies a column-major 3×3 matrix by a column vector.
 *
 * @param matrix nine coefficients in column-major order
 * @param x the first vector component
 * @param y the second vector component
 * @param z the third vector component
 * @return a new array with the three resulting vector components in x, y, z order
 * @throws IllegalArgumentException if the matrix does not have nine coefficients
 */
public fun multiplyMatrix3x3(matrix: FloatArray, x: Float, y: Float, z: Float): FloatArray {
    require(matrix.size == 9) { "A 3×3 matrix has nine coefficients" }
    return floatArrayOf(
        matrix[0] * x + matrix[3] * y + matrix[6] * z,
        matrix[1] * x + matrix[4] * y + matrix[7] * z,
        matrix[2] * x + matrix[5] * y + matrix[8] * z,
    )
}

/**
 * Multiplies a column-major 3×3 matrix by a column vector using double-precision coefficients.
 *
 * @param matrix nine coefficients in column-major order
 * @param x the first vector component
 * @param y the second vector component
 * @param z the third vector component
 * @return a new array with the three resulting vector components in x, y, z order
 * @throws IllegalArgumentException if the matrix does not have nine coefficients
 */
public fun multiplyMatrix3x3(matrix: DoubleArray, x: Double, y: Double, z: Double): DoubleArray {
    require(matrix.size == 9) { "A 3×3 matrix has nine coefficients" }
    return doubleArrayOf(
        matrix[0] * x + matrix[3] * y + matrix[6] * z,
        matrix[1] * x + matrix[4] * y + matrix[7] * z,
        matrix[2] * x + matrix[5] * y + matrix[8] * z,
    )
}

/**
 * Applies the extended-sRGB encoding transfer function.
 *
 * @param value a linear extended-sRGB channel
 * @return the encoded channel with sign and extended range preserved
 */
public fun encodeExtendedSrgb(value: Float): Float =
    sign(value) *
        if (abs(value) <= .0031308f) abs(value) * 12.92f
        else 1.055f * abs(value).toDouble().pow(1.0 / 2.4).toFloat() - .055f

/**
 * Applies the extended-sRGB decoding transfer function.
 *
 * @param value an encoded extended-sRGB channel
 * @return the linear channel with sign and extended range preserved
 */
public fun decodeExtendedSrgb(value: Float): Float =
    sign(value) *
        if (abs(value) <= .04045f) abs(value) / 12.92f
        else ((abs(value) + .055f) / 1.055f).toDouble().pow(2.4).toFloat()

/**
 * Applies the extended-sRGB encoding transfer function in double precision.
 *
 * @param value a linear extended-sRGB channel
 * @return the encoded channel with sign and extended range preserved
 */
public fun encodeExtendedSrgb(value: Double): Double {
    val magnitude = abs(value)
    val encoded =
        if (magnitude <= .0031308) magnitude * 12.92 else 1.055 * magnitude.pow(1.0 / 2.4) - .055
    return if (value < 0.0) -encoded else encoded
}

/**
 * Applies the extended-sRGB decoding transfer function in double precision.
 *
 * @param value an encoded extended-sRGB channel
 * @return the linear channel with sign and extended range preserved
 */
public fun decodeExtendedSrgb(value: Double): Double {
    val magnitude = abs(value)
    val decoded =
        if (magnitude <= .04045) magnitude / 12.92 else ((magnitude + .055) / 1.055).pow(2.4)
    return if (value < 0.0) -decoded else decoded
}

private fun sign(value: Float): Float =
    when {
        value > 0f -> 1f
        value < 0f -> -1f
        else -> 0f
    }
