# AETHER VISUALS 1.2.0

Client-side Minecraft visual effects mod for **Minecraft Java 1.21.1**, Fabric Loader, Java 21.

## Features

- Movement trail particles.
- Target Aura: rotating particles around nearby visible living entities.
- 3D Target Render: sampled top/bottom rings and animated vertical accents around nearby entities. This is a particle-rendered marker, not an entity outline or wallhack.
- Hit Particles: local client-side particle bursts when nearby living entities enter their hurt animation.
- Jump Circle: particle ring on landing.
- China Hat: decorative particle brim above the local player's head.
- Orbiting Stars: subtle particles orbiting the local player.
- Damage Tint: brief translucent screen tint while the local player is hurt.
- Minimal HUD with active-effect list and FPS.
- Right Shift configuration screen; settings are persisted in `config/aether-visuals.properties`.
- Violet and Mint themes; particle density levels 1-4.

All effects use Minecraft's built-in particle and HUD rendering paths. No custom GLSL shader pipeline is included in this release. The target marker is cosmetic and does not change hitboxes, targeting, visibility, or server state.

## Build

Requirements: JDK 21 and Gradle 8.10.2 or compatible Gradle 8.x.

```bash
gradle build
```

The mod jar is produced in `build/libs/`.

## Install

1. Install Fabric Loader for Minecraft 1.21.1.
2. Install a matching Fabric API release.
3. Put `aether-visuals-1.2.0.jar` in `.minecraft/mods`.
4. Launch the Fabric 1.21.1 profile and press **Right Shift** to open settings.

## Compatibility

This project targets Minecraft 1.21.1 specifically (Yarn 1.21.1+build.3). It is not a universal 1.21.x build; Minecraft 1.21.2+ may require updated mappings/API and a rebuild.

## Automatyczne budowanie pliku JAR przez GitHub Actions

Projekt zawiera workflow `.github/workflows/build.yml`. Po wrzuceniu projektu na GitHub:

1. Otwórz repozytorium i przejdź do zakładki **Actions**.
2. Wybierz **Build AETHER VISUALS**.
3. Kliknij **Run workflow** i ponownie **Run workflow**.
4. Poczekaj na zakończenie zadania ze statusem zielonego znaku.
5. Na dole strony uruchomienia, w sekcji **Artifacts**, pobierz `aether-visuals-fabric-1.21.1`.
6. Rozpakuj pobrane archiwum. Plik `aether-visuals-1.2.0.jar` skopiuj do folderu `.minecraft/mods`.

Workflow kompiluje projekt na GitHub-hosted runnerze z Java 21 i Gradle 8.10.2. Zielony status potwierdza kompilację; po pierwszym uruchomieniu sprawdź moda w osobnym profilu Minecraft 1.21.1 z Fabric API.
