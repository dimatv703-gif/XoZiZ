# zizaClient

Minecraft client mod for Fabric.

## Target platform from the prepared source archive

- Minecraft: `26.2`
- Fabric Loader: `0.19.3`
- Fabric API: `0.157.0+26.2`
- Fabric Language Kotlin: `1.13.6+kotlin.2.2.20`
- Fabric Loom: `1.17-SNAPSHOT`
- Java toolchain: `27`
- Project version: `0.1.3`

## Repository status

- Repository scaffolding and project documentation are committed.
- The prepared source archive has **not** been imported.
- No build has been verified and no release JAR is published.
- The archive's upstream metadata declares `All-Rights-Reserved`; obtain redistribution permission before committing its source, assets, bundled libraries, or binaries.

See [NOTICE.md](NOTICE.md), [SOURCE_IMPORT.md](SOURCE_IMPORT.md), and [SECURITY_REVIEW.md](SECURITY_REVIEW.md).

## Import the prepared source archive

After downloading the prepared `zizaClient-source.zip`, run this from a local clone of this repository:

```bash
python3 scripts/import-source.py /path/to/zizaClient-source.zip
git status --short
git add -A
git commit -m "Import authorized zizaClient source"
git push origin main
```

The GitHub Actions build workflow runs automatically after the root Gradle project is imported.

Source import automation is configured in GitHub Actions. Upload the authorized source ZIP to the repository root to trigger import and build.

Cloud import retry: ZIP directory entries are now normalized across Windows and Unix formats.

Import workflow updated to infer Windows ZIP directories from child paths.

CI now uses Gradle 9.8.2, which supports running on Java 27.
