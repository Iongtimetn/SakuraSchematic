# Sakura Schematic

A client-side schematic assistant for **Minecraft 1.20.1 Forge 47.x**.

The project targets Forge modpacks in general. GregTech Community Pack Modern is one optional test environment, not a dependency. Embeddium is supported as an optional renderer, but the mod must remain usable without it.

## Supported import formats

- Sponge `.schem`
- Classic MCEdit / WorldEdit `.schematic` (best-effort legacy numeric ID mapping)
- Litematica `.litematic` (initial multi-region reader)

Original palette identifiers are retained so missing modded block IDs can be reported rather than silently discarded. A block whose mod is absent cannot be rendered as its original model.

## Current experimental features

- In-game schematic library screen using the instance's `schematics` folder
- Translucent 3D preview using Minecraft's baked block models
- Status tint on the selected Y layer: green = correct, amber = missing, red = wrong block/state
- HUD counters for correct, missing, wrong, and unloaded positions on the selected layer
- Y-layer navigation
- Rotation and anchor placement controls
- Middle-click selection of an existing matching block from the player's inventory
- Asynchronous file loading

### Controls

| Key / input | Action |
|---|---|
| `O` | Open schematic library |
| `P` | Show / hide preview |
| `R` | Rotate preview by 90 degrees |
| `B` | Set the anchor to the face adjacent to the targeted block |
| `Page Up` / `Page Down` | Select next / previous Y layer |
| Middle mouse | Select an existing matching block from inventory |

Copy schematic files into the `schematics` folder inside the Minecraft instance directory. The mod creates the folder when the library is opened. When a schematic is loaded, its initial anchor is placed three blocks in the direction the player is facing.

## Important limitations

- Build comparison currently covers the selected Y layer only. Unloaded chunks are reported separately and are not force-loaded.
- Translucent model rendering redirects baked quads through a translucent pass; complex modded custom render layers may look different.
- Large previews are limited to 25,000 rendered blocks per frame and a 128-block camera radius.
- Middle-click only selects block items already present in the player's inventory; it does not create items.
- Block entities, inventories, entities, and scheduled block ticks are not recreated by the preview.
- Classic `.schematic` metadata-dependent variants and modded numeric IDs are not fully mapped.
- Litematica import still needs runtime validation against files produced by different Litematica versions.

This is an **experimental test build**, not the finished feature set. A successful CI build confirms compilation and packaging, not in-game rendering correctness or compatibility with every modpack.

## Build

GitHub Actions builds the project using Java 17 and ForgeGradle. Each successful build uploads a temporary JAR artifact to the corresponding Actions run.


## Sculpting brush (0.3.0)

The experimental creative-mode sculpting sword is included in the Tools & Utilities creative tab.

- Right-click while holding the sword to open settings.
- Left-click a block face to apply the selected brush just beyond that face.
- Brush modes: Fill, Smooth, Flatten.
- Shapes: Sphere and Cube (Flatten uses a horizontal square footprint).
- Radius: 1–32 blocks.
- Strength: 1–100%.
- Select material slot 1 or 2, then click a block item in the inventory grid shown in the settings screen.
- Material blend slider controls the percentage of material 1; material 2 gets the remainder. If material 2 is not selected, material 1 is used exclusively.
- `/sakura undo` restores the previous brush operation. Up to 10 operations per player are retained in server memory; history is cleared when the server restarts. Operations affecting more than 100,000 blocks are not recorded for undo.

Brush operations are server-authoritative and require Creative mode. Block entities are skipped by Fill and Flatten. Smooth skips positions containing block entities. The feature is experimental: make a world backup before large edits. Undo is not a substitute for a backup.

## Install a CI build

Use the JAR attached to a successful **Build Sakura Schematic** GitHub Actions run for the `feature/sculpting-brushes` branch. Put the JAR in the instance's `mods` folder. Requires Minecraft 1.20.1, Forge 47.x, and Java 17. The CI build artifact is temporary; download it from the Actions run before it expires.
