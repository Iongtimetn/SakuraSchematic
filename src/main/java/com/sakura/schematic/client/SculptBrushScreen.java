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
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.registries.ForgeRegistries;

public class SculptBrushScreen extends Screen {
    private final ItemStack tool;
    private int radius = 4;
    private SculptBrushMode mode = SculptBrushMode.FILL;
    private SculptBrushShape shape = SculptBrushShape.SPHERE;
    private ResourceLocation material = new ResourceLocation("minecraft", "stone");
    private int materialSlot = 0;

    public SculptBrushScreen(ItemStack tool) {
        super(Component.literal("Sakura Sculpt"));
        this.tool = tool;
    }

    @Override
    protected void init() {
        int cx = width / 2;
        int top = height / 2 - 76;
        addRenderableWidget(Button.builder(Component.literal("Brush: " + mode.name()),
                b -> { mode = SculptBrushMode.values()[(mode.ordinal() + 1) % SculptBrushMode.values().length]; b.setMessage(Component.literal("Brush: " + mode.name())); })
                .bounds(cx - 100, top, 200, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Shape: " + shape.name()),
                b -> { shape = shape == SculptBrushShape.SPHERE ? SculptBrushShape.CUBE : SculptBrushShape.SPHERE; b.setMessage(Component.literal("Shape: " + shape.name())); })
                .bounds(cx - 100, top + 25, 200, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Size: " + radius + "  (-)"),
                b -> { radius = Math.max(1, radius - 1); b.setMessage(Component.literal("Size: " + radius + "  (-)")); })
                .bounds(cx - 100, top + 50, 98, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Size: " + radius + "  (+)"),
                b -> { radius = Math.min(32, radius + 1); b.setMessage(Component.literal("Size: " + radius + "  (+)")); })
                .bounds(cx + 2, top + 50, 98, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Material: " + material.getPath()),
                b -> cycleMaterial(b)).bounds(cx - 100, top + 75, 200, 20).build());
        addRenderableableApplyButton(cx, top);
    }

    private void addRenderableableApplyButton(int cx, int top) {
        addRenderableWidget(Button.builder(Component.literal("Apply at target block"),
                b -> {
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
                material = ForgeRegistries.BLOCKS.getKey(blockItem.getBlock());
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
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
