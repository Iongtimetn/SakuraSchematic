package com.sakura.schematic.sculpt;

import com.sakura.schematic.client.SculptBrushScreen;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.level.Level;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.loading.FMLEnvironment;
import net.minecraft.client.Minecraft;

public class SculptBrushItem extends SwordItem {
    public SculptBrushItem() {
        super(Tiers.IRON, 3, -2.4F, new Item.Properties().stacksTo(1));
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (level.isClientSide && player.isCreative() && FMLEnvironment.dist == Dist.CLIENT) {
            Minecraft.getInstance().setScreen(new SculptBrushScreen(stack));
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
