package com.sakura.schematic.client;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import com.mojang.blaze3d.platform.InputConstants;
import org.lwjgl.glfw.GLFW;

/** Registers client-only input, screen and world-preview systems. */
public final class ClientHandler {
    private ClientHandler() {}

    public static void init() {
        var modBus = FMLJavaModLoadingContext.get().getModEventBus();
        modBus.addListener(ClientEvents::registerKeyMappings);
        MinecraftForge.EVENT_BUS.register(new ClientEvents());
        MinecraftForge.EVENT_BUS.register(new SchematicPreviewRenderer());
    }

    private static final class ClientEvents {
        private static final KeyMapping OPEN_LIBRARY = new KeyMapping(
            "key.sakura_schematic.open", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_O, "key.categories.sakura_schematic");
        private static final KeyMapping TOGGLE_PREVIEW = new KeyMapping(
            "key.sakura_schematic.toggle", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_P, "key.categories.sakura_schematic");
        private static final KeyMapping ROTATE = new KeyMapping(
            "key.sakura_schematic.rotate", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, "key.categories.sakura_schematic");
        private static final KeyMapping SET_ANCHOR = new KeyMapping(
            "key.sakura_schematic.anchor", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_B, "key.categories.sakura_schematic");

        private static void registerKeyMappings(RegisterKeyMappingsEvent event) {
            event.register(OPEN_LIBRARY);
            event.register(TOGGLE_PREVIEW);
            event.register(ROTATE);
            event.register(SET_ANCHOR);
        }

        @SubscribeEvent
        public void onClientTick(TickEvent.ClientTickEvent event) {
            if (event.phase != TickEvent.Phase.END) return;
            Minecraft minecraft = Minecraft.getInstance();
            if (OPEN_LIBRARY.consumeClick()) {
                minecraft.setScreen(new SchematicLibraryScreen());
            }
            if (TOGGLE_PREVIEW.consumeClick()) SchematicSession.togglePreview();
            if (ROTATE.consumeClick()) SchematicSession.rotate();
            if (SET_ANCHOR.consumeClick() && minecraft.hitResult instanceof BlockHitResult hit &&
                hit.getType() == HitResult.Type.BLOCK) {
                SchematicSession.moveAnchor(hit);
            }
        }
    }
}
