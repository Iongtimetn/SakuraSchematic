package com.sakura.schematic.client;

import com.sakura.schematic.sculpt.SculptBrushMode;
import com.sakura.schematic.sculpt.SculptBrushNetwork;
import com.sakura.schematic.sculpt.SculptBrushShape;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.BlockItem;
import net.minecraftforge.registries.ForgeRegistries;

public class SculptBrushScreen extends Screen {
    private static int radius = 4;
    private static SculptBrushMode mode = SculptBrushMode.FILL;
    private static SculptBrushShape shape = SculptBrushShape.SPHERE;
    private static ResourceLocation material = new ResourceLocation("minecraft", "stone");
    private static int materialSlot = 0;

    public SculptBrushScreen(ItemStack tool) {
        super(Component.literal("Sakura Sculpt"));
    }

    public static int getRadius() { return radius; }
    public static SculptBrushMode getMode() { return mode; }
    public static SculptBrushShape getShape() { return shape; }
    public static ResourceLocation getMaterial() { return material; }

    @Override
    protected void init() {
        int cx = width / 2;
        int top = height / 2 - 76;
        addRenderableWidget(Button.builder(Component.literal("Brush: " + mode.name()),
                b -> {
                    mode = SculptBrushMode.values()[(mode.ordinal() + 1) % SculptBrushMode.values().length];
                    b.setMessage(Component.literal("Brush: " + mode.name()));
                }).bounds(cx - 100, top, 200, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Shape: " + shape.name()),
                b -> {
                    shape = shape == SculptBrushShape.SPHERE ? SculptBrushShape.CUBE : SculptBrushShape.SPHERE;
                    b.setMessage(Component.literal("Shape: " + shape.name()));
                }).bounds(cx - 100, top + 25, 200, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Size: " + radius + "  (-)"),
                b -> {
                    radius = Math.max(1, radius - 1);
                    b.setMessage(Component.literal("Size: " + radius + "  (-)"));
                }).bounds(cx - 100, top + 50, 98, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Size: " + radius + "  (+)"),
                b -> {
                    radius = Math.min(32, radius + 1);
                    b.setMessage(Component.literal("Size: " + radius + "  (+)"));
                }).bounds(cx + 2, top + 50, 98, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Material: " + material.getPath()),
                this::cycleMaterial).bounds(cx - 100, top + 75, 200, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Apply at target block"), b -> {
            if (minecraft != null && minecraft.hitResult instanceof net.minecraft.world.phys.BlockHitResult hit) {
                BlockPos pos = hit.getBlockPos().relative(hit.getDirection());
                SculptBrushNetwork.apply(pos, radius, mode, shape, material);
            }
            onClose();
        }).bounds(cx - 100, top + 105, 200, 20).build());
    }

    private void cycleMaterial(Button button) {
        if (minecraft == null || minecraft.player == null) return;
        for (int i = 0; i < 9; i++) {
            int slot = (materialSlot + i + 1) % 9;
            ItemStack stack = minecraft.player.getInventory().getItem(slot);
            if (stack.getItem() instanceof BlockItem blockItem) {
                ResourceLocation id = ForgeRegistries.BLOCKS.getKey(blockItem.getBlock());
                if (id != null) material = id;
                materialSlot = slot;
                break;
            }
        }
        button.setMessage(Component.literal("Material: " + material.getPath()));
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(font, "Creative-only voxel sculpting", width / 2, height / 2 - 100, 0xFFFFFF);
        graphics.drawCenteredString(font, "Current material: " + material, width / 2, height / 2 + 65, 0xAAAAAA);
        graphics.drawCenteredString(font, "For quick painting, hold a block in offhand", width / 2, height / 2 + 78, 0xAAAAAA);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
