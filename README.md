# Villager Trade Sequence Controller (proof of concept)

Targets Minecraft Java 26.3 with Fabric. This proof of concept exposes a server command rather than a GUI. It supports the 13 vanilla trading villager professions; nitwit and unemployed villagers have no trade sets.

## Build on Windows

1. Install a JDK 25. A JRE alone cannot compile the mod. [Eclipse Temurin JDK 25 downloads](https://adoptium.net/temurin/releases/?version=25&os=windows&arch=x64&package=jdk) is one option.
2. Install Gradle 9.6.1 or newer and make sure `gradle` is on PATH. Fabric's 26.3 release guidance used Loom 1.17 and Gradle 9.6.0; this project is pinned to the published Loom 1.17.21 release.
3. Double-click `Build-Mod.bat` in this folder. It checks for `javac` and Gradle, then runs `gradle build`. It also checks `C:\gradle-9.9.3\bin\gradle.bat` if Gradle is not on PATH.
4. If it succeeds, the mod file will be under `build\libs`.
5. Copy `villager-trade-sequence-controller-0.2.0.jar` to the Modrinth profile's `mods` folder and make sure Fabric API for Minecraft 26.3 is installed in that profile.
6. Launch the Fabric 26.3 profile, enter a backed-up test world, stand within 16 blocks of a villager of the profession you want, and run `/seq advance <profession> <level> <steps>`.

## Use

Build with JDK 25 and Gradle 9.6 or newer, then put the resulting JAR in the Fabric profile's `mods` folder. In a single-player world, stand within 16 blocks of a villager of the selected profession and run:

```text
/seq advance <profession> <level> <steps>
```

Example: `/seq advance librarian 2 4` replays the librarian Apprentice trade-set generator four times. Tab completion lists supported professions. `steps` means complete trade-generation results, not raw RNG transitions. The command puts generated offers into temporary collections which are immediately discarded; it does not add a villager or edit any existing villager's offers. Vanilla's random-sequence wrapper marks the saved sequence data dirty as the generator consumes it. Save the world normally after using the command.

