package com.sakura.schematic.client;

import com.sakura.schematic.format.SchematicData;
import com.sakura.schematic.format.SchematicLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionException;
import java.util.stream.Stream;

/** In-game browser for schematic files in the instance's schematics directory. */
public final class SchematicLibraryScreen extends Screen {
    private static final int PAGE_SIZE = 7;
    private final Path directory;
    private List<Path> files = List.of();
    private int page;
    private String status = "Place .schem, .schematic or .litematic files in this folder.";

    public SchematicLibraryScreen() {
        super(Component.literal("Sakura Schematic"));
        directory = Minecraft.getInstance().gameDirectory.toPath().resolve("schematics");
    }

    @Override
    protected void init() {
        super.init();
        refreshFiles();
        int center = width / 2;
        addRenderableWidget(Button.builder(Component.literal("Refresh"), button -> refreshFiles())
            .bounds(center - 154, height - 30, 96, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Previous"), button -> {
            if (page > 0) { page--; rebuildFileButtons(); }
        }).bounds(center - 52, height - 30, 96, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Next"), button -> {
            if ((page + 1) * PAGE_SIZE < files.size()) { page++; rebuildFileButtons(); }
        }).bounds(center + 50, height - 30, 96, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Close"), button -> onClose())
            .bounds(center - 50, height - 6, 100, 20).build());
        rebuildFileButtons();
    }

    private int heightMinusThirty() { return height - 30; }
    private static int thirty() { return 30; }

    private void refreshFiles() {
        try {
            Files.createDirectories(directory);
            try (Stream<Path> stream = Files.list(directory)) {
                files = stream.filter(Files::isRegularFile)
                    .filter(SchematicLibraryScreen::isSupported)
                    .sorted(Comparator.comparing(path -> path.getFileName().toString().toLowerCase(Locale.ROOT)))
                    .toList();
            }
            page = 0;
            status = files.isEmpty()
                ? "No schematic files found. Copy one into the schematics folder."
                : "Found " + files.size() + " schematic file(s).";
            if (minecraft != null && !widgets.isEmpty()) rebuildFileButtons();
        } catch (IOException exception) {
            files = List.of();
            status = "Cannot read schematics folder: " + exception.getMessage();
        }
    }

    private static boolean isSupported(Path path) {
        String name = path.getFileName().toString().toLowerCase(Locale.ROOT);
        return name.endsWith(".schem") || name.endsWith(".schematic") || name.endsWith(".litematic");
    }

    private void rebuildFileButtons() {
        clearWidgets();
        int center = width / 2;
        addRenderableWidget(Button.builder(Component.literal("Refresh"), button -> refreshFiles())
            .bounds(center - 154, height - 30, 96, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Previous"), button -> {
            if (page > 0) { page--; rebuildFileButtons(); }
        }).bounds(center - 52, height - 30, 96, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Next"), button -> {
            if ((page + 1) * PAGE_SIZE < files.size()) { page++; rebuildFileButtons(); }
        }).bounds(center + 50, height - 30, 96, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Close"), button -> onClose())
            .bounds(center - 50, height - 6, 100, 20).build());

        int start = page * PAGE_SIZE;
        int end = Math.min(files.size(), start + PAGE_SIZE);
        for (int i = start; i < end; i++) {
            Path file = files.get(i);
            String name = file.getFileName().toString();
            addRenderableWidget(Button.builder(Component.literal(name), button -> loadFile(file))
                .bounds(center - 150, 58 + (i - start) * 30, 300, 22).build());
        }
    }

    private void loadFile(Path file) {
        status = "Loading " + file.getFileName() + "...";
        for (var widget : renderables) {
            if (widget instanceof Button button) button.active = false;
        }
        CompletableFuture.supplyAsync(() -> {
            try {
                return SchematicLoader.load(file);
            } catch (IOException | RuntimeException exception) {
                throw new CompletionException(exception);
            }
        }).whenComplete((data, error) -> Minecraft.getInstance().execute(() -> {
            if (error != null) {
                Throwable cause = error.getCause() == null ? error : error.getCause();
                status = "Load failed: " + cause.getMessage();
                for (var widget : renderables) {
                    if (widget instanceof Button button) button.active = true;
                }
                return;
            }
            SchematicSession.load(data, file);
            Minecraft.getInstance().setScreen(null);
        }));
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        renderBackground(graphics);
        graphics.drawCenteredString(font, title, width / 2, 18, 0xFFFFFF);
        graphics.drawCenteredString(font, directory.toString(), width / 2, 34, 0xA0A0A0);
        super.render(graphics, mouseX, mouseY, partialTick);
        graphics.drawCenteredString(font, Component.literal(status), width / 2, height - 54, 0xFFFFFF);
        graphics.drawCenteredString(font,
            Component.literal("Page " + (page + 1) + " / " + Math.max(1, (files.size() + PAGE_SIZE - 1) / PAGE_SIZE)),
            width / 2, height - 43, 0xB0B0B0);
    }
}
