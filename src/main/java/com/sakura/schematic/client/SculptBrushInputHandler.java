package com.sakura.schematic.client;

import com.sakura.schematic.sculpt.SculptBrushItem;
import com.sakura.schematic.sculpt.SculptBrushMode;
import com.sakura.schematic.sculpt.SculptBrushNetwork;
import com.sakura.schematic.sculpt.SculptBrushShape;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.registries.ForgeRegistries;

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

        ItemStack offhand = mc.player.getOffhandItem();
        ResourceLocation blockId = offhand.getItem() instanceof BlockItem blockItem
                ? ForgeRegistries.BLOCKS.getKey(blockItem.getBlock())
                : new ResourceLocation("minecraft", "stone");
        BlockPos target = hit.getBlockPos().relative(hit.getDirection());
        SculptBrushNetwork.apply(target, 4, SculptBrushMode.FILL, SculptBrushShape.SPHERE, blockId);
        event.setCanceled(true);
    }
}
