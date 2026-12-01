package com.sakura.schematic.client;

import com.sakura.schematic.format.SchematicData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;

import java.nio.file.Path;
import java.util.Arrays;

/** Shared client-only state for the active schematic preview and world comparison. */
public final class SchematicSession {
    public static final byte STATUS_UNLOADED = -1;
    public static final byte STATUS_MISSING = 0;
    public static final byte STATUS_CORRECT = 1;
    public static final byte STATUS_WRONG = 2;

    private static volatile SchematicData schematic;
    private static volatile BlockPos anchor;
    private static volatile int rotation;
    private static volatile int activeLayer;
    private static volatile boolean previewEnabled;
    private static volatile String fileName = "";

    private static byte[] layerStatuses = new byte[0];
    private static int correct, missing, wrong, unloaded;
    private static long lastComparisonTick = Long.MIN_VALUE;
    private static Level lastComparisonLevel;

    private SchematicSession() {}

    public static void load(SchematicData data, Path source) {
        var minecraft = net.minecraft.client.Minecraft.getInstance();
        schematic = data;
        rotation = 0;
        activeLayer = 0;
        previewEnabled = true;
        fileName = source.getFileName().toString();
        if (minecraft.player != null) {
            BlockPos player = minecraft.player.blockPosition();
            Direction facing = minecraft.player.getDirection();
            anchor = player.offset(facing.getStepX() * 3, 0, facing.getStepZ() * 3);
            minecraft.player.displayClientMessage(
                Component.literal("Loaded " + fileName + " (" + data.width + "x" + data.height + "x" + data.length + ")"), true);
        } else {
            anchor = BlockPos.ZERO;
        }
        invalidateComparison();
    }

    public static SchematicData schematic() { return schematic; }
    public static BlockPos anchor() { return anchor == null ? BlockPos.ZERO : anchor; }
    public static int rotation() { return rotation; }
    public static int activeLayer() { return activeLayer; }
    public static boolean previewEnabled() { return previewEnabled && schematic != null; }
    public static String fileName() { return fileName; }

    public static void togglePreview() {
        if (schematic == null) return;
        previewEnabled = !previewEnabled;
        message(previewEnabled ? "Schematic preview enabled" : "Schematic preview hidden");
    }

    public static void rotate() {
        if (schematic == null) return;
        rotation = (rotation + 1) & 3;
        invalidateComparison();
        message("Schematic rotation: " + (rotation * 90) + " degrees");
    }

    public static void moveAnchor(BlockHitResult hit) {
        if (schematic == null || hit == null) return;
        anchor = hit.getBlockPos().relative(hit.getDirection());
        invalidateComparison();
        message("Schematic anchor moved");
    }

    public static void changeLayer(int delta) {
        if (schematic == null) return;
        int next = Math.max(0, Math.min(schematic.height - 1, activeLayer + delta));
        if (next == activeLayer) return;
        activeLayer = next;
        invalidateComparison();
        message("Schematic layer Y: " + (activeLayer + 1) + " / " + schematic.height);
    }

    public static BlockPos worldPosition(int sourceX, int y, int sourceZ) {
        SchematicData data = schematic;
        if (data == null) return anchor();
        int localX = data.rotatedX(sourceX, sourceZ, rotation);
        int localZ = data.rotatedZ(sourceX, sourceZ, rotation);
        return anchor().offset(localX, y, localZ);
    }

    /** Resolves a world-space block coordinate to the source schematic coordinate. */
    public static BlockPos sourcePosition(int worldX, int worldY, int worldZ) {
        SchematicData data = schematic;
        if (data == null) return null;
        int localX = worldX - anchor().getX();
        int localY = worldY - anchor().getY();
        int localZ = worldZ - anchor().getZ();
        int x;
        int z;
        switch (Math.floorMod(rotation, 4)) {
            case 1 -> { x = localZ; z = data.length - 1 - localX; }
            case 2 -> { x = data.width - 1 - localX; z = data.length - 1 - localZ; }
            case 3 -> { x = data.width - 1 - localZ; z = localX; }
            default -> { x = localX; z = localZ; }
        }
        if (x < 0 || x >= data.width || z < 0 || z >= data.length ||
            localY < 0 || localY >= data.height) return null;
        return new BlockPos(x, localY, z);
    }

    /** Update the selected layer comparison at most twice per second. */
    public static void refreshComparison(Level level, long gameTime) {
        SchematicData data = schematic;
        if (data == null || level == null) return;
        if (lastComparisonLevel == level && lastComparisonTick != Long.MIN_VALUE && gameTime - lastComparisonTick < 10) return;

        byte[] nextStatuses = new byte[data.width * data.length];
        Arrays.fill(nextStatuses, STATUS_UNLOADED);
        int nextCorrect = 0, nextMissing = 0, nextWrong = 0, nextUnloaded = 0;
        int y = activeLayer;

        for (int z = 0; z < data.length; z++) {
            for (int x = 0; x < data.width; x++) {
                var expected = data.getRotated(x, y, z, rotation);
                if (expected.isAir()) {
                    nextStatuses[z * data.width + x] = STATUS_CORRECT;
                    continue;
                }
                BlockPos worldPos = worldPosition(x, y, z);
                if (worldPos.getY() < level.getMinBuildHeight() || worldPos.getY() >= level.getMaxBuildHeight() ||
                    !level.hasChunkAt(worldPos)) {
                    nextStatuses[z * data.width + x] = STATUS_UNLOADED;
                    nextUnloaded++;
                    continue;
                }
                var actual = level.getBlockState(worldPos);
                if (actual.equals(expected)) {
                    nextStatuses[z * data.width + x] = STATUS_CORRECT;
                    nextCorrect++;
                } else if (actual.isAir()) {
                    nextStatuses[z * data.width + x] = STATUS_MISSING;
                    nextMissing++;
                } else {
                    nextStatuses[z * data.width + x] = STATUS_WRONG;
                    nextWrong++;
                }
            }
        }

        layerStatuses = nextStatuses;
        correct = nextCorrect;
        missing = nextMissing;
        wrong = nextWrong;
        unloaded = nextUnloaded;
        lastComparisonLevel = level;
        lastComparisonTick = gameTime;
    }

    public static byte statusAt(int sourceX, int sourceZ) {
        SchematicData data = schematic;
        if (data == null || sourceX < 0 || sourceX >= data.width || sourceZ < 0 || sourceZ >= data.length)
            return STATUS_UNLOADED;
        int index = sourceZ * data.width + sourceX;
        byte[] statuses = layerStatuses;
        return index < statuses.length ? statuses[index] : STATUS_UNLOADED;
    }

    public static int correctCount() { return correct; }
    public static int missingCount() { return missing; }
    public static int wrongCount() { return wrong; }
    public static int unloadedCount() { return unloaded; }

    public static void invalidateComparison() {
        lastComparisonTick = Long.MIN_VALUE;
        lastComparisonLevel = null;
        layerStatuses = new byte[0];
        correct = missing = wrong = unloaded = 0;
    }

    private static void message(String value) {
        var player = net.minecraft.client.Minecraft.getInstance().player;
        if (player != null) player.displayClientMessage(Component.literal(value), true);
    }
}
