# Minecraft Mods

Cody's Minecraft mods. Each mod lives in its own folder with its own Gradle build.

| Folder | Mod | Loader / version | Status |
| --- | --- | --- | --- |
| [`EasyToolsExpanded/`](EasyToolsExpanded/) | Easy Tools Expanded (ETE) — a simpler Tinkers' Construct / Silent Gear alternative | NeoForge 26.1.2 | Milestone 7: data-driven materials |
<<<<<<< HEAD
| [`EasyStorageExpanded/`](EasyStorageExpanded/) | Easy Storage Expanded (ESE) — one terminal and one crystal for all of your storage, a simpler Applied Energistics 2 alternative | NeoForge 26.1.2 | First version |
=======
| [`EasyEnergyExpanded/`](EasyEnergyExpanded/) | Easy Energy Expanded: grow a star for power, and keep it in giant crystals | NeoForge 26.1.2 | First playable version |
>>>>>>> origin/claude/project-thread-amde8r

## Building a mod

Each mod builds independently. From inside its folder:

```sh
./gradlew build        # jar lands in build/libs/
./gradlew runClient    # launches Minecraft with the mod loaded
```

Requires JDK 25. The first build downloads Minecraft and NeoForge, so it takes a few minutes.

## Adding another mod

Create a new top-level folder for it, start it from the matching NeoForge MDK, and add a workflow in
`.github/workflows/` that runs in that folder (copy `build-easytoolsexpanded.yml`).
