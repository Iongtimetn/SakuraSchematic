package com.sakura.schematic.format;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.io.IOException;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/** Format dispatcher for Sponge, classic legacy, and Litematica schematic files. */
public final class SchematicLoader {
    private SchematicLoader() {}

    public static SchematicData load(Path path) throws IOException {
        String name = path.getFileName().toString().toLowerCase(Locale.ROOT);
        if (name.endsWith(".schematic")) return LegacySchematicLoader.load(path);
        if (name.endsWith(".litematic")) return LitematicLoader.load(path);
        if (!name.endsWith(".schem"))
            throw new IOException("Unsupported schematic extension: " + name + " (supported: .schem, .schematic, .litematic)");
        CompoundTag root = NbtIo.readCompressed(path.toFile());
        CompoundTag schematic = root.contains("Schematic", Tag.TAG_COMPOUND)
                ? root.getCompound("Schematic") : root;
        int width = schematic.getShort("Width") & 0xffff;
        int height = schematic.getShort("Height") & 0xffff;
        int length = schematic.getShort("Length") & 0xffff;
        int volume = checkedVolume(width, height, length);
        if (!schematic.contains("Palette", Tag.TAG_COMPOUND))
            throw new IOException("Sponge schematic is missing its Palette compound");
        if (!schematic.contains("BlockData", Tag.TAG_BYTE_ARRAY))
            throw new IOException("Sponge schematic is missing BlockData");

        CompoundTag paletteTag = schematic.getCompound("Palette");
        Map<Integer, String> palette = new HashMap<>();
        for (String state : paletteTag.getAllKeys()) {
            int index = paletteTag.getInt(state);
            if (index < 0 || palette.put(index, state) != null)
                throw new IOException("Sponge palette contains an invalid or duplicate index");
        }

        int[] indices = readVarInts(schematic.getByteArray("BlockData"), volume);
        BlockState[] states = new BlockState[volume];
        String[] rawStates = new String[volume];
        for (int i = 0; i < volume; i++) {
            String raw = palette.get(indices[i]);
            if (raw == null) throw new IOException("BlockData references missing palette index " + indices[i]);
            rawStates[i] = raw;
            states[i] = SchematicData.state(raw);
        }
        return new SchematicData(width, height, length, states, rawStates);
    }

    private static int checkedVolume(int width, int height, int length) throws IOException {
        long volume = (long) width * height * length;
        if (width < 1 || height < 1 || length < 1 || volume > 2_000_000)
            throw new IOException("Schematic dimensions are invalid or exceed the 2,000,000 block safety limit");
        return (int) volume;
    }

    private static int[] readVarInts(byte[] bytes, int expected) throws IOException {
        int[] values = new int[expected];
        int cursor = 0;
        for (int i = 0; i < expected; i++) {
            int value = 0;
            int shift = 0;
            boolean complete = false;
            while (shift <= 28) {
                if (cursor >= bytes.length) throw new IOException("Sponge BlockData is truncated");
                int next = bytes[cursor++] & 0xff;
                value |= (next & 0x7f) << shift;
                if ((next & 0x80) == 0) {
                    complete = true;
                    break;
                }
                shift += 7;
            }
            if (!complete || value < 0) throw new IOException("Sponge BlockData contains an invalid VarInt");
            values[i] = value;
        }
        if (cursor != bytes.length) throw new IOException("Sponge BlockData contains trailing bytes");
        return values;
    }
}
