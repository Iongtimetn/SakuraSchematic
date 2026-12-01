package com.sakura.schematic.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.InputEvent;
import net.minecraftforge.client.event.RegisterKeyMappingsEvent;
import net.minecraftforge.client.settings.KeyConflictContext;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import org.lwjgl.glfw.GLFW;

/** Registers client-only input, screen, comparison HUD and world-preview systems. */
public final class ClientHandler {
    private ClientHandler() {}

    public static void init() {
        var modBus = FMLJavaModLoadingContext.get().getModEventBus();
        modBus.addListener(ClientEvents::registerKeyMappings);
        MinecraftForge.EVENT_BUS.register(new ClientEvents());
        MinecraftForge.EVENT_BUS.register(new SchematicPreviewRenderer());
        MinecraftForge.EVENT_BUS.register(new SchematicHudOverlay());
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
        private static final KeyMapping LAYER_UP = new KeyMapping(
            "key.sakura_schematic.layer_up", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_PAGE_UP, "key.categories.sakura_schematic");
        private static final KeyMapping LAYER_DOWN = new KeyMapping(
            "key.sakura_schematic.layer_down", KeyConflictContext.IN_GAME,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_PAGE_DOWN, "key.categories.sakura_schematic");

        private static void registerKeyMappings(RegisterKeyMappingsEvent event) {
            event.register(OPEN_LIBRARY);
            event.register(TOGGLE_PREVIEW);
            event.register(ROTATE);
            event.register(SET_ANCHOR);
            event.register(LAYER_UP);
            event.register(LAYER_DOWN);
        }

        @SubscribeEvent
        public void onClientTick(TickEvent.ClientTickEvent event) {
            if (event.phase != TickEvent.Phase.END) return;
            Minecraft minecraft = Minecraft.getInstance();
            if (OPEN_LIBRARY.consumeClick()) minecraft.setScreen(new SchematicLibraryScreen());
            if (TOGGLE_PREVIEW.consumeClick()) SchematicSession.togglePreview();
            if (ROTATE.consumeClick()) SchematicSession.rotate();
            if (SET_ANCHOR.consumeClick() && minecraft.hitResult instanceof net.minecraft.world.phys.BlockHitResult hit &&
                hit.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK) {
                SchematicSession.moveAnchor(hit);
            }
            if (LAYER_UP.consumeClick()) SchematicSession.changeLayer(1);
            if (LAYER_DOWN.consumeClick()) SchematicSession.changeLayer(-1);

            if (minecraft.level != null && SchematicSession.previewEnabled()) {
                SchematicSession.refreshComparison(minecraft.level, minecraft.level.getGameTime());
            }
        }

        @SubscribeEvent
        public void onMouseButton(InputEvent.MouseButton.Pre event) {
            if (event.getButton() != GLFW.GLFW_MOUSE_BUTTON_MIDDLE ||
                event.getAction() != InputConstants.PRESS) return;
            Minecraft minecraft = Minecraft.getInstance();
            if (minecraft.player == null || minecraft.level == null || minecraft.screen != null ||
                !SchematicSession.previewEnabled()) return;

            if (pickTargetedSchematicBlock(minecraft)) event.setCanceled(true);
        }

        /**
         * Ray-marches through the preview volume and swaps an existing matching
         * block stack into the selected hotbar slot. It never creates items.
         */
        private static boolean pickTargetedSchematicBlock(Minecraft minecraft) {
            Vec3 start = minecraft.gameRenderer.getMainCamera().getPosition();
            Vec3 direction = minecraft.player.getViewVector(1.0F).normalize();
            double reach = 8.0D;
            for (double distance = 0.0D; distance <= reach; distance += 0.08D) {
                Vec3 point = start.add(direction.scale(distance));
                BlockPos worldPos = BlockPos.containing(point);
                BlockPos sourcePos = SchematicSession.sourcePosition(worldPos.getX(), worldPos.getY(), worldPos.getZ());
                if (sourcePos == null) continue;

                var expected = SchematicSession.schematic().get(sourcePos.getX(), sourcePos.getY(), sourcePos.getZ());
                if (expected.isAir()) continue;

                Inventory inventory = minecraft.player.getInventory();
                int matchingSlot = findMatchingBlock(inventory, expected.getBlock());
                if (matchingSlot < 0) {
                    minecraft.player.displayClientMessage(
                        net.minecraft.network.chat.Component.literal("This block is not in your inventory"), true);
                    return true;
                }

                if (matchingSlot < Inventory.getSelectionSize()) {
                    inventory.selected = matchingSlot;
                } else {
                    inventory.pickSlot(matchingSlot);
                }
                ItemStack selected = inventory.getSelected();
                minecraft.player.displayClientMessage(
                    net.minecraft.network.chat.Component.literal("Selected " + selected.getHoverName().getString()), true);
                return true;
            }
            return false;
        }

        private static int findMatchingBlock(Inventory inventory, net.minecraft.world.level.block.Block block) {
            for (int slot = 0; slot < inventory.getContainerSize(); slot++) {
                ItemStack stack = inventory.getItem(slot);
                if (!stack.isEmpty() && stack.getItem() instanceof BlockItem blockItem &&
                    blockItem.getBlock() == block) {
                    return slot;
                }
            }
            return -1;
        }
    }
}
