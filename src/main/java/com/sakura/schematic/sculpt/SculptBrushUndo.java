package com.sakura.schematic.sculpt;

import com.mojang.brigadier.Command;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.ArrayDeque;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.UUID;

@Mod.EventBusSubscriber(modid = "sakura_schematic", bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class SculptBrushUndo {
    private static final int MAX_HISTORY = 10;
    private static final int MAX_BLOCKS_PER_ACTION = 100_000;
    private static final Map<UUID, ArrayDeque<Snapshot>> HISTORY = new java.util.HashMap<>();

    private SculptBrushUndo() {}

    public static final class Recorder {
        private final LinkedHashMap<BlockPos, BlockState> before = new LinkedHashMap<>();
        private boolean overflow;

        public void capture(Level level, BlockPos pos) {
            if (overflow || before.containsKey(pos)) return;
            if (before.size() >= MAX_BLOCKS_PER_ACTION) {
                overflow = true;
                before.clear();
                return;
            }
            before.put(pos.immutable(), level.getBlockState(pos));
        }
    }

    public static void finish(ServerPlayer player, Recorder recorder) {
        if (recorder.overflow) {
            player.sendSystemMessage(Component.literal("§eSakura: слишком большая операция — Undo для неё не сохранён (лимит 100 000 блоков)."));
            return;
        }
        if (recorder.before.isEmpty()) return;
        ArrayDeque<Snapshot> stack = HISTORY.computeIfAbsent(player.getUUID(), id -> new ArrayDeque<>());
        stack.addLast(new Snapshot(player.serverLevel().dimension(), Map.copyOf(recorder.before)));
        while (stack.size() > MAX_HISTORY) stack.removeFirst();
    }

    @SubscribeEvent
    public static void registerCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("sakura")
                .then(Commands.literal("undo")
                        .executes(context -> undo(context.getSource().getPlayerOrException()))));
    }

    private static int undo(ServerPlayer player) {
        ArrayDeque<Snapshot> stack = HISTORY.get(player.getUUID());
        if (stack == null || stack.isEmpty()) {
            player.sendSystemMessage(Component.literal("§eSakura: нечего отменять."));
            return 0;
        }
        Snapshot snapshot = stack.peekLast();
        if (!snapshot.dimension.equals(player.serverLevel().dimension())) {
            player.sendSystemMessage(Component.literal("§cSakura: отмена доступна только в том измерении, где была выполнена кисть."));
            return 0;
        }
        stack.removeLast();
        snapshot.before.forEach((pos, state) -> {
            if (player.serverLevel().isInWorldBounds(pos)) {
                player.serverLevel().setBlock(pos, state, 3);
            }
        });
        player.sendSystemMessage(Component.literal("§aSakura: отменено изменений блоков: " + snapshot.before.size()));
        return Command.SINGLE_SUCCESS;
    }

    private record Snapshot(ResourceKey<Level> dimension, Map<BlockPos, BlockState> before) {}
}
