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

The repository contains the Forge 1.20.1 project scaffold, immutable schematic data model, validated Sponge `.schem` reader, a best-effort classic `.schematic` reader, and an initial Litematica `.litematic` reader with multi-region merging and packed palette decoding. Original palette identifiers are retained. Readers enforce dimension and array safety limits.

The classic numeric-ID reader currently maps a conservative subset of common vanilla blocks. Legacy metadata-dependent variants and modded numeric IDs are retained as unresolved/annotated entries rather than guessed. Litematica import is an initial implementation and still needs validation against files produced by multiple Litematica versions and region configurations.

This is an early development build, **not a finished playable mod**. In-game file selection, preview rendering, build comparison UI, and printer modes remain in development.

## Build

GitHub Actions builds the project with Java 17 and ForgeGradle. Downloadable artifacts will be published only after the source tree passes CI checks.
