package com.sakura.schematic.client;

import com.sakura.schematic.sculpt.SculptBrushItem;
import com.sakura.schematic.sculpt.SculptBrushNetwork;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class SculptBrushInputHandler {
    private SculptBrushInputHandler() {}

    @SubscribeEvent
    public static void onAttack(InputEvent.InteractionKeyMappingTriggered event) {
        if (!event.isAttack() || event.isUseItem()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.level == null || mc.screen != null
                || !mc.player.isCreative()
                || !(mc.player.getMainHandItem().getItem() instanceof SculptBrushItem)) return;
        if (!(mc.hitResult instanceof net.minecraft.world.phys.BlockHitResult hit)) return;

        BlockPos target = hit.getBlockPos().relative(hit.getDirection());
        SculptBrushNetwork.apply(target, SculptBrushScreen.getRadius(), SculptBrushScreen.getStrength(),
                SculptBrushScreen.getMode(), SculptBrushScreen.getShape(),
                SculptBrushScreen.getMaterialA(), SculptBrushScreen.getMaterialB(), SculptBrushScreen.getRatioA());
        event.setCanceled(true);
    }
}
