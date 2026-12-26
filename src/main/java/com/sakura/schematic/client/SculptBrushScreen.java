package com.sakura.schematic.client;

import com.sakura.schematic.sculpt.SculptBrushMode;
import com.sakura.schematic.sculpt.SculptBrushNetwork;
import com.sakura.schematic.sculpt.SculptBrushShape;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.registries.ForgeRegistries;

public class SculptBrushScreen extends Screen {
    private static int radius = 4;
    private static int strength = 100;
    private static int ratioA = 50;
    private static SculptBrushMode mode = SculptBrushMode.FILL;
    private static SculptBrushShape shape = SculptBrushShape.SPHERE;
    private static ResourceLocation materialA = new ResourceLocation("minecraft", "stone");
    private static ResourceLocation materialB = new ResourceLocation("minecraft", "air");
    private static int slotA = -1;
    private static int slotB = -1;
    private static int activeMaterial = 0;

    public SculptBrushScreen(ItemStack tool) {
        super(Component.literal("Sakura Sculpt"));
    }

    public static int getRadius() { return radius; }
    public static int getStrength() { return strength; }
    public static int getRatioA() { return ratioA; }
    public static SculptBrushMode getMode() { return mode; }
    public static SculptBrushShape getShape() { return shape; }
    public static ResourceLocation getMaterialA() { return materialA; }
    public static ResourceLocation getMaterialB() { return materialB; }

    @Override
    protected void init() {
        int cx = width / 2;
        int left = cx - 150;
        int top = height / 2 - 145;

        addRenderableWidget(Button.builder(Component.literal("Кисть: " + modeName()),
                b -> {
                    mode = SculptBrushMode.values()[(mode.ordinal() + 1) % SculptBrushMode.values().length];
                    b.setMessage(Component.literal("Кисть: " + modeName()));
                }).bounds(left, top, 145, 20).build());

        addRenderableWidget(Button.builder(Component.literal("Форма: " + shapeName()),
                b -> {
                    shape = shape == SculptBrushShape.SPHERE ? SculptBrushShape.CUBE : SculptBrushShape.SPHERE;
                    b.setMessage(Component.literal("Форма: " + shapeName()));
                }).bounds(left + 155, top, 145, 20).build());

        addRenderableWidget(Button.builder(Component.literal("Размер −"),
                b -> { radius = Math.max(1, radius - 1); b.setMessage(Component.literal("Размер − (" + radius + ")")); })
                .bounds(left, top + 27, 70, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Размер +"),
                b -> { radius = Math.min(32, radius + 1); b.setMessage(Component.literal("Размер + (" + radius + ")")); })
                .bounds(left + 75, top + 27, 70, 20).build());
        addRenderableWidget(new StrengthSlider(left + 155, top + 27, 145, 20));

        addRenderableWidget(Button.builder(Component.literal("Слот 1" + selectedMark(0)),
                b -> { activeMaterial = 0; refreshMaterialButtons(); })
                .bounds(left, top + 58, 95, 22).build());
        addRenderableWidget(Button.builder(Component.literal("Слот 2" + selectedMark(1)),
                b -> { activeMaterial = 1; refreshMaterialButtons(); })
                .bounds(left + 100, top + 58, 95, 22).build());
        addRenderableWidget(Button.builder(Component.literal("Очистить 2"),
                b -> { materialB = new ResourceLocation("minecraft", "air"); slotB = -1; refreshMaterialButtons(); })
                .bounds(left + 200, top + 58, 100, 22).build());

        addRenderableWidget(new RatioSlider(left, top + 87, 300, 20));

        addRenderableWidget(Button.builder(Component.literal("Применить кисть"),
                b -> {
                    if (minecraft != null && minecraft.hitResult instanceof net.minecraft.world.phys.BlockHitResult hit) {
                        BlockPos pos = hit.getBlockPos().relative(hit.getDirection());
                        SculptBrushNetwork.apply(pos, radius, strength, mode, shape, materialA, materialB, ratioA);
                    }
                    onClose();
                }).bounds(left, top + 116, 300, 22).build());
    }

    private String selectedMark(int slot) { return activeMaterial == slot ? " ✓" : ""; }

    private void refreshMaterialButtons() {
        clearWidgets();
        init();
    }

    private String modeName() {
        return switch (mode) {
            case FILL -> "Заполнение";
            case SMOOTH -> "Сглаживание";
            case FLATTEN -> "Выравнивание";
        };
    }

    private String shapeName() { return shape == SculptBrushShape.SPHERE ? "Сфера" : "Куб"; }

    private String shortName(ResourceLocation id) {
        return id.getPath().length() > 16 ? id.getPath().substring(0, 16) : id.getPath();
    }

    private void selectInventorySlot(int inventorySlot) {
        if (minecraft == null || minecraft.player == null) return;
        ItemStack stack = minecraft.player.getInventory().getItem(inventorySlot);
        if (!(stack.getItem() instanceof BlockItem blockItem)) return;
        ResourceLocation id = ForgeRegistries.BLOCKS.getKey(blockItem.getBlock());
        if (id == null) return;
        if (activeMaterial == 0) {
            materialA = id;
            slotA = inventorySlot;
        } else {
            materialB = id;
            slotB = inventorySlot;
        }
        refreshMaterialButtons();
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0) {
            int startX = width / 2 - 81;
            int startY = height / 2 + 104;
            int col = (int) (mouseX - startX) / 18;
            int row = (int) (mouseY - startY) / 18;
            if (mouseX >= startX && mouseX < startX + 162
                    && mouseY >= startY && mouseY < startY + 72
                    && col >= 0 && col < 9 && row >= 0 && row < 4) {
                int inventorySlot = row == 3 ? col : 9 + row * 9 + col;
                selectInventorySlot(inventorySlot);
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private class StrengthSlider extends AbstractSliderButton {
        StrengthSlider(int x, int y, int width, int height) {
            super(x, y, width, height, Component.empty(), (strength - 1) / 99.0);
            updateMessage();
        }
        @Override protected void updateMessage() { setMessage(Component.literal("Сила: " + strength + "%")); }
        @Override protected void applyValue() { strength = 1 + (int) Math.round(value * 99); }
    }

    private class RatioSlider extends AbstractSliderButton {
        RatioSlider(int x, int y, int width, int height) {
            super(x, y, width, height, Component.empty(), ratioA / 100.0);
            updateMessage();
        }
        @Override protected void updateMessage() {
            setMessage(Component.literal(materialB.getPath().equals("air")
                    ? "Второй блок не выбран" 
                    : "Материал 1 / 2: " + ratioA + "% / " + (100 - ratioA) + "%"));
        }
        @Override protected void applyValue() { ratioA = (int) Math.round(value * 100); }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        int cx = width / 2;
        int inventoryX = cx - 81;
        int inventoryY = height / 2 + 104;

        graphics.drawCenteredString(font, "SAKURA SCULPT", cx, height / 2 - 166, 0xFFFFFF);
        graphics.drawCenteredString(font, "Блок 1: " + shortName(materialA) + "   |   Блок 2: "
                + (materialB.getPath().equals("air") ? "не выбран" : shortName(materialB)),
                cx, height / 2 + 7, 0xDDDDDD);
        graphics.drawCenteredString(font, "Выбери блок 1 или 2, затем нажми на предмет в инвентаре",
                cx, height / 2 + 80, 0xAAAAAA);

        if (minecraft != null && minecraft.player != null) {
            for (int row = 0; row < 4; row++) {
                for (int col = 0; col < 9; col++) {
                    int x = inventoryX + col * 18;
                    int y = inventoryY + row * 18;
                    int invSlot = row == 3 ? col : 9 + row * 9 + col;
                    boolean selected = invSlot == slotA || invSlot == slotB;
                    graphics.fill(x, y, x + 18, y + 18, selected ? 0xFFB77AD7 : 0xFF555555);
                    graphics.fill(x + 1, y + 1, x + 17, y + 17, 0xFF222222);
                    ItemStack stack = minecraft.player.getInventory().getItem(invSlot);
                    if (!stack.isEmpty()) {
                        graphics.renderItem(stack, x + 1, y + 1);
                        graphics.renderItemDecorations(font, stack, x + 1, y + 1);
                    }
                }
            }
        }
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
