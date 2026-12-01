# Sakura Schematic

A client-side schematic assistant for **Minecraft 1.20.1 Forge 47.x**.

The project targets Forge modpacks in general. GregTech Community Pack Modern is one optional test environment, not a dependency. No content mod is required. Embeddium is not required.

## Supported import formats

- Sponge `.schem`
- Classic MCEdit / WorldEdit `.schematic` (best-effort legacy numeric ID mapping)
- Litematica `.litematic` (initial multi-region reader)

Original palette identifiers are retained so that missing modded block IDs can be reported rather than silently discarded. A block whose mod is absent cannot be rendered as its original model and currently appears as air in the preview, but its identifier remains in the loaded data.

## Current test-build features

- In-game schematic library screen, reading files from the instance's `schematics` folder
- 3D preview using Minecraft's baked block models
- Rotation and anchor placement controls
- Asynchronous file loading to avoid blocking the client while a schematic is parsed

### Controls

| Key | Action |
|---|---|
| `O` | Open schematic library |
| `P` | Show / hide preview |
| `R` | Rotate preview by 90 degrees |
| `B` | Set the anchor to the face adjacent to the block currently targeted |

Copy schematic files into the `schematics` folder inside the Minecraft instance directory. The mod creates the folder the first time the library is opened. When a schematic is loaded, its initial anchor is placed three blocks in the direction the player is facing. Aim at a block face and press `B` to reposition it.

## Known limitations of this test build

- Preview blocks are currently rendered as normal full-bright block models, not as a transparent ghost.
- Large previews are limited to 25,000 rendered blocks per frame and a 128-block camera radius.
- No material checklist, layer panel, build comparison, or printer mode is implemented yet.
- Block entities, inventories, entities, and scheduled block ticks are not recreated by the preview.
- Classic `.schematic` metadata-dependent variants and modded numeric IDs are not fully mapped.
- Litematica import has passed compilation but still needs runtime validation against files produced by different Litematica versions.

This is an **experimental test build**, not the finished feature set. A successful CI build confirms compilation and packaging, not in-game rendering correctness or compatibility with every modpack.

## Build

GitHub Actions builds the project using Java 17 and ForgeGradle. Each successful build uploads a temporary JAR artifact to the corresponding Actions run.
