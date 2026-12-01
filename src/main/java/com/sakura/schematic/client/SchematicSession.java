package com.sakura.schematic.client;

import com.sakura.schematic.format.SchematicData;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.BlockHitResult;

import java.nio.file.Path;

/** Shared client-only state for the active schematic preview. */
public final class SchematicSession {
    private static volatile SchematicData schematic;
    private static volatile BlockPos anchor;
    private static volatile int rotation;
    private static volatile boolean previewEnabled;
    private static volatile String fileName = "";

    private SchematicSession() {}

    public static void load(SchematicData data, Path source) {
        var minecraft = net.minecraft.client.Minecraft.getInstance();
        schematic = data;
        rotation = 0;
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
    }

    public static SchematicData schematic() { return schematic; }
    public static BlockPos anchor() { return anchor == null ? BlockPos.ZERO : anchor; }
    public static int rotation() { return rotation; }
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
        message("Schematic rotation: " + (rotation * 90) + " degrees");
    }

    public static void moveAnchor(BlockHitResult hit) {
        if (schematic == null || hit == null) return;
        anchor = hit.getBlockPos().relative(hit.getDirection());
        message("Schematic anchor moved");
    }

    private static void message(String value) {
        var player = net.minecraft.client.Minecraft.getInstance().player;
        if (player != null) player.displayClientMessage(Component.literal(value), true);
    }
}
