package com.sakura.schematic.client;

import net.minecraft.client.Minecraft;
import net.minecraftforge.client.event.RenderGuiEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/** Compact progress HUD for the currently selected schematic Y layer. */
public final class SchematicHudOverlay {
    @SubscribeEvent
    public void onRenderGui(RenderGuiEvent.Post event) {
        if (!SchematicSession.previewEnabled()) return;
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null) return;

        var graphics = event.getGuiGraphics();
        int x = 8;
        int y = 8;
        graphics.fill(x - 3, y - 3, x + 212, y + 33, 0x88000000);

        graphics.drawString(minecraft.font,
            "Sakura Schematic  |  Y " + (SchematicSession.activeLayer() + 1) +
                "/" + SchematicSession.schematic().height,
            x, y, 0xFFFFFFFF, true);

        int lineY = y + 12;
        graphics.drawString(minecraft.font, "OK " + SchematicSession.correctCount(),
            x, lineY, 0xFF55DD77, true);
        graphics.drawString(minecraft.font, "Missing " + SchematicSession.missingCount(),
            x + 54, lineY, 0xFFFFD34E, true);
        graphics.drawString(minecraft.font, "Wrong " + SchematicSession.wrongCount(),
            x + 135, lineY, 0xFFFF6666, true);

        graphics.drawString(minecraft.font, "Unloaded " + SchematicSession.unloadedCount(),
            x, lineY + 11, 0xFFBBBBBB, true);
    }
}
