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
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.simple.SimpleChannel;
import net.minecraftforge.network.NetworkEvent;
import net.minecraftforge.registries.ForgeRegistries;

import java.util.HashMap;
import java.util.Map;
import java.util.function.Supplier;

public final class SculptBrushNetwork {
    private static final String PROTOCOL = "2";
    private static final SimpleChannel CHANNEL = NetworkRegistry.newSimpleChannel(
            new ResourceLocation(SakuraSchematic.MODID, "sculpt"),
            () -> PROTOCOL, PROTOCOL::equals, PROTOCOL::equals);

    private SculptBrushNetwork() {}

    public static void register() {
        CHANNEL.registerMessage(0, ApplyBrushMessage.class,
                ApplyBrushMessage::encode, ApplyBrushMessage::decode, ApplyBrushMessage::handle);
    }

    public static void apply(BlockPos pos, int radius, int strength, SculptBrushMode mode,
                             SculptBrushShape shape, ResourceLocation blockA, ResourceLocation blockB, int ratioA) {
        CHANNEL.sendToServer(new ApplyBrushMessage(pos, radius, strength, mode, shape, blockA, blockB, ratioA));
    }

    private record ApplyBrushMessage(BlockPos pos, int radius, int strength, SculptBrushMode mode,
                                     SculptBrushShape shape, ResourceLocation blockA, ResourceLocation blockB, int ratioA) {
        static void encode(ApplyBrushMessage msg, FriendlyByteBuf buf) {
            buf.writeBlockPos(msg.pos);
            buf.writeVarInt(msg.radius);
            buf.writeVarInt(msg.strength);
            buf.writeEnum(msg.mode);
            buf.writeEnum(msg.shape);
            buf.writeResourceLocation(msg.blockA);
            buf.writeResourceLocation(msg.blockB);
            buf.writeVarInt(msg.ratioA);
        }

        static ApplyBrushMessage decode(FriendlyByteBuf buf) {
            return new ApplyBrushMessage(buf.readBlockPos(), buf.readVarInt(), buf.readVarInt(),
                    buf.readEnum(SculptBrushMode.class), buf.readEnum(SculptBrushShape.class),
                    buf.readResourceLocation(), buf.readResourceLocation(), buf.readVarInt());
        }

        static void handle(ApplyBrushMessage msg, Supplier<NetworkEvent.Context> supplier) {
            NetworkEvent.Context context = supplier.get();
            context.enqueueWork(() -> {
                ServerPlayer player = context.getSender();
                if (player == null || !player.gameMode.isCreative()) return;
                if (player.distanceToSqr(msg.pos.getX() + 0.5, msg.pos.getY() + 0.5,
                        msg.pos.getZ() + 0.5) > 64.0) return;

                int radius = Math.max(1, Math.min(32, msg.radius));
                int strength = Math.max(1, Math.min(100, msg.strength));
                BlockState a = stateFor(msg.blockA);
                BlockState b = stateFor(msg.blockB);
                Level level = player.level();
                SculptBrushUndo.Recorder undo = new SculptBrushUndo.Recorder();
                int ratioA = Math.max(0, Math.min(100, msg.ratioA));

                if (msg.mode == SculptBrushMode.SMOOTH) {
                    smooth(level, msg.pos, radius, msg.shape, Math.max(1, strength / 20), undo);
                } else if (msg.mode == SculptBrushMode.FLATTEN) {
                    flatten(level, msg.pos, radius, a, b, strength, ratioA, undo);
                } else {
                    fill(level, msg.pos, radius, msg.shape, a, b, strength, ratioA, undo);
                }
                SculptBrushUndo.finish(player, undo);
            });
            context.setPacketHandled(true);
        }
    }

    private static BlockState stateFor(ResourceLocation id) {
        Block block = ForgeRegistries.BLOCKS.getValue(id);
        return block == null ? Blocks.STONE.defaultBlockState() : block.defaultBlockState();
    }

    private static boolean inside(int x, int y, int z, int radius, SculptBrushShape shape) {
        return shape == SculptBrushShape.CUBE || x * x + y * y + z * z <= radius * radius;
    }

    private static boolean keepByStrength(BlockPos pos, int strength) {
        if (strength >= 100) return true;
        int hash = Math.abs(pos.hashCode() * 31);
        return Math.floorMod(hash, 100) < strength;
    }

    private static BlockState chooseMaterial(BlockPos pos, BlockState a, BlockState b, int ratioA) {
        if (b.isAir() || ratioA >= 100) return a;
        if (ratioA <= 0) return b;
        return Math.floorMod(pos.hashCode(), 100) < ratioA ? a : b;
    }

    private static void fill(Level level, BlockPos center, int radius, SculptBrushShape shape,
                             BlockState a, BlockState b, int strength, int ratioA, SculptBrushUndo.Recorder undo) {
        for (int x = -radius; x <= radius; x++)
            for (int y = -radius; y <= radius; y++)
                for (int z = -radius; z <= radius; z++) {
                    if (!inside(x, y, z, radius, shape)) continue;
                    BlockPos pos = center.offset(x, y, z);
                    if (!level.isInWorldBounds(pos) || level.getBlockEntity(pos) != null
                            || !keepByStrength(pos, strength)) continue;
                    BlockState target = chooseMaterial(pos, a, b, ratioA);
                    if (!level.getBlockState(pos).equals(target)) {
                        undo.capture(level, pos);
                        level.setBlock(pos, target, 3);
                    }
                }
    }

    private static void flatten(Level level, BlockPos center, int radius,
                                BlockState a, BlockState b, int strength, int ratioA, SculptBrushUndo.Recorder undo) {
        for (int x = -radius; x <= radius; x++)
            for (int z = -radius; z <= radius; z++) {
                BlockPos pos = center.offset(x, 0, z);
                if (!level.isInWorldBounds(pos) || level.getBlockEntity(pos) != null
                        || !keepByStrength(pos, strength)) continue;
                BlockState target = chooseMaterial(pos, a, b, ratioA);
                if (!level.getBlockState(pos).equals(target)) {
                    undo.capture(level, pos);
                    level.setBlock(pos, target, 3);
                }
            }
    }

    private static void smooth(Level level, BlockPos center, int radius,
                               SculptBrushShape shape, int passes, SculptBrushUndo.Recorder undo) {
        for (int pass = 0; pass < passes; pass++) {
            Map<BlockPos, BlockState> snapshot = new HashMap<>();
            for (int x = -radius; x <= radius; x++)
                for (int y = -radius; y <= radius; y++)
                    for (int z = -radius; z <= radius; z++) {
                        if (!inside(x, y, z, radius, shape)) continue;
                        BlockPos pos = center.offset(x, y, z);
                        if (level.isInWorldBounds(pos)) snapshot.put(pos.immutable(), level.getBlockState(pos));
                    }

            Map<BlockPos, BlockState> changes = new HashMap<>();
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
                if (majority != entry.getValue() && !majority.hasBlockEntity()) changes.put(pos, majority);
            }
            changes.forEach((pos, state) -> {
                undo.capture(level, pos);
                level.setBlock(pos, state, 3);
            });
        }
    }
}
