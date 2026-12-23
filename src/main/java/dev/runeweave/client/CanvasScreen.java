package dev.runeweave.client;

import dev.runeweave.core.Hex;
import dev.runeweave.core.Rune;
import dev.runeweave.game.Casting;
import dev.runeweave.game.Net;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Холст: тяните мышью по точкам, каждая руна добавляется в цепочку заклинания. */
public class CanvasScreen extends Screen {
    private static final float SIZE = 18;
    private static final int[] COLORS = {0xFF7FE3FF, 0xFFC89BFF, 0xFF9CFF9C, 0xFFFFD27F, 0xFFFF9CB4};

    private final List<Hex.Point> current = new ArrayList<>();
    private int panelX;
    private int canvasBottom;
    private int scroll;

    public CanvasScreen() {
        super(Component.translatable("runeweave.canvas"));
    }

    @Override
    protected void init() {
        panelX = width - Math.min(150, width / 3);
        canvasBottom = height - 50;
        int w = (width - 16) / 3;
        button("Сотворить", 0, 0, w, () -> {
            submit(false);
            onClose();
        });
        button("В табличку", 1, 0, w, () -> submit(true));
        button("Гримуар", 2, 0, w, () -> minecraft.setScreen(new CodexScreen(this)));
        button("Убрать руну", 0, 1, w, () -> {
            if (!ClientState.draft.isEmpty()) ClientState.draft.remove(ClientState.draft.size() - 1);
        });
        button("Чистый холст", 1, 1, w, () -> ClientState.draft.replaceAll(
                d -> new ClientState.Drawn(d.signature(), null)));
        button("Стереть всё", 2, 1, w, () -> ClientState.draft.clear());
    }

    private void button(String text, int column, int row, int w, Runnable action) {
        addRenderableWidget(Button.builder(Component.literal(text), b -> action.run())
                .bounds(4 + column * (w + 4), height - 46 + row * 22, w, 20)
                .build());
    }

    private void submit(boolean save) {
        List<String> program = ClientState.draft.stream().map(ClientState.Drawn::signature).toList();
        if (save || !program.isEmpty()) PacketDistributor.sendToServer(new Net.Submit(program, save));
    }

    private float originX() {
        return panelX / 2f;
    }

    private float originY() {
        return canvasBottom / 2f;
    }

    /** Ближайшая к курсору точка сетки или null. */
    private Hex.Point pointAt(double mx, double my, float reach) {
        int row = (int) Math.round((my - originY()) / (SIZE * 0.866f));
        Hex.Point best = null;
        double bestDistance = reach * reach;
        for (int r = row - 1; r <= row + 1; r++) {
            int column = (int) Math.round((mx - originX()) / SIZE - r / 2.0);
            for (int q = column - 1; q <= column + 1; q++) {
                Hex.Point p = new Hex.Point(q, r);
                double dx = Draw.x(p, originX(), SIZE) - mx;
                double dy = Draw.y(p, originY(), SIZE) - my;
                double distance = dx * dx + dy * dy;
                if (distance < bestDistance) {
                    bestDistance = distance;
                    best = p;
                }
            }
        }
        return best;
    }

    private Set<Hex.Point> occupied() {
        Set<Hex.Point> out = new HashSet<>();
        for (ClientState.Drawn d : ClientState.draft) {
            if (d.path() != null) out.addAll(d.path());
        }
        return out;
    }

    private boolean onCanvas(double mx, double my) {
        return mx >= 0 && mx < panelX - 4 && my >= 16 && my < canvasBottom;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (button == 0 && onCanvas(mx, my) && ClientState.draft.size() < Casting.MAX_PROGRAM) {
            Hex.Point p = pointAt(mx, my, SIZE * 0.6f);
            if (p != null && !occupied().contains(p)) {
                current.clear();
                current.add(p);
                return true;
            }
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseDragged(double mx, double my, int button, double dx, double dy) {
        if (current.isEmpty()) return super.mouseDragged(mx, my, button, dx, dy);
        if (!onCanvas(mx, my)) return true;
        Hex.Point next = pointAt(mx, my, SIZE * 0.55f);
        if (next == null) return true;
        Hex.Point last = current.get(current.size() - 1);
        if (last.directionTo(next) < 0) return true;
        if (current.size() > 1 && current.get(current.size() - 2).equals(next)) {
            current.remove(current.size() - 1); // шаг назад стирает ребро
        } else if (current.size() < 100 && !Hex.usesEdge(current, last, next) && !occupied().contains(next)) {
            current.add(next);
        }
        return true;
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        if (current.isEmpty()) return super.mouseReleased(mx, my, button);
        if (current.size() >= 3) {
            ClientState.draft.add(new ClientState.Drawn(Hex.signature(current), List.copyOf(current)));
            scroll = Integer.MAX_VALUE;
        }
        current.clear();
        return true;
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double scrollX, double scrollY) {
        scroll = Math.max(0, scroll - (int) Math.signum(scrollY) * 2);
        return true;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        drawGrid(g, mouseX, mouseY);

        Hex.Point previousEnd = null;
        for (int i = 0; i < ClientState.draft.size(); i++) {
            List<Hex.Point> path = ClientState.draft.get(i).path();
            if (path == null) {
                previousEnd = null;
                continue;
            }
            if (previousEnd != null) {
                // связь между соседними рунами цепочки
                Draw.line(g, Draw.x(previousEnd, originX(), SIZE), Draw.y(previousEnd, originY(), SIZE),
                        Draw.x(path.get(0), originX(), SIZE), Draw.y(path.get(0), originY(), SIZE), 1, 0x60FFFFFF);
            }
            Draw.path(g, path, originX(), originY(), SIZE, COLORS[i % COLORS.length]);
            previousEnd = path.get(path.size() - 1);
        }
        if (!current.isEmpty()) Draw.path(g, current, originX(), originY(), SIZE, 0xFFFFFF80);

        String name = current.size() >= 3 ? Rune.describe(Hex.signature(current)) : "";
        g.drawString(font, "Мана: " + (int) ClientState.mana, 6, 5, 0xFF7FE3FF);
        g.drawCenteredString(font, name, panelX / 2, 5, 0xFFFFFF80);
        drawChain(g);
    }

    private void drawGrid(GuiGraphics g, int mouseX, int mouseY) {
        int rows = (int) (canvasBottom / (SIZE * 0.866f)) / 2 + 1;
        int columns = (int) (panelX / SIZE) / 2 + 1;
        for (int r = -rows; r <= rows; r++) {
            for (int q = -columns - rows; q <= columns + rows; q++) {
                Hex.Point p = new Hex.Point(q, r);
                int x = Math.round(Draw.x(p, originX(), SIZE));
                int y = Math.round(Draw.y(p, originY(), SIZE));
                if (!onCanvas(x, y)) continue;
                boolean near = Math.hypot(x - mouseX, y - mouseY) < SIZE * 2;
                g.fill(x - 1, y - 1, x + 1, y + 1, near ? 0xFFDDDDFF : 0x70AAAACC);
            }
        }
    }

    private void drawChain(GuiGraphics g) {
        g.fill(panelX - 4, 0, width, canvasBottom, 0xA0000000);
        g.drawString(font, "Заклинание", panelX, 5, 0xFFFFD27F);
        int rows = Math.max(1, (canvasBottom - 20) / 10);
        scroll = Math.min(scroll, Math.max(0, ClientState.draft.size() - rows));
        int depth = 0;
        for (int i = 0; i < ClientState.draft.size(); i++) {
            String signature = ClientState.draft.get(i).signature();
            Rune rune = Rune.find(signature);
            if (rune == Rune.CLOSE) depth = Math.max(0, depth - 1);
            int row = i - scroll;
            if (row >= 0 && row < rows) {
                boolean known = rune != null || Rune.number(signature) != null;
                String line = (i + 1) + ". " + "  ".repeat(Math.min(depth, 4)) + Rune.describe(signature);
                g.drawString(font, font.plainSubstrByWidth(line, width - panelX - 2), panelX, 18 + row * 10,
                        known ? COLORS[i % COLORS.length] : 0xFFFF5555);
            }
            if (rune == Rune.OPEN) depth++;
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
