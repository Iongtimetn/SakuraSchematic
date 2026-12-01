package com.sakura.schematic.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.sakura.schematic.format.SchematicData;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.BlockRenderDispatcher;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.client.event.RenderLevelStageEvent;
import net.minecraftforge.client.model.pipeline.VertexConsumerWrapper;
import net.minecraftforge.eventbus.api.SubscribeEvent;

/**
 * Renders the active schematic as translucent baked block models.
 * The selected Y layer is tinted by comparison state instead of using line-box
 * rendering, which is incompatible with some Embeddium 0.3.x vertex paths.
 */
public final class SchematicPreviewRenderer {
    private static final int MAX_RENDERED_BLOCKS_PER_FRAME = 25_000;
    private static final double MAX_RENDER_DISTANCE_SQR = 128.0 * 128.0;
    private static final float GHOST_ALPHA = 0.34F;
    private static final float STATUS_ALPHA = 0.52F;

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

                        Tint tint = y == SchematicSession.activeLayer()
                            ? tintFor(SchematicSession.statusAt(x, z))
                            : new Tint(1.0F, 1.0F, 1.0F, GHOST_ALPHA);
                        MultiBufferSource ghostBuffers = renderType ->
                            new TintedVertexConsumer(buffers.getBuffer(RenderType.translucent()), tint);

                        poseStack.pushPose();
                        poseStack.translate(localX, y, localZ);
                        blockRenderer.renderSingleBlock(state, poseStack, ghostBuffers,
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

    private static Tint tintFor(byte status) {
        return switch (status) {
            case SchematicSession.STATUS_CORRECT -> new Tint(0.48F, 1.0F, 0.55F, STATUS_ALPHA);
            case SchematicSession.STATUS_MISSING -> new Tint(1.0F, 0.72F, 0.20F, STATUS_ALPHA);
            case SchematicSession.STATUS_WRONG -> new Tint(1.0F, 0.32F, 0.30F, STATUS_ALPHA);
            default -> new Tint(1.0F, 1.0F, 1.0F, GHOST_ALPHA);
        };
    }

    private record Tint(float red, float green, float blue, float alpha) {}

    /** Redirects baked quads to the translucent layer and tints their vertex colors. */
    private static final class TintedVertexConsumer extends VertexConsumerWrapper {
        private final Tint tint;

        private TintedVertexConsumer(VertexConsumer parent, Tint tint) {
            super(parent);
            this.tint = tint;
        }

        @Override
        public VertexConsumer color(int red, int green, int blue, int alpha) {
            return super.color(
                Math.round(red * tint.red()),
                Math.round(green * tint.green()),
                Math.round(blue * tint.blue()),
                Math.round(alpha * tint.alpha()));
        }
    }
}
