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
 * Immutable schematic volume. The original palette strings are retained so missing
 * modded blocks are not silently lost when a schematic is inspected.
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

    public BlockState get(int x, int y, int z) {
        return states[index(x, y, z)];
    }

    public String getRawState(int x, int y, int z) {
        return rawStates[index(x, y, z)];
    }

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

    public int rotatedWidth(int turns) { return (Math.floorMod(turns, 2) == 0) ? width : length; }
    public int rotatedLength(int turns) { return (Math.floorMod(turns, 2) == 0) ? length : width; }
    public BlockState[] states() { return states.clone(); }

    public Map<String, Integer> materials() {
        Map<String, Integer> result = new TreeMap<>();
        for (int i = 0; i < states.length; i++) {
            String key = rawStates[i];
            if (key == null || key.isBlank())
                key = BuiltInRegistries.BLOCK.getKey(states[i].getBlock()).toString();
            if (!states[i].isAir() || (key != null && !key.equals("minecraft:air")))
                result.merge(key, 1, Integer::sum);
        }
        return result;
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
        if (key == null) return Blocks.AIR.defaultBlockState();
        Block block = BuiltInRegistries.BLOCK.get(key);
        if (block == null) return Blocks.AIR.defaultBlockState();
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
