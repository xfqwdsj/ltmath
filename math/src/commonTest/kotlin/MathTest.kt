package top.ltfan.math

import kotlin.math.PI
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class MathTest {
    @Test
    fun segmentDistanceHandlesExtremeFiniteEndpoints() {
        assertEquals(1.0, pointSegmentDistanceSquared(0.0, 1.0, -1e200, 0.0, 1e200, 0.0))
        assertEquals(
            0.0,
            distanceSquaredBetweenSegments(
                -1e200,
                -1e200,
                1e200,
                1e200,
                -1e200,
                -2e200,
                1e200,
                2e200,
            ),
        )
    }

    @Test
    fun flatteningPreservesFiniteCoordinatesAtExtremeScales() {
        val scale = Double.MAX_VALUE
        val curve =
            CubicBezier(Point(scale, 0.0), Point(scale, 1.0), Point(scale, 1.0), Point(scale, 0.0))
        val doubleChords = mutableListOf<Pair<Point, Point>>()
        curve.flatten(.5) { start, end -> doubleChords += start to end }
        assertEquals(2, doubleChords.size)
        assertEquals(Point(scale, .75), doubleChords.first().second)
        assertEquals(curve.end, doubleChords.last().second)

        var chords = 0
        flattenCubic(-scale, 0.0, -scale, 1.0, scale, 1.0, scale, 0.0, 1.0) { ax, _, bx, _ ->
            assertEquals(-scale, ax)
            assertEquals(scale, bx)
            chords++
        }
        assertEquals(1, chords)

        var floatMaximum = 0f
        flattenConic(1f, 0f, 1f, 1f, 1f, 0f, Float.MAX_VALUE, .75f) { x0, y0, x1, y1 ->
            assertEquals(1f, x0)
            assertEquals(1f, x1)
            floatMaximum = maxOf(floatMaximum, y0, y1)
        }
        assertEquals(1f, floatMaximum)

        var doubleMaximum = 0.0
        flattenConic(1.0, 0.0, 1.0, 1.0, 1.0, 0.0, scale, .75) { x0, y0, x1, y1 ->
            assertEquals(1.0, x0)
            assertEquals(1.0, x1)
            doubleMaximum = maxOf(doubleMaximum, y0, y1)
        }
        assertEquals(1.0, doubleMaximum)
    }

    @Test
    fun anglesRetainTurnsAndNormalizeIndependently() {
        assertEquals(450.0, 450.degrees.degrees, 1e-12)
        assertEquals(90.degrees, 90f.degrees)
        assertEquals(90.degrees, 90.0.degrees)
        assertEquals(Angle.HalfTurn, 1.piRadians)
        assertEquals(Angle.QuarterTurn, (PI / 2.0).radians)
        assertEquals(90.0, 450.degrees.normalized().degrees, 1e-12)
        assertEquals(270.0, (-90).degrees.normalized().degrees, 1e-12)
        assertTrue(359.999999999999.degrees.normalized() > 359.degrees)
        assertEquals(-90.0, Angle.Zero.shortestTurnTo(270.degrees).degrees, 1e-12)
    }

    @Test
    fun directedArcsSupportBothDirectionsAndEndpointTolerance() {
        val arc = AngleArc.positiveBetween(350.degrees, 10.degrees)
        assertEquals(.5, assertNotNull(arc.progressAt(Angle.Zero)), 1e-12)
        assertEquals(0.0, arc.progressAt(349.9995.degrees, .001.degrees))
        assertEquals(1.0, arc.progressAt(10.0005.degrees, .001.degrees))
        assertNull(arc.progressAt(180.degrees))
        val measured = AngleArc(34.degrees, 10.degrees)
        assertTrue(measured.end in measured)
        assertEquals(1.0, assertNotNull(measured.progressAt(measured.end)), 1e-12)
        val reversed = AngleArc(10.degrees, (-20).degrees)
        assertEquals(.5, assertNotNull(reversed.progressAt(Angle.Zero)), 1e-12)
        assertFalse(180.degrees in AngleArc.positiveBetween(Angle.Zero, Angle.Zero))
        assertTrue(180.degrees in AngleArc.Full)
    }

    @Test
    fun angularProfilesPreservePointResponsesWhenReflected() {
        val point = AngleArc(30.degrees, Angle.Zero)
        val profile =
            AngularProfile(
                listOf(AngularResponse(AngleArc.Full, .75f), AngularResponse(point, 1f, 2f)),
            )
        assertEquals(1.0, profile.evaluate(30.degrees))
        assertEquals(1.0, profile.reflected(90.degrees).evaluate(150.degrees, .001.degrees))
        assertEquals(.75, profile.evaluate(Angle.Zero))
    }

    @Test
    fun subdivisionAndDistancesUsePlanarCoordinates() {
        assertEquals(Point(0.0, -2.0), pointOnCircle(Point.Zero, 2.0, 270.degrees))
        assertEquals(0.0, distanceSquaredBetweenSegments(0.0, 0.0, 2.0, 2.0, 0.0, 2.0, 2.0, 0.0))
        assertEquals(4.0, pointSegmentDistanceSquared(1.0, 2.0, 0.0, 0.0, 2.0, 0.0))
        val field =
            PolygonDistanceFieldBuilder()
                .apply {
                    line(0f, 0f, 2f, 0f)
                    line(2f, 0f, 2f, 2f)
                    line(2f, 2f, 0f, 2f)
                    line(0f, 2f, 0f, 0f)
                }
                .build(PolygonFillRule.NonZero)
        assertEquals(-1f, assertNotNull(field).distanceAt(1f, 1f))
        assertEquals(1f, field.distanceAt(3f, 1f))
    }

    @Test
    fun interpolationSpansExtremeRepresentableEndpoints() {
        val integers = Long.MIN_VALUE..Long.MAX_VALUE
        assertEquals(Long.MIN_VALUE, integers.interpolate(0u, UInt.MAX_VALUE))
        assertEquals(Long.MAX_VALUE, integers.interpolate(UInt.MAX_VALUE, UInt.MAX_VALUE))
        assertEquals(0L, integers.interpolate(1u, 2u))
        assertEquals(.5, integers.fractionOf(0L))
        val floatingPoint = -Double.MAX_VALUE..Double.MAX_VALUE
        assertEquals(0.0, floatingPoint.interpolate(.5))
        assertEquals(.5, floatingPoint.fractionOf(0.0))
        assertEquals(0.0, (3L..3L).fractionOf(4L))
        assertEquals(0.0, (3.0..3.0).fractionOf(4.0))
        assertTrue((3.0..3.0).fractionOf(Double.NaN).isNaN())
    }

    @Test
    fun bezierToleranceAndPrecisionAreSelectedAtEvaluation() {
        val curve = CubicBezier.unit(0.0, 1.0 / 3.0, 0.0, 2.0 / 3.0).asUnitCurve()
        assertEquals(1e-6, curve.transform(1e-18, parameterTolerance = 1e-15), 1e-15)
        assertEquals(1e-6f, curve.transform(1e-18f, parameterTolerance = 1e-10f), 1e-10f)
        assertEquals(1.0 / 3e-12, curve.slope(1e-18, parameterTolerance = 1e-15), 1e3)
        val control = 0.500000000000001
        assertEquals(
            control,
            CubicBezier.unit(0.0, control, 1.0, 1.0).asUnitCurve().bezier.control1.y,
        )
    }

    @Test
    fun matrixMultiplicationPreservesTheCallersPrecision() {
        val increment = 1.000000000000001
        val matrix = doubleArrayOf(increment, 2.0, 3.0, 0.0, 4.0, 5.0, 0.0, 6.0, 7.0)
        val vector = multiplyMatrix3x3(matrix, 1.0, 1.0, 1.0)
        assertEquals(listOf(increment, 12.0, 15.0), vector.toList())
        assertEquals(
            listOf(1f, 12f, 15f),
            multiplyMatrix3x3(FloatArray(9) { matrix[it].toFloat() }, 1f, 1f, 1f).toList(),
        )
        assertEquals(-increment, decodeExtendedSrgb(encodeExtendedSrgb(-increment)), 1e-15)
        assertEquals(0.5, smoothstep(0.5))
        assertEquals(1.5, smoothstepDerivative(0.5))
        assertEquals(increment - 1.0, roundedRectangleDistance(increment, 0.0, 1.0, 1.0, 0.0))
    }

    @Test
    fun geometryAndAngularProfilesPreserveDoubleInputs() {
        val x = 16_777_217.0
        val starts = mutableListOf<Double>()
        flattenCubic(x, 0.0, x + 1.0, 0.0, x + 2.0, 0.0, x + 3.0, 0.0, 0.0) { startX, _, _, _ ->
            starts += startX
        }
        assertEquals(listOf(x), starts)
        assertEquals(-0.5, circleDistanceField(x, 0.0, 1.0).distanceAt(x + 0.5, 0.0))
        val field =
            DoublePolygonDistanceFieldBuilder()
                .apply {
                    line(x, 0.0, x + 2.0, 0.0)
                    line(x + 2.0, 0.0, x + 2.0, 2.0)
                    line(x + 2.0, 2.0, x, 2.0)
                    line(x, 2.0, x, 0.0)
                }
                .build(PolygonFillRule.NonZero)
        assertEquals(-0.5, assertNotNull(field).distanceAt(x + 0.5, 1.0))

        val profile = AngularProfile(listOf(AngularResponse(AngleArc.Full, x, x + 2.0)))
        assertEquals(x + 1.0, profile.evaluate(Angle.HalfTurn))
    }

    @Test
    fun planarBezierAllowsLoopsAndCoordinatesOutsideTheUnitSquare() {
        val origin = Point(-2.0, 3.0)
        val curve = CubicBezier(origin, Point(6.0, 9.0), Point(-10.0, 9.0), origin)
        assertEquals(origin, curve.pointAt(0.0))
        assertEquals(origin, curve.pointAt(1.0))
        assertEquals(Point(-2.0, 7.5), curve.pointAt(0.5))
        assertEquals(Point(-12.0, 0.0), curve.derivativeAt(0.5))
        assertEquals(Point(24.0, 18.0), curve.derivativeAt(0.0))
        val large = Double.MAX_VALUE
        val extreme =
            CubicBezier(
                Point(-large, 0.0),
                Point(large, 0.0),
                Point(-large, 0.0),
                Point(large, 0.0),
            )
        assertEquals(Point.Zero, extreme.derivativeAt(0.5))
    }

    @Test
    fun bezierResponseKeepsTheOriginalGeometry() {
        val path = CubicBezier.unit(0.0, .5, 1.0, .5)
        val response = path.asUnitCurve()
        assertSame(path, response.bezier)
        val point = path.pointAt(.25)
        assertEquals(point.y, response.transform(point.x), 1e-12)
        assertEquals(path.asUnitCurve(), response)
        val chords = mutableListOf<Pair<Point, Point>>()
        path.flatten(.1) { start, end -> chords += start to end }
        assertEquals(path.start, chords.first().first)
        assertEquals(path.end, chords.last().second)
        val overshooting = CubicBezier.unit(.3, 2.0, .7, 2.0)
        assertTrue(overshooting.pointAt(.5).y > 1.0)
        assertFailsWith<IllegalArgumentException> { overshooting.asUnitCurve() }
    }

    @Test
    fun callerDefinedCurveCanEvaluateWithoutBezierCapabilities() {
        val custom = UnitCurve { input ->
            val x = input.coerceIn(0.0, 1.0)
            x * x
        }
        assertEquals(.0625, custom.transform(.25))
        assertEquals(.0625f, custom.transform(.25f))
        assertEquals(0.0, custom.transform(-1.0))
        assertEquals(.4375, custom.reversed().transform(.25))
        val profile = AngularProfile(listOf(AngularResponse(AngleArc.Full, 0.0, 1.0, custom)))
        assertEquals(.25, profile.evaluate(Angle.HalfTurn))
    }

    @Test
    fun unitBezierUsesTheResponseBoundsAndRetainsInteriorExtrema() {
        val curve = CubicBezier.unit(1.0 / 3.0, 1.2, 2.0 / 3.0, -0.2).asUnitCurve()
        assertEquals(0.5277350098112614, curve.maximumOn(0.3, 0.5), 1e-12)
        assertEquals(0.4722649901887386, curve.minimumOn(0.5, 0.7), 1e-12)
        assertTrue(curve.slope(0.5) < 0.0)
        assertTrue(curve.slope(0.5f) < 0f)
        assertEquals(curve.transform(.3), curve.maximumOn(0.2, 0.3), 1e-12)
        assertEquals(0.0, curve.minimumOn(-1.0, 2.0))
        assertEquals(1.0, curve.maximumOn(-1.0, 2.0))
        assertEquals(0.5, CubicBezier.unit(.8, .2, .2, .8).asUnitCurve().transform(0.5))
        assertFailsWith<IllegalArgumentException> {
            CubicBezier.unit(.5, 2.0, .5, 2.0).asUnitCurve()
        }
    }

    @Test
    fun unitBezierReflectionKeepsBoundsWhenAnEndpointControlRoundsToOne() {
        val curve = CubicBezier.unit(0.3, 1e-30, 0.7, -1e-15).asUnitCurve()
        val reversed = curve.reversed()
        for (index in 0..10) {
            val fraction = index / 10.0
            assertEquals(1.0 - curve.transform(1.0 - fraction), reversed.transform(fraction), 2e-12)
        }
    }

    @Test
    fun stationaryBezierProjectionUsesTheAnalyticInverseAndSlope() {
        val diagonal = CubicBezier.unit(1.0, 1.0, 0.0, 0.0).asUnitCurve()
        assertEquals(0.5, diagonal.transform(0.5))
        assertEquals(1.0, diagonal.slope(0.5))
        assertEquals(1f, diagonal.slope(0.5f))
        val vertical = CubicBezier.unit(1.0, 0.0, 0.0, 1.0).asUnitCurve()
        assertEquals(0.5, vertical.transform(0.5))
        assertEquals(0.5f, vertical.transform(0.5f))
        assertEquals(Double.POSITIVE_INFINITY, vertical.slope(0.5))
        assertEquals(Float.POSITIVE_INFINITY, vertical.slope(0.5f))
        assertEquals(
            Double.NEGATIVE_INFINITY,
            CubicBezier.unit(1.0, 1.2, 0.0, -.2).asUnitCurve().slope(0.5),
        )
        assertTrue(CubicBezier.unit(1.0, 1.25, 0.0, .25).asUnitCurve().slope(0.5).isNaN())
    }

    @Test
    fun signedDistancesRetainRepresentableResultsAtExtremeScales() {
        assertEquals(1e200, roundedRectangleDistance(1e200, 0.0, 1.0, 1.0, 0.0))
        for (unit in listOf(1e-200, 1e200)) {
            val polygon =
                DoublePolygonDistanceFieldBuilder().apply {
                    line(0.0, 0.0, 2 * unit, 0.0)
                    line(2 * unit, 0.0, 2 * unit, 2 * unit)
                    line(2 * unit, 2 * unit, 0.0, 2 * unit)
                    line(0.0, 2 * unit, 0.0, 0.0)
                }
            val field = assertNotNull(polygon.build(PolygonFillRule.NonZero))
            assertEquals(-unit, field.distanceAt(unit, unit))
            assertEquals(unit, field.distanceAt(3 * unit, unit), unit * 1e-14)
        }
        val profile = AngularProfile(emptyList(), defaultValue = 1e50)
        assertEquals(1e50, profile.evaluate(Angle.Zero))
        assertEquals(.75f, AngularProfile(emptyList(), .75f).evaluateFloat(Angle.Zero))
    }

    @Test
    fun curvesAndColorTransfersPreserveEndpointsAndExtendedValues() {
        val curve = CubicBezier.unit(.2f, .3f, .7f, .9f).asUnitCurve()
        assertEquals(0f, curve.transform(0f))
        assertEquals(1f, curve.transform(1f))
        assertEquals(1f - curve.transform(.75f), curve.reversed().transform(.25f), .0001f)
        assertEquals(.5f, smoothstep(.5f))
        assertEquals(1.5f, smoothstepDerivative(.5f))
        assertEquals(1.5f, curve.slope(0f), .00001f)
        assertEquals(
            Float.POSITIVE_INFINITY,
            CubicBezier.unit(0f, .5f, .5f, 1f).asUnitCurve().slope(0f),
        )
        assertEquals(-2f, roundedRectangleDistance(0f, 0f, 3f, 2f, 1f))
        assertEquals(1f, roundedRectangleDistance(4f, 0f, 3f, 2f, 1f))
        assertEquals(-2f, decodeExtendedSrgb(encodeExtendedSrgb(-2f)), .00001f)
    }
}
