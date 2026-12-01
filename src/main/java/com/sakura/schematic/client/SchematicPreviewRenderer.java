package com.sakura.schematic.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.sakura.schematic.format.SchematicData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/** Renders the active schematic using Minecraft's normal baked block models. */
public final class SchematicPreviewRenderer {
    private static final int MAX_RENDERED_BLOCKS_PER_FRAME = 25_000;
    private static final double MAX_RENDER_DISTANCE_SQR = 128.0 * 128.0;

    @SubscribeEvent
    public void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_SOLID_BLOCKS ||
            !SchematicSession.previewEnabled()) return;

        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) return;
        SchematicData schematic = SchematicSession.schematic();
        BlockPos anchor = SchematicSession.anchor();
        int rotation = SchematicSession.rotation();
        Vec3 camera = event.getCamera().getPosition();
        PoseStack poseStack = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();
        BlockRenderDispatcher blockRenderer = minecraft.getBlockRenderer();

        poseStack.pushPose();
        poseStack.translate(anchor.getX() - camera.x, anchor.getY() - camera.y, anchor.getZ() - camera.z);
        int rendered = 0;
        try {
            for (int y = 0; y < schematic.height && rendered < MAX_RENDERED_BLOCKS_PER_FRAME; y++) {
                for (int z = 0; z < schematic.length && rendered < MAX_RENDERED_BLOCKS_PER_FRAME; z++) {
                    for (int x = 0; x < schematic.width && rendered < MAX_RENDERED_BLOCKS_PER_FRAME; x++) {
                        var state = schematic.getRotated(x, y, z, rotation);
                        if (state.isAir()) continue;

                        int localX = schematic.rotatedX(x, z, rotation);
                        int localZ = schematic.rotatedZ(x, z, rotation);
                        double worldX = anchor.getX() + localX;
                        double worldY = anchor.getY() + y;
                        double worldZ = anchor.getZ() + localZ;
                        double dx = worldX + 0.5 - camera.x;
                        double dy = worldY + 0.5 - camera.y;
                        double dz = worldZ + 0.5 - camera.z;
                        if (dx * dx + dy * dy + dz * dz > MAX_RENDER_DISTANCE_SQR) continue;

                        AABB bounds = new AABB(worldX, worldY, worldZ, worldX + 1.0, worldY + 1.0, worldZ + 1.0);
                        if (!event.getFrustum().isVisible(bounds)) continue;

                        poseStack.pushPose();
                        poseStack.translate(localX, y, localZ);
                        blockRenderer.renderSingleBlock(state, poseStack, buffers,
                            LightTexture.FULL_BRIGHT, net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY);
                        poseStack.popPose();
                        rendered++;
                    }
                }
            }
        } finally {
            buffers.endBatch();
            poseStack.popPose();
        }
    }
}
