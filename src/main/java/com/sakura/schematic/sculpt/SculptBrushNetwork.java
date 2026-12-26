package com.sakura.schematic.sculpt;

import com.sakura.schematic.SakuraSchematic;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.PacketDistributor;
import net.minecraftforge.network.SimpleChannel;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

public final class SculptBrushNetwork {
    private static final String PROTOCOL = "1";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(SakuraSchematic.MODID, "sculpt"),
            () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);

    private SculptBrushNetwork() {}

    public static void register() {
        CHANNEL.registerMessage(0, ApplyBrushMessage.class,
                ApplyBrushMessage::encode, ApplyBrushMessage::decode, ApplyBrushMessage::handle);
    }

    public static void apply(BlockPos pos, int radius, SculptBrushMode mode,
                             SculptBrushShape shape, ResourceLocation blockId) {
        CHANNEL.sendToServer(new ApplyBrushMessage(pos, radius, mode, shape, blockId));
    }

    private record ApplyBrushMessage(BlockPos pos, int radius, SculptBrushMode mode,
                                     SculptBrushShape shape, ResourceLocation blockId) {
        static void encode(ApplyBrushMessage msg, FriendlyByteBuf buf) {
            buf.writeBlockPos(msg.pos);
            buf.writeVarInt(msg.radius);
            buf.writeEnum(msg.mode);
            buf.writeEnum(msg.shape);
            buf.writeResourceLocation(msg.blockId);
        }

        static ApplyBrushMessage decode(FriendlyByteBuf buf) {
            return new ApplyBrushMessage(buf.readBlockPos(), buf.readVarInt(),
                    buf.readEnum(SculptBrushMode.class), buf.readEnum(SculptBrushShape.class),
                    buf.readResourceLocation());
        }

        static void handle(ApplyBrushMessage msg, Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context context = supplier.get();
            context.enqueueWork(() -> {
                ServerPlayer player = context.getSender();
                if (player == null || !player.gameMode.isCreative()) return;
                if (player.distanceToSqr(msg.pos.getX() + 0.5, msg.pos.getY() + 0.5,
                        msg.pos.getZ() + 0.5) > 64.0) return;
                int radius = Math.max(1, Math.min(32, msg.radius));
                Block block = ForgeRegistries.BLOCKS.getValue(msg.blockId);
                if (block == null || block == Blocks.AIR) block = Blocks.STONE;
                BlockState material = block.defaultBlockState();
                Level level = player.level();
                if (msg.mode == SculptBrushMode.SMOOTH) {
                    smooth(level, msg.pos, radius, msg.shape);
                } else if (msg.mode == SculptBrushMode.FLATTEN) {
                    flatten(level, msg.pos, radius, material);
                } else {
                    fill(level, msg.pos, radius, msg.shape, material);
                }
            });
            context.setPacketHandled(true);
        }
    }

    private static boolean inside(int x, int y, int z, int radius, SculptBrushShape shape) {
        if (shape == SculptBrushShape.CUBE) return true;
        return x * x + y * y + z * z <= radius * radius;
    }

    private static void fill(Level level, BlockPos center, int radius,
                             SculptBrushShape shape, BlockState material) {
        for (int x = -radius; x <= radius; x++)
            for (int y = -radius; y <= radius; y++)
                for (int z = -radius; z <= radius; z++) {
                    if (!inside(x, y, z, radius, shape)) continue;
                    BlockPos pos = center.offset(x, y, z);
                    if (!level.isInWorldBounds(pos) || !level.getBlockState(pos).isAir()
                            && level.getBlockEntity(pos) != null) continue;
                    level.setBlock(pos, material, 3);
                }
    }

    private static void flatten(Level level, BlockPos center, int radius, BlockState material) {
        for (int x = -radius; x <= radius; x++)
            for (int z = -radius; z <= radius; z++) {
                BlockPos pos = center.offset(x, 0, z);
                if (level.isInWorldBounds(pos) && level.getBlockEntity(pos) == null)
                    level.setBlock(pos, material, 3);
            }
    }

    private static void smooth(Level level, BlockPos center, int radius, SculptBrushShape shape) {
        Map<BlockPos, BlockState> snapshot = new HashMap<>();
        for (int x = -radius; x <= radius; x++)
            for (int y = -radius; y <= radius; y++)
                for (int z = -radius; z <= radius; z++) {
                    if (!inside(x, y, z, radius, shape)) continue;
                    BlockPos pos = center.offset(x, y, z);
                    if (level.isInWorldBounds(pos)) snapshot.put(pos.immutable(), level.getBlockState(pos));
                }

        for (Map.Entry<BlockPos, BlockState> entry : snapshot.entrySet()) {
            BlockPos pos = entry.getKey();
            if (level.getBlockEntity(pos) != null) continue;
            Map<BlockState, Integer> counts = new HashMap<>();
            for (int dx = -1; dx <= 1; dx++)
                for (int dy = -1; dy <= 1; dy++)
                    for (int dz = -1; dz <= 1; dz++) {
                        BlockPos neighbor = pos.offset(dx, dy, dz);
                        BlockState state = snapshot.getOrDefault(neighbor, level.getBlockState(neighbor));
                        counts.merge(state, 1, Integer::sum);
                    }
            BlockState majority = entry.getValue();
            int best = 0;
            for (Map.Entry<BlockState, Integer> candidate : counts.entrySet()) {
                if (candidate.getValue() > best) {
                    best = candidate.getValue();
                    majority = candidate.getKey();
                }
            }
            if (majority != entry.getValue()) level.setBlock(pos, majority, 3);
        }
    }
}
