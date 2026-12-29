# Source import and release checklist

The local prepared archive contains approximately 1,019 ZIP entries and about 5.9 MB compressed. It has not been imported into this repository or built successfully.

## Before importing

- Obtain explicit permission to redistribute the upstream CatLean-derived source, assets, and bundled libraries. The supplied metadata says `All-Rights-Reserved`.
- Confirm the permitted scope (public source, binaries, modifications, and attribution requirements).
- Keep secrets, personal tokens, and unrelated files out of the repository.

## Build configuration observed in the archive

- Minecraft `26.2`
- Fabric Loader `0.19.3`
- Fabric API `0.157.0+26.2`
- Fabric Language Kotlin `1.13.6+kotlin.2.2.20`
- Fabric Loom `1.17-SNAPSHOT`
- Java toolchain `27` (compiler release configured as `25`)
- Gradle project version `0.1.3`

The archive includes `build.gradle`, `settings.gradle`, `gradle.properties`, `src/main/resources/fabric.mod.json`, and a bundled library JAR. It does not include a Gradle wrapper. The build has not been verified; do not describe a JAR as working until a clean build succeeds.

## Import after permission is confirmed

From a trusted local checkout, inspect the archive and its bundled binaries, then copy the authorized project files into the repository root. Review `git status`, scan for credentials, and commit the source. Run a clean Gradle build with a compatible JDK and record the exact command and result. Publish a release only after the build and in-game client launch are verified.
