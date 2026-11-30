package com.sakura.schematic;

import com.sakura.schematic.client.ClientHandler;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.fml.DistExecutor;
import net.minecraftforge.fml.common.Mod;

@Mod(SakuraSchematic.MODID)
public final class SakuraSchematic {
    public static final String MODID = "sakura_schematic";

    public SakuraSchematic() {
        DistExecutor.unsafeRunWhenOn(Dist.CLIENT, () -> ClientHandler::init);
    }
}
