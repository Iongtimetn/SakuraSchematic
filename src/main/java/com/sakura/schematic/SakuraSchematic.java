package com.sakura.schematic;

import com.sakura.schematic.client.ClientHandler;
import com.sakura.schematic.sculpt.SculptBrushNetwork;
import com.sakura.schematic.sculpt.SculptBrushRegistry;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.fml.common.Mod;

@Mod(SakuraSchematic.MODID)
public final class SakuraSchematic {
    public static final String MODID = "sakura_schematic";

    public SakuraSchematic() {
        IEventBus modBus = FMLJavaModLoadingContext.get().getModEventBus();
        SculptBrushRegistry.register(modBus);
        SculptBrushNetwork.register();
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> ClientHandler::init);
    }
}
