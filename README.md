# ltmath

![Maven Central Version](https://img.shields.io/maven-central/v/top.ltfan.math/math)

A Kotlin Multiplatform library for mathematical operations and utilities.

## Getting Started

To use `ltmath` in your Kotlin Multiplatform project, add the following dependency to your `build.gradle.kts` file:

```kotlin
dependencies {
    implementation("top.ltfan.math:math:<version>")
}
```

Or if you are using Gradle Version Catalogs, add the following to your `gradle/libs.versions.toml`:

```toml
[versions]
ltmath = "<version>"

[libraries]
ltmath = { module = "top.ltfan.math:math", version.ref = "ltmath" }
```

Make sure your `settings.gradle.kts` includes the repository:

```kotlin
dependencyResolutionManagement {
    repositories {
        mavenCentral()
    }
}
```

## Features

### Angles and circular responses

`Angle` is a finite angular measurement backed by double-precision radians. Its
arithmetic retains complete turns. `normalized()` maps an angle to a direction
in the half-open interval from zero to one turn.

```kotlin
val rotation = 450.degrees
val direction = rotation.normalized()
val arc = AngleArc.positiveBetween(350.degrees, 10.degrees)
val halfway = arc.progressAt(Angle.Zero)

val profile = AngularProfile(
    listOf(AngularResponse(arc, from = 0f, to = 1f, curve = UnitCurve.Linear)),
)
val response = profile.evaluate(Angle.Zero)
```

Use a signed sweep to represent clockwise or counterclockwise traversal in your
coordinate convention. Equal endpoints in `positiveBetween` form a point. Use
`AngleArc.Full` or an explicit full-turn sweep for a complete circle.

### Curves and planar geometry

`CubicBezier` models a planar curve with arbitrary finite control points. Evaluate
its position or derivative by parameter, or emit line segments with `flatten`.
For a response in the unit interval, call `asUnitCurve()` on the geometry. The
response evaluates y at the requested x and retains the original control points.

```kotlin
val geometry = CubicBezier.unit(0.2, 0.1, 0.8, 0.9)
val response = geometry.asUnitCurve()
val value = response.transform(0.35)

val quadratic = UnitCurve { x -> x.coerceIn(0.0, 1.0).let { it * it } }
```

`UnitCurve` accepts caller-defined responses and exposes `Float` and `Double`
evaluation. Built-in Bézier responses also expose slopes, local extrema and an
optional tolerance for the inversion bracket.

`smoothstep` supplies the cubic Hermite transition. Planar operations include
point interpolation, overflow-safe range interpolation, circular evaluation, segment distances,
cubic and conic subdivision, and signed distance fields for circles and
polygon boundaries. Color math includes extended-sRGB transfer functions and
column-major 3×3 matrix-vector multiplication. Range interpolation supports
full-width signed integer domains and finite floating-point endpoints.

## Platforms

- JVM (including Android)
- macOS (arm64)
- iOS (SimulatorArm64, X64, Arm64)
- Linux (x64, arm64)
- watchOS (SimulatorArm64, Arm32, Arm64, DeviceArm64)
- tvOS (SimulatorArm64, Arm64)
- Android Native (X64, X86, Arm64, Arm32)
- Windows (mingwX64)
- JavaScript (Browser, Node.js)
- WebAssembly (Browser, Node.js, D8)

For more details, see the [Kotlin Multiplatform documentation](https://kotlinlang.org/docs/multiplatform.html).

For Kotlin/Native support, see
the [Kotlin/Native documentation](https://kotlinlang.org/docs/native-target-support.html).

## Contributing

We welcome contributions! Please submit issues or pull requests for any bugs, features, or improvements.

## License

This project is licensed under the MIT License. See the [LICENSE](LICENSE) file for details.
