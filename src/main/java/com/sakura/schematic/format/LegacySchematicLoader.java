package com.sakura.schematic.format;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.block.state.BlockState;

import java.io.IOException;
import java.nio.file.Path;
import java.util.Map;

/** Best-effort reader for classic MCEdit/WorldEdit .schematic files. */
final class LegacySchematicLoader {
    private static final Map<Integer, String> VANILLA_IDS = Map.ofEntries(
        Map.entry(1,"minecraft:stone"), Map.entry(2,"minecraft:grass_block"),
        Map.entry(3,"minecraft:dirt"), Map.entry(4,"minecraft:cobblestone"),
        Map.entry(5,"minecraft:oak_planks"), Map.entry(7,"minecraft:bedrock"),
        Map.entry(12,"minecraft:sand"), Map.entry(13,"minecraft:gravel"),
        Map.entry(14,"minecraft:gold_ore"), Map.entry(15,"minecraft:iron_ore"),
        Map.entry(16,"minecraft:coal_ore"), Map.entry(17,"minecraft:oak_log"),
        Map.entry(18,"minecraft:oak_leaves"), Map.entry(20,"minecraft:glass"),
        Map.entry(21,"minecraft:lapis_ore"), Map.entry(24,"minecraft:sandstone"),
        Map.entry(35,"minecraft:white_wool"), Map.entry(41,"minecraft:gold_block"),
        Map.entry(42,"minecraft:iron_block"), Map.entry(45,"minecraft:bricks"),
        Map.entry(46,"minecraft:tnt"), Map.entry(47,"minecraft:bookshelf"),
        Map.entry(49,"minecraft:obsidian"), Map.entry(50,"minecraft:torch"),
        Map.entry(54,"minecraft:chest"), Map.entry(56,"minecraft:diamond_ore"),
        Map.entry(57,"minecraft:diamond_block"), Map.entry(58,"minecraft:crafting_table"),
        Map.entry(61,"minecraft:furnace"), Map.entry(73,"minecraft:redstone_ore"),
        Map.entry(78,"minecraft:snow"), Map.entry(79,"minecraft:ice"),
        Map.entry(80,"minecraft:snow_block"), Map.entry(82,"minecraft:clay"),
        Map.entry(85,"minecraft:oak_fence"), Map.entry(89,"minecraft:glowstone"),
        Map.entry(98,"minecraft:stone_bricks"), Map.entry(102,"minecraft:glass_pane"),
        Map.entry(103,"minecraft:melon"), Map.entry(112,"minecraft:nether_bricks"),
        Map.entry(121,"minecraft:end_stone"), Map.entry(129,"minecraft:emerald_ore"),
        Map.entry(133,"minecraft:emerald_block"), Map.entry(152,"minecraft:redstone_block"),
        Map.entry(153,"minecraft:nether_quartz_ore"), Map.entry(155,"minecraft:quartz_block")
    );

    private LegacySchematicLoader() {}

    static SchematicData load(Path path) throws IOException {
        CompoundTag root = NbtIo.readCompressed(path.toFile());
        int width = root.getShort("Width") & 0xffff;
        int height = root.getShort("Height") & 0xffff;
        int length = root.getShort("Length") & 0xffff;
        long volumeLong = (long) width * height * length;
        if (width < 1 || height < 1 || length < 1 || volumeLong > 2_000_000)
            throw new IOException("Legacy schematic dimensions are invalid or exceed the 2,000,000 block safety limit");
        int volume = (int) volumeLong;
        if (!root.contains("Blocks", Tag.TAG_BYTE_ARRAY) || !root.contains("Data", Tag.TAG_BYTE_ARRAY))
            throw new IOException("Legacy schematic is missing Blocks or Data arrays");
        byte[] blocks = root.getByteArray("Blocks");
        byte[] data = root.getByteArray("Data");
        if (blocks.length != volume || data.length != volume)
            throw new IOException("Legacy Blocks/Data array length does not match schematic dimensions");
        byte[] add = root.contains("AddBlocks", Tag.TAG_BYTE_ARRAY) ? root.getByteArray("AddBlocks") : new byte[0];
        if (add.length != 0 && add.length < (volume + 1) / 2)
            throw new IOException("Legacy AddBlocks array is truncated");

        BlockState[] states = new BlockState[volume];
        String[] rawStates = new String[volume];
        for (int i = 0; i < volume; i++) {
            int id = blocks[i] & 0xff;
            if (add.length > 0) {
                int packed = add[i >> 1] & 0xff;
                int high = (i & 1) == 0 ? packed & 0x0f : (packed >> 4) & 0x0f;
                id |= high << 8;
            }
            int metadata = data[i] & 0x0f;
            String name = VANILLA_IDS.get(id);
            // Metadata is retained in the raw identifier until orientation/state mappings are added.
            rawStates[i] = name == null
                ? "legacy:block_id_" + id + "[legacy_data=" + metadata + "]"
                : name + (metadata == 0 ? "" : "[legacy_data=" + metadata + "]");
            states[i] = name == null ? SchematicData.state(rawStates[i]) : SchematicData.state(name);
        }
        return new SchematicData(width, height, length, states, rawStates);
    }
}
