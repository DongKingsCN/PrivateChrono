# Third-party notices

## PrismalAGSL (liquid-glass renderer core)

- Upstream: <https://github.com/styropyr0/PrismalAGSL>
- Version inspected: v1.0.9
- License: MIT (see [`licenses/PrismalAGSL-MIT.txt`](licenses/PrismalAGSL-MIT.txt))

The upstream JitPack release requires Kotlin 2.4.20, Jetpack Compose 1.11,
AGP 9.3.1 and compileSdk 37. To avoid replacing the whole v1.0 toolchain, only
the required Android renderer core was integrated into
`app/src/main/java/com/styropyr0/prismal/` under the same MIT license. The
unused built-in menus, selectors, sliders, text magnifier, and haptics were
not copied. The Kotlin 2.2 context-parameter helper was rewritten as an
explicit node parameter so it compiles on Kotlin 2.0.21; the AGSL shader
registry is generated from the upstream `.agsl` files. The public rendering
API and AGSL shaders are otherwise unchanged.

## Material Icons

- Source: Google Material Icons
- License: Apache License 2.0 (see [`licenses/Apache-2.0.txt`](licenses/Apache-2.0.txt))

Small local vector drawables replace the Material Icons libraries so no icon
library has to be packaged in the APK.

## GitHub mark

- Source: Simple Icons (`github.svg`)
- License: CC0 1.0 Universal; the GitHub name and mark are trademarks of
  GitHub, Inc.

The GitHub mark is used only as a link icon in Settings to identify the
PrismalAGSL and application repositories.
