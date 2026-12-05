# AGENTS.md

Guidance for agents working on `ltmath`. Read [the development guide](docs/development.md) for
build, test and publication contracts.

## Project

`ltmath` publishes the Kotlin Multiplatform library `top.ltfan.math:math`. The `math` module provides
APIs for angles, curves, planar geometry, color math, and numeric interpolation. It compiles for JVM,
Apple, Linux, Android Native, MinGW, JavaScript, and WebAssembly targets.

The root project owns cross-module verification and publication entry points. The module build owns
target declarations, the JVM toolchain and publication metadata. Dependency versions belong in
`gradle/libs.versions.toml`, and the publication version belongs in `gradle.properties`.

## Rules

- Keep `explicitApi()` enabled and declare explicit visibilities and return types on public API.
- Add dependency versions to the catalog instead of declaring versions inline in build scripts.
- Use the root verification and publication entry points documented in `docs/development.md`.
- Use conventional commits with a scope; keep a fix separate from its regression test.
- Write comments and KDoc in English and describe current behavior, not change history.
- Reproduce claims about the compiler, library or platform with a minimal probe outside the
  repository. Never modify tracked sources from a probe.
- Run `./gradlew :verify :verifyTargets :verifyApple` on macOS before completing shared build
  changes. CI verifies Ubuntu and Windows execution.
- Keep `kotlin-js-store/yarn.lock` synchronized after changing web dependencies.

## Publication

Release drafts use generated GitHub release notes and remain editable until the owner publishes
them. A published release must match the version in `gradle.properties`, identify the checked-out
commit and have a successful push Test CI run. GitHub Packages attempts independent uploads; any
failure blocks Maven Central.
