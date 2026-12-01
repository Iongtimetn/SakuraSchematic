package com.sakura.schematic.format;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Reader for Litematica .litematic files, including multiple named regions. */
final class LitematicLoader {
    private static final int MAX_VOLUME = 2_000_000;

    private LitematicLoader() {}

    static SchematicData load(Path path) throws IOException {
        CompoundTag root = NbtIo.readCompressed(path.toFile());
        if (!root.contains("Regions", Tag.TAG_COMPOUND))
            throw new IOException("Litematic file is missing its Regions compound");
        CompoundTag regions = root.getCompound("Regions");
        if (regions.isEmpty()) throw new IOException("Litematic file contains no regions");

        List<Region> parsed = new ArrayList<>();
        int minX = Integer.MAX_VALUE, minY = Integer.MAX_VALUE, minZ = Integer.MAX_VALUE;
        int maxX = Integer.MIN_VALUE, maxY = Integer.MIN_VALUE, maxZ = Integer.MIN_VALUE;

        for (String name : regions.getAllKeys()) {
            if (!regions.contains(name, Tag.TAG_COMPOUND)) continue;
            CompoundTag tag = regions.getCompound(name);
            int[] position = readVector(tag, "Position", name);
            int[] size = readVector(tag, "Size", name);
            if (size[0] == Integer.MIN_VALUE || size[1] == Integer.MIN_VALUE || size[2] == Integer.MIN_VALUE)
                throw new IOException("Litematic region '" + name + "' has dimensions outside the supported range");

            int sx = Math.abs(size[0]), sy = Math.abs(size[1]), sz = Math.abs(size[2]);
            long volumeLong = (long) sx * sy * sz;
            if (sx < 1 || sy < 1 || sz < 1 || volumeLong > MAX_VOLUME)
                throw new IOException("Litematic region '" + name + "' has invalid dimensions");
            long endX = (long) position[0] + (size[0] < 0 ? -(long)(sx - 1) : sx - 1);
            long endY = (long) position[1] + (size[1] < 0 ? -(long)(sy - 1) : sy - 1);
            long endZ = (long) position[2] + (size[2] < 0 ? -(long)(sz - 1) : sz - 1);
            if (endX < Integer.MIN_VALUE || endX > Integer.MAX_VALUE ||
                endY < Integer.MIN_VALUE || endY > Integer.MAX_VALUE ||
                endZ < Integer.MIN_VALUE || endZ > Integer.MAX_VALUE)
                throw new IOException("Litematic region coordinates overflow");

            Region region = readRegion(name, tag, position, size, sx, sy, sz);
            parsed.add(region);
            minX = Math.min(minX, Math.min(position[0], (int) endX));
            minY = Math.min(minY, Math.min(position[1], (int) endY));
            minZ = Math.min(minZ, Math.min(position[2], (int) endZ));
            maxX = Math.max(maxX, Math.max(position[0], (int) endX));
            maxY = Math.max(maxY, Math.max(position[1], (int) endY));
            maxZ = Math.max(maxZ, Math.max(position[2], (int) endZ));
        }
        if (parsed.isEmpty()) throw new IOException("Litematic file contains no readable regions");

        long widthLong = (long) maxX - minX + 1;
        long heightLong = (long) maxY - minY + 1;
        long lengthLong = (long) maxZ - minZ + 1;
        if (widthLong < 1 || heightLong < 1 || lengthLong < 1 ||
            widthLong > MAX_VOLUME || heightLong > MAX_VOLUME || lengthLong > MAX_VOLUME)
            throw new IOException("Combined Litematic region bounds exceed the 2,000,000 block safety limit");
        long total = widthLong * heightLong * lengthLong;
        if (total > MAX_VOLUME)
            throw new IOException("Combined Litematic region bounds exceed the 2,000,000 block safety limit");

        int width = (int) widthLong, height = (int) heightLong, length = (int) lengthLong;
        BlockState[] states = new BlockState[(int) total];
        String[] rawStates = new String[(int) total];
        java.util.Arrays.fill(states, Blocks.AIR.defaultBlockState());
        java.util.Arrays.fill(rawStates, "minecraft:air");

        for (Region region : parsed) {
            for (int y = 0; y < region.sy; y++) {
                for (int z = 0; z < region.sz; z++) {
                    for (int x = 0; x < region.sx; x++) {
                        int paletteIndex = paletteIndex(region.packed, region.bits, region.volume, x + region.sx * (z + region.sz * y));
                        if (paletteIndex < 0 || paletteIndex >= region.palette.length)
                            throw new IOException("Litematic region '" + region.name + "' references an invalid palette index");
                        int worldX = region.position[0] + (region.size[0] < 0 ? -x : x);
                        int worldY = region.position[1] + (region.size[1] < 0 ? -y : y);
                        int worldZ = region.position[2] + (region.size[2] < 0 ? -z : z);
                        int index = ((worldY - minY) * length + (worldZ - minZ)) * width + (worldX - minX);
                        String raw = region.palette[paletteIndex];
                        rawStates[index] = raw;
                        states[index] = SchematicData.state(raw);
                    }
                }
            }
        }
        return new SchematicData(width, height, length, states, rawStates);
    }

    /**
     * Litematica stores vectors as compounds with x/y/z integer fields.
     * Int arrays and three-element integer lists are also accepted for compatible exporters.
     */
    private static int[] readVector(CompoundTag region, String key, String regionName) throws IOException {
        if (!region.contains(key))
            throw new IOException("Litematic region '" + regionName + "' is missing " + key);
        Tag value = region.get(key);
        if (value instanceof CompoundTag vector) {
            if (!vector.contains("x", Tag.TAG_INT) ||
                !vector.contains("y", Tag.TAG_INT) ||
                !vector.contains("z", Tag.TAG_INT)) {
                throw new IOException("Litematic region '" + regionName + "' has invalid " + key + " vector fields");
            }
            return new int[]{vector.getInt("x"), vector.getInt("y"), vector.getInt("z")};
        }
        if (value instanceof net.minecraft.nbt.IntArrayTag array) {
            int[] values = array.getAsIntArray();
            if (values.length == 3) return values;
        }
        if (value instanceof ListTag list && list.size() == 3 && list.getElementType() == Tag.TAG_INT) {
            return new int[]{list.getInt(0), list.getInt(1), list.getInt(2)};
        }
        throw new IOException("Litematic region '" + regionName + "' has invalid " + key +
            " (expected a coordinate compound, int[3], or int list[3])");
    }

    private static Region readRegion(String name, CompoundTag tag, int[] position, int[] size,
                                     int sx, int sy, int sz) throws IOException {
        ListTag paletteTag = tag.getList("BlockStatePalette", Tag.TAG_COMPOUND);
        if (paletteTag.isEmpty()) throw new IOException("Litematic region '" + name + "' has an empty block palette");
        String[] palette = new String[paletteTag.size()];
        for (int i = 0; i < paletteTag.size(); i++) {
            CompoundTag entry = paletteTag.getCompound(i);
            String block = entry.getString("Name");
            if (block.isBlank()) throw new IOException("Litematic palette entry has no block Name");
            CompoundTag properties = entry.getCompound("Properties");
            if (!properties.isEmpty()) {
                List<String> pairs = new ArrayList<>();
                for (String key : properties.getAllKeys()) pairs.add(key + "=" + properties.getString(key));
                java.util.Collections.sort(pairs);
                block += "[" + String.join(",", pairs) + "]";
            }
            palette[i] = block;
        }

        int volume = Math.multiplyExact(Math.multiplyExact(sx, sy), sz);
        int bits = Math.max(2, 32 - Integer.numberOfLeadingZeros(palette.length - 1));
        long[] packed = tag.getLongArray("BlockStates");
        if (palette.length > 1) {
            long expected = ((long) volume * bits + 63) / 64;
            if (packed.length != expected)
                throw new IOException("Litematic region '" + name + "' has truncated or oversized BlockStates");
        } else if (packed.length != 0 && packed.length < ((long) volume * bits + 63) / 64) {
            throw new IOException("Litematic region '" + name + "' has truncated BlockStates");
        }
        return new Region(name, position.clone(), size.clone(), sx, sy, sz, volume, bits, palette, packed);
    }

    /** Litematica stores palette indices in a continuous little-endian bit stream. */
    private static int paletteIndex(long[] data, int bits, int volume, int index) throws IOException {
        if (data.length == 0) return 0;
        long bitIndex = (long) index * bits;
        int word = (int) (bitIndex >>> 6);
        int offset = (int) (bitIndex & 63);
        if (word >= data.length) throw new IOException("Litematic BlockStates data is truncated");
        long value = data[word] >>> offset;
        if (offset + bits > 64) {
            if (word + 1 >= data.length) throw new IOException("Litematic BlockStates data is truncated");
            value |= data[word + 1] << (64 - offset);
        }
        long mask = (1L << bits) - 1L;
        return (int) (value & mask);
    }

    private record Region(String name, int[] position, int[] size, int sx, int sy, int sz,
                          int volume, int bits, String[] palette, long[] packed) {}
}
