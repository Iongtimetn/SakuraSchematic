package com.sakura.schematic.sculpt;

import com.sakura.schematic.SakuraSchematic;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class SculptBrushRegistry {
    private SculptBrushRegistry() {}
    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, SakuraSchematic.MODID);
    public static final RegistryObject<Item> SCULPTING_SWORD =
            ITEMS.register("sculpting_sword", SculptBrushItem::new);

    public static void register(IEventBus bus) {
        ITEMS.register(bus);
        bus.addListener(SculptBrushRegistry::addToCreativeTab);
    }

    private static void addToCreativeTab(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(SCULPTING_SWORD);
        }
    }
}
