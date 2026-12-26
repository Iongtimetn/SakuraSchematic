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
        int top = height / 2 - 105;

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

        addRenderableWidget(Button.builder(Component.literal("Блок 1: " + shortName(materialA)),
                b -> { materialA = nextHotbarBlock(slotA); slotA = findSlot(materialA); b.setMessage(Component.literal("Блок 1: " + shortName(materialA))); })
                .bounds(left, top + 65, 145, 22).build());
        addRenderableWidget(Button.builder(Component.literal("Блок 2: " + shortName(materialB)),
                b -> { materialB = nextHotbarBlock(slotB); slotB = findSlot(materialB); b.setMessage(Component.literal("Блок 2: " + shortName(materialB))); })
                .bounds(left + 155, top + 65, 145, 22).build());

        addRenderableWidget(new RatioSlider(left, top + 93, 300, 20));

        addRenderableWidget(Button.builder(Component.literal("Применить кисть"),
                b -> {
                    if (minecraft != null && minecraft.hitResult instanceof net.minecraft.world.phys.BlockHitResult hit) {
                        BlockPos pos = hit.getBlockPos().relative(hit.getDirection());
                        SculptBrushNetwork.apply(pos, radius, strength, mode, shape, materialA, materialB, ratioA);
                    }
                    onClose();
                }).bounds(left, top + 120, 300, 22).build());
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

    private ResourceLocation nextHotbarBlock(int currentSlot) {
        if (minecraft == null || minecraft.player == null) return new ResourceLocation("minecraft", "air");
        for (int i = 1; i <= 9; i++) {
            int slot = (Math.max(-1, currentSlot) + i) % 9;
            ItemStack stack = minecraft.player.getInventory().getItem(slot);
            if (stack.getItem() instanceof BlockItem blockItem) {
                ResourceLocation id = ForgeRegistries.BLOCKS.getKey(blockItem.getBlock());
                if (id != null) return id;
            }
        }
        return new ResourceLocation("minecraft", "air");
    }

    private int findSlot(ResourceLocation id) {
        if (minecraft == null || minecraft.player == null) return -1;
        for (int i = 0; i < 9; i++) {
            ItemStack stack = minecraft.player.getInventory().getItem(i);
            if (stack.getItem() instanceof BlockItem blockItem
                    && id.equals(ForgeRegistries.BLOCKS.getKey(blockItem.getBlock()))) return i;
        }
        return -1;
    }

    private class StrengthSlider extends AbstractSliderButton {
        StrengthSlider(int x, int y, int width, int height) {
            super(x, y, width, height, Component.empty(), (strength - 1) / 99.0);
            updateMessage();
        }

        @Override
        protected void updateMessage() {
            setMessage(Component.literal("Сила: " + strength + "%"));
        }

        @Override
        protected void applyValue() {
            strength = 1 + (int) Math.round(value * 99);
        }
    }

    private class RatioSlider extends AbstractSliderButton {
        RatioSlider(int x, int y, int width, int height) {
            super(x, y, width, height, Component.empty(), ratioA / 100.0);
            updateMessage();
        }
        @Override protected void updateMessage() {
            setMessage(Component.literal("Материал 1 / 2: " + ratioA + "% / " + (100 - ratioA) + "%"));
        }
        @Override protected void applyValue() { ratioA = (int) Math.round(value * 100); }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);
        int cx = width / 2;
        graphics.drawCenteredString(font, "SAKURA SCULPT", cx, height / 2 - 126, 0xFFFFFF);
        graphics.drawCenteredString(font, "Сила влияет на плотность заполнения и интенсивность обработки", cx, height / 2 + 42, 0xAAAAAA);
        graphics.drawCenteredString(font, materialB.getPath().equals("air")
                ? "Один материал: 100% блок 1"
                : "Два материала: " + ratioA + "% блок 1 / " + (100 - ratioA) + "% блок 2", cx, height / 2 + 57, 0xAAAAAA);
        graphics.drawCenteredString(font, "Блоки выбираются из хотбара (кнопки блоков)", cx, height / 2 + 72, 0x777777);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
