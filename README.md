# Sakura Schematic

Universal schematic tool for Minecraft **1.20.1 / Forge**.

The goal is a standalone Forge mod that does not require GregTech, Create, Mekanism, or any other content mod. Embeddium support is optional; the mod must also work without it.

## Planned features

- Import `.schem`, legacy `.schematic`, and `.litematic`.
- Preserve unknown modded block identifiers and properties instead of silently converting them to air.
- Full block-model ghost preview, placement, rotation, and layers.
- Build comparison and material list.
- Printer modes: Assist and Auto, using normal client interactions and respecting game/server restrictions.

## Project status

This repository is being initialized. It is not a release and does not yet provide a usable JAR. A successful CI build will be necessary but not sufficient for declaring the mod tested in-game.

## Target

- Minecraft 1.20.1
- Minecraft Forge 47.x
- Java 17
- Embeddium compatibility as an optional renderer integration
