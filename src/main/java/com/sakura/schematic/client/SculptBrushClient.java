package com.sakura.schematic.client;

import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;

public final class SculptBrushClient {
    private SculptBrushClient() {}
    public static void open(ItemStack stack) {
        Minecraft.getInstance().setScreen(new SculptBrushScreen(stack));
    }
}
