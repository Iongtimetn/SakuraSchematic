package com.sakura.schematic.client;

import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

/** Client bootstrap. Input, screen and render systems are registered in subsequent stages. */
public final class ClientHandler {
    private ClientHandler() {}

    public static void init() {
        // Kept on the client distribution only by the mod entry point.
        // Avoid loading Minecraft client classes from a dedicated server.
        FMLJavaModLoadingContext.get().getModEventBus();
    }
}
