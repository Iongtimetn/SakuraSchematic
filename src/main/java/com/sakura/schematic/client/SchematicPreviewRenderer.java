package com.sakura.schematic.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.sakura.schematic.format.SchematicData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.model.pipeline.VertexConsumerWrapper;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/** Renders translucent baked block models and per-layer build-status outlines. */
public final class SchematicPreviewRenderer {
    private static final int MAX_RENDERED_BLOCKS_PER_FRAME = 25_000;
    private static final double MAX_RENDER_DISTANCE_SQR = 128.0 * 128.0;
    private static final float GHOST_ALPHA = 0.34F;

    @SubscribeEvent
    public void onRenderLevel(RenderLevelStageEvent event) {
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_SOLID_BLOCKS ||
            !SchematicSession.previewEnabled()) return;

        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) return;

        SchematicData schematic = SchematicSession.schematic();
        var anchor = SchematicSession.anchor();
        int rotation = SchematicSession.rotation();
        Vec3 camera = event.getCamera().getPosition();
        PoseStack poseStack = event.getPoseStack();
        MultiBufferSource.BufferSource buffers = minecraft.renderBuffers().bufferSource();
        BlockRenderDispatcher blockRenderer = minecraft.getBlockRenderer();

        MultiBufferSource ghostBuffers = renderType ->
            new AlphaVertexConsumer(buffers.getBuffer(RenderType.translucent()), GHOST_ALPHA);
        VertexConsumer outlineBuffer = buffers.getBuffer(RenderType.lines());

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

                        AABB worldBounds = new AABB(worldX, worldY, worldZ, worldX + 1.0, worldY + 1.0, worldZ + 1.0);
                        if (!event.getFrustum().isVisible(worldBounds)) continue;

                        poseStack.pushPose();
                        poseStack.translate(localX, y, localZ);
                        blockRenderer.renderSingleBlock(state, poseStack, ghostBuffers,
                            LightTexture.FULL_BRIGHT, net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY);
                        poseStack.popPose();

                        if (y == SchematicSession.activeLayer()) {
                            drawStatusOutline(poseStack, outlineBuffer, x, z, localX, y, localZ);
                        }
                        rendered++;
                    }
                }
            }
        } finally {
            buffers.endBatch();
            poseStack.popPose();
        }
    }

    private static void drawStatusOutline(PoseStack poseStack, VertexConsumer consumer,
                                          int sourceX, int sourceZ, int localX, int y, int localZ) {
        byte status = SchematicSession.statusAt(sourceX, sourceZ);
        float red;
        float green;
        float blue;
        switch (status) {
            case SchematicSession.STATUS_CORRECT -> { red = 0.20F; green = 1.0F; blue = 0.35F; }
            case SchematicSession.STATUS_MISSING -> { red = 1.0F; green = 0.78F; blue = 0.12F; }
            case SchematicSession.STATUS_WRONG -> { red = 1.0F; green = 0.18F; blue = 0.18F; }
            default -> { red = 0.65F; green = 0.70F; blue = 0.75F; }
        }
        AABB localBounds = new AABB(
            localX + 0.015, y + 0.015, localZ + 0.015,
            localX + 0.985, y + 0.985, localZ + 0.985);
        LevelRenderer.renderLineBox(poseStack, consumer, localBounds, red, green, blue, 0.95F);
    }

    /** Sends all baked-model quads through the translucent render layer and scales alpha. */
    private static final class AlphaVertexConsumer extends VertexConsumerWrapper {
        private final float alpha;

        private AlphaVertexConsumer(VertexConsumer parent, float alpha) {
            super(parent);
            this.alpha = alpha;
        }

        @Override
        public VertexConsumer color(int red, int green, int blue, int originalAlpha) {
            return super.color(red, green, blue, Math.round(originalAlpha * alpha));
        }
    }
}
