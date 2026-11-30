package com.sakura.schematic.format;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

import java.util.*;

/**
 * Immutable schematic volume. Original palette strings are retained independently
 * of the currently installed block registry, allowing missing modded blocks to be
 * reported instead of silently disappearing from material reports.
 */
public final class SchematicData {
    public final int width, height, length;
    private final BlockState[] states;
    private final String[] rawStates;

    public SchematicData(int width, int height, int length, BlockState[] states) {
        this(width, height, length, states, null);
    }

    public SchematicData(int width, int height, int length, BlockState[] states, String[] rawStates) {
        long volume = (long) width * height * length;
        if (width < 1 || height < 1 || length < 1 || volume > 2_000_000 || volume != states.length)
            throw new IllegalArgumentException("Invalid schematic dimensions or state count");
        if (rawStates != null && rawStates.length != states.length)
            throw new IllegalArgumentException("Raw state count does not match volume");
        this.width = width;
        this.height = height;
        this.length = length;
        this.states = states.clone();
        this.rawStates = rawStates == null ? new String[states.length] : rawStates.clone();
    }

    public BlockState get(int x, int y, int z) { return states[index(x, y, z)]; }
    public String getRawState(int x, int y, int z) { return rawStates[index(x, y, z)]; }

    private int index(int x, int y, int z) {
        if (x < 0 || x >= width || y < 0 || y >= height || z < 0 || z >= length)
            throw new IndexOutOfBoundsException("Position outside schematic: " + x + "," + y + "," + z);
        return (y * length + z) * width + x;
    }

    public BlockState getRotated(int x, int y, int z, int quarterTurns) {
        BlockState state = get(x, y, z);
        return switch (Math.floorMod(quarterTurns, 4)) {
            case 1 -> state.rotate(Rotation.CLOCKWISE_90);
            case 2 -> state.rotate(Rotation.CLOCKWISE_180);
            case 3 -> state.rotate(Rotation.COUNTERCLOCKWISE_90);
            default -> state;
        };
    }

    /** Maps source X/Z coordinates into the rotated schematic's local coordinates. */
    public int rotatedX(int x, int z, int quarterTurns) {
        return switch (Math.floorMod(quarterTurns, 4)) {
            case 1 -> length - 1 - z;
            case 2 -> width - 1 - x;
            case 3 -> z;
            default -> x;
        };
    }

    public int rotatedZ(int x, int z, int quarterTurns) {
        return switch (Math.floorMod(quarterTurns, 4)) {
            case 1 -> x;
            case 2 -> length - 1 - z;
            case 3 -> width - 1 - x;
            default -> z;
        };
    }

    public int rotatedWidth(int turns) { return (Math.floorMod(turns, 2) == 0) ? width : length; }
    public int rotatedLength(int turns) { return (Math.floorMod(turns, 2) == 0) ? length : width; }
    public int volume() { return states.length; }
    public BlockState[] states() { return states.clone(); }

    public Map<String, Integer> materials() {
        Map<String, Integer> result = new TreeMap<>();
        for (int i = 0; i < states.length; i++) {
            String key = rawStates[i];
            if (key == null || key.isBlank())
                key = BuiltInRegistries.BLOCK.getKey(states[i].getBlock()).toString();
            if (!states[i].isAir() || !"minecraft:air".equals(key))
                result.merge(key, 1, Integer::sum);
        }
        return Collections.unmodifiableMap(result);
    }

    /** Unknown modded block states and their required counts, retaining original IDs. */
    public List<UnknownBlock> unknownBlocks() {
        Map<String, Integer> unknown = new TreeMap<>();
        for (int i = 0; i < states.length; i++) {
            String raw = rawStates[i];
            if (raw == null || raw.isBlank()) continue;
            String blockId = raw;
            int bracket = raw.indexOf('[');
            if (bracket >= 0) blockId = raw.substring(0, bracket);
            ResourceLocation key = ResourceLocation.tryParse(blockId);
            if (key == null || !BuiltInRegistries.BLOCK.containsKey(key))
                unknown.merge(raw, 1, Integer::sum);
        }
        List<UnknownBlock> result = new ArrayList<>();
        unknown.forEach((id, count) -> result.add(new UnknownBlock(id, count)));
        return List.copyOf(result);
    }

    public static BlockState state(String id) {
        if (id == null || id.isBlank()) return Blocks.AIR.defaultBlockState();
        String blockId = id;
        String propertyText = null;
        int bracket = id.indexOf('[');
        if (bracket >= 0 && id.endsWith("]")) {
            blockId = id.substring(0, bracket);
            propertyText = id.substring(bracket + 1, id.length() - 1);
        }
        ResourceLocation key = ResourceLocation.tryParse(blockId);
        if (key == null || !BuiltInRegistries.BLOCK.containsKey(key))
            return Blocks.AIR.defaultBlockState();
        Block block = BuiltInRegistries.BLOCK.get(key);
        BlockState result = block.defaultBlockState();
        if (propertyText == null || propertyText.isBlank()) return result;
        for (String pair : propertyText.split(",")) {
            int equals = pair.indexOf('=');
            if (equals <= 0 || equals == pair.length() - 1) continue;
            Property<?> property = block.getStateDefinition().getProperty(pair.substring(0, equals).trim());
            if (property != null) result = applyProperty(result, property, pair.substring(equals + 1).trim());
        }
        return result;
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    private static BlockState applyProperty(BlockState state, Property property, String value) {
        Optional parsed = property.getValue(value);
        return parsed.isPresent() ? state.setValue(property, (Comparable) parsed.get()) : state;
    }
}
