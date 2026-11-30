# Sakura Schematic

A universal client-side schematic assistant for **Minecraft 1.20.1 Forge**.

The project is being developed for modpacks in general. GregTech Community Pack Modern is one optional test environment, not a dependency. No content mod is required.

## Planned capabilities

- Sponge `.schem`, legacy `.schematic`, and Litematica `.litematic` import
- 3D block-model ghost preview, placement, rotation, and layer controls
- Material list and build comparison (correct / missing / wrong)
- Assist and Auto printer modes using normal client interactions and server rules
- Preservation and clear reporting of unknown modded palette entries

## Current development stage

The repository contains the Forge 1.20.1 project scaffold, mod entry point, immutable schematic data model, and a strict Sponge `.schem` NBT reader. Original palette state strings are retained in the data model, and malformed dimensions, truncated VarInts, invalid palette indices, and oversized schematics are rejected.

The current reader supports Sponge `.schem` only and explicitly rejects other extensions. This is an early development build, **not a finished playable mod**. In-game file selection, preview rendering, legacy and Litematica readers, build comparison UI, and printer modes remain in development.

## Build

GitHub Actions builds the project with Java 17 and ForgeGradle. Downloadable artifacts will be published only after the source tree passes CI checks.
