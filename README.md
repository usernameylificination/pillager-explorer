# Pillager Explorer

Fabric mod source project for Minecraft 26.4.

## Features
- 7% deterministic camp-generation chance in ordinary Overworld chunks.
- 18% camp-generation chance in chunks detected near village points of interest (sampled within roughly 64 blocks of the chunk center). This replaces the normal 7% chance; it is not added to it.
- Surface-only abandoned dark-oak explorer shelter with a randomized supply chest.
- Zombies add Illagers as valid attack targets.
- Vindicators have a 25% chance to spawn with a special weapon; the weapon is randomly an iron sword or diamond axe.

## Build
This project targets Java 25, Minecraft 26.4, Fabric Loader 0.20.1, and Fabric API 0.169.3+26.4.

1. Install a Java 25 JDK.
2. Use Gradle 9.8 or newer and run `gradle build` from this folder, or open the folder in IntelliJ IDEA with Gradle support.
3. The mod JAR should appear in `build/libs/`.

## Testing note
This source update has not yet been compiled or tested against the Minecraft 26.4 toolchain. API compatibility must be confirmed by building with Java 25 and the declared Fabric dependencies.

## Build on GitHub (when Java 25 is not installed locally)

This project includes a GitHub Actions workflow at `.github/workflows/build.yml`.
Upload the contents of this project to a GitHub repository, then open **Actions** and run **Build Pillager Explorer** (or push a commit). If the build succeeds, download the `pillager-explorer-jar` artifact from that workflow run. The artifact contains the compiled mod JAR.
