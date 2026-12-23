package dev.runeweave.client;

import dev.runeweave.core.Examples;
import dev.runeweave.core.Rune;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

/** Листок с заклинанием. */
final class NoteScreen extends Screen {
    private static final int W = 220;
    private final Examples.Example example;
    private int first;

    NoteScreen(Examples.Example example) {
        super(Component.literal(example.title()));
        this.example = example;
    }

    private int left() {
        return (width - W) / 2;
    }

    @Override
    protected void init() {
        addRenderableWidget(Button.builder(Component.literal("Переписать на холст"), b -> {
            ClientState.load(example.program(), java.util.List.of());
            minecraft.setScreen(new CanvasScreen());
        }).bounds(left(), height - 26, W / 2 - 2, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Закрыть"), b -> onClose())
                .bounds(left() + W / 2 + 2, height - 26, W / 2 - 2, 20).build());
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        g.fillGradient(0, 0, width, height, 0xA0100820, 0xC0050310);
        g.fill(left() - 6, 6, left() + W + 6, height - 30, 0xFFF6E8C4);
        g.renderOutline(left() - 6, 6, W + 12, height - 36, 0xFF9A6FD0);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        int x = left();
        g.drawString(font, example.title(), x, 12, 0xFF5A2A90, false);
        int y = 24;
        for (var line : font.split(Component.literal(example.text()), W)) {
            g.drawString(font, line, x, y, 0xFF4A3A2A, false);
            y += 9;
        }
        // узоры по порядку
        int cell = Math.min(34, W / example.program().size());
        y += 4;
        for (int i = 0; i < example.program().size(); i++) {
            String token = example.program().get(i);
            int cx = x + i * cell + cell / 2;
            Rune rune = Rune.find(token);
            if (rune != null) Draw.icon(g, rune.signature, cx, y + cell / 2f, cell - 6, 0xFF5A2A90);
            else g.drawString(font, token.substring(1), cx - font.width(token.substring(1)) / 2,
                    y + cell / 2 - 4, 0xFF2A7A3A, false);
        }
        y += cell + 6;
        for (int i = first; i < example.program().size() && y < height - 40; i++, y += 10) {
            String token = example.program().get(i);
            Rune rune = Rune.find(token);
            boolean locked = rune != null && !ClientKnowledge.knows(rune);
            g.drawString(font, (i + 1) + ". " + Rune.describe(token) + (locked ? " (не изучена)" : ""),
                    x, y, locked ? 0xFFB03030 : 0xFF2A1A40, false);
        }
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double scrollX, double scrollY) {
        first = Math.max(0, Math.min(example.program().size() - 1, first - (int) Math.signum(scrollY)));
        return true;
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
