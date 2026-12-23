package dev.runeweave.client;

import dev.runeweave.core.Hex;
import dev.runeweave.core.Knowledge;
import dev.runeweave.core.Preview;
import dev.runeweave.core.Rune;
import dev.runeweave.game.Casting;
import dev.runeweave.game.Net;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Холст: руны чертятся по точкам в любом порядке, справа цепочка заклинания и её проверка. */
public class CanvasScreen extends Screen {
    private static final float SIZE = 20;
    private static final int ROW = 14;

    private final List<Hex.Point> current = new ArrayList<>();
    private boolean extending;
    private int panelX;
    private int canvasBottom;
    private int statusTop;
    private int scroll;
    private EditBox numberBox;

    // результат пробного прогона, пересчитывается только при изменении цепочки
    private List<String> checked;
    private final List<String> after = new ArrayList<>();
    private Preview.Report report;
    private int errorAt = -1;

    public CanvasScreen() {
        super(Component.translatable("runeweave.canvas"));
    }

    @Override
    protected void init() {
        panelX = width - Math.max(130, Math.min(180, width * 36 / 100));
        canvasBottom = height - 50;
        statusTop = canvasBottom - 66;
        int w = (width - 20) / 4;
        numberBox = new EditBox(font, 5, height - 45, w / 2 - 2, 18, Component.literal("Число"));
        numberBox.setMaxLength(10);
        numberBox.setFilter(s -> s.matches("-?\\d{0,6}(\\.\\d{0,3})?"));
        addRenderableWidget(numberBox);
        addRenderableWidget(Button.builder(Component.literal("+ число"), b -> addNumber())
                .bounds(4 + w / 2 + 1, height - 46, w - w / 2 - 1, 20).build());
        button("Отменить", 1, 0, w, () -> removeLast());
        button("Чистый холст", 2, 0, w, () -> ClientState.draft.replaceAll(
                d -> new ClientState.Drawn(d.signature(), null)));
        button("Стереть всё", 3, 0, w, () -> ClientState.draft.clear());
        button("✦ Сотворить", 0, 1, w, () -> {
            submit(false);
            onClose();
        });
        button("В табличку", 1, 1, w, () -> submit(true));
        button("Гримуар", 2, 1, w, () -> minecraft.setScreen(new CodexScreen(this, ClientKnowledge.unlockedAll())));
        button("Закрыть", 3, 1, w, this::onClose);
    }

    private void button(String text, int column, int row, int w, Runnable action) {
        addRenderableWidget(Button.builder(Component.literal(text), b -> action.run())
                .bounds(4 + column * (w + 4), height - 46 + row * 22, w, 20)
                .build());
    }

    private void addNumber() {
        String token = Rune.NUMBER_PREFIX + numberBox.getValue();
        if (Rune.number(token) == null) return;
        ClientState.add(token);
        numberBox.setValue("");
        scroll = Integer.MAX_VALUE;
        chime(1.2f);
    }

    private void removeLast() {
        if (!ClientState.draft.isEmpty()) ClientState.draft.remove(ClientState.draft.size() - 1);
    }

    private void chime(float pitch) {
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.AMETHYST_BLOCK_CHIME, pitch));
    }

    private List<String> program() {
        return ClientState.draft.stream().map(ClientState.Drawn::signature).toList();
    }

    private void submit(boolean save) {
        List<String> program = program();
        if (save || !program.isEmpty()) PacketDistributor.sendToServer(new Net.Submit(program, save));
    }

    private void check() {
        List<String> program = program();
        if (program.equals(checked)) return;
        checked = program;
        after.clear();
        errorAt = -1;
        for (int i = 0; i < program.size(); i++) {
            Preview.Report step = Preview.run(program.subList(0, i + 1));
            boolean failed = step.error() != null && !step.error().equals("unclosed");
            if (failed && errorAt < 0) errorAt = i;
            after.add(step.stack().isEmpty() ? "пусто" : String.join(", ", step.stack()));
        }
        report = Preview.run(program);
    }

    // ---------- сетка ----------

    private float originX() {
        return panelX / 2f;
    }

    private float originY() {
        return (canvasBottom + 18) / 2f;
    }

    private boolean onCanvas(double mx, double my) {
        return mx >= 6 && mx < panelX - 8 && my >= 24 && my < canvasBottom - 6;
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

    /** Номер нарисованной руны, занимающей точку, или -1. */
    private int owner(Hex.Point p) {
        for (int i = 0; i < ClientState.draft.size(); i++) {
            List<List<Hex.Point>> strokes = ClientState.draft.get(i).strokes();
            if (strokes != null && strokes.stream().anyMatch(s -> s.contains(p))) return i;
        }
        return -1;
    }

    private boolean free(Hex.Point p) {
        int owner = owner(p);
        return owner < 0 || (extending && owner == ClientState.draft.size() - 1);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (onCanvas(mx, my)) {
            if (button == 1) {
                removeLast();
                return true;
            }
            Hex.Point p = pointAt(mx, my, SIZE * 0.6f);
            if (button == 0 && p != null && ClientState.draft.size() < Casting.MAX_PROGRAM) {
                int owner = owner(p);
                // с точки последней руны - дорисовываем её, со свободной - начинаем новую
                if (owner < 0 || owner == ClientState.draft.size() - 1) {
                    extending = owner >= 0;
                    numberBox.setFocused(false);
                    setFocused(null);
                    current.clear();
                    current.add(p);
                }
                return true;
            }
        }
        int row = (int) Math.floor((my - 20) / ROW);
        if (button == 1 && mx >= panelX && row >= 0 && my < statusTop && row + scroll < ClientState.draft.size()) {
            ClientState.draft.remove(row + scroll);
            return true;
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
        } else if (current.size() < 100 && free(next)) {
            current.add(next);
        }
        return true;
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        if (current.isEmpty()) return super.mouseReleased(mx, my, button);
        if (current.size() >= 2) {
            List<List<Hex.Point>> strokes = new ArrayList<>();
            int last = ClientState.draft.size() - 1;
            if (extending) strokes.addAll(ClientState.draft.remove(last).strokes());
            strokes.add(List.copyOf(current));
            ClientState.Drawn drawn = ClientState.Drawn.of(strokes);
            ClientState.draft.add(drawn);
            scroll = Integer.MAX_VALUE;
            chime(Rune.find(drawn.signature()) == null ? 0.7f : 1.5f);
        }
        current.clear();
        return true;
    }

    @Override
    public boolean keyPressed(int key, int scan, int modifiers) {
        if ((key == 257 || key == 335) && numberBox.isFocused()) {
            addNumber();
            return true;
        }
        return super.keyPressed(key, scan, modifiers);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double scrollX, double scrollY) {
        scroll = Math.max(0, scroll - (int) Math.signum(scrollY) * 2);
        return true;
    }

    // ---------- отрисовка ----------

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        g.fillGradient(0, 0, width, height, 0xB0100820, 0xD0050310);
        Draw.frame(g, 3, 3, panelX - 5, canvasBottom);
        Draw.frame(g, panelX - 2, 3, width - 3, canvasBottom);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        check();
        long time = System.currentTimeMillis();
        drawGrid(g, mouseX, mouseY, time);

        Hex.Point previousEnd = null;
        for (int i = 0; i < ClientState.draft.size(); i++) {
            ClientState.Drawn drawn = ClientState.draft.get(i);
            if (drawn.strokes() == null) continue;
            Hex.Point start = drawn.strokes().get(0).get(0);
            if (previousEnd != null) {
                float x1 = Draw.x(previousEnd, originX(), SIZE), y1 = Draw.y(previousEnd, originY(), SIZE);
                float x2 = Draw.x(start, originX(), SIZE), y2 = Draw.y(start, originY(), SIZE);
                Draw.line(g, x1, y1, x2, y2, 1, 0x50FFFFFF);
                float t = (time % 1200) / 1200f; // искра бежит по связи от руны к руне
                Draw.dot(g, x1 + (x2 - x1) * t, y1 + (y2 - y1) * t, 2, Draw.GOLD);
            }
            Draw.glow(g, drawn.strokes(), originX(), originY(), SIZE, Draw.color(drawn.signature()));
            g.drawString(font, String.valueOf(i + 1),
                    (int) Draw.x(start, originX(), SIZE) + 3, (int) Draw.y(start, originY(), SIZE) - 10, 0xFFFFFFFF);
            List<Hex.Point> lastStroke = drawn.strokes().get(drawn.strokes().size() - 1);
            previousEnd = lastStroke.get(lastStroke.size() - 1);
        }
        if (!current.isEmpty()) {
            Draw.glow(g, List.of(current), originX(), originY(), SIZE, 0xFFFFFF80);
            Hex.Point tip = current.get(current.size() - 1);
            Draw.line(g, Draw.x(tip, originX(), SIZE), Draw.y(tip, originY(), SIZE), mouseX, mouseY, 1, 0x80FFFF80);
        }

        drawHeader(g);
        drawChain(g, mouseX, mouseY);
        drawStatus(g);
        drawTooltip(g, mouseX, mouseY);
    }

    private void drawHeader(GuiGraphics g) {
        int barWidth = Math.min(90, panelX / 3);
        g.fill(8, 9, 8 + barWidth, 17, 0xFF1C1838);
        int filled = (int) (barWidth * Math.min(1, ClientState.mana / ClientState.maxMana));
        g.fillGradient(8, 9, 8 + filled, 17, 0xFF8FF0FF, 0xFF3A6FD8);
        g.renderOutline(7, 8, barWidth + 2, 10, 0xFF6B4FA8);
        g.drawString(font, String.valueOf((int) ClientState.mana), barWidth + 13, 9, 0xFF7FE3FF);

        String name = "";
        int tint = 0xFFFFFF80;
        if (!current.isEmpty() && current.size() >= 2) {
            List<List<Hex.Point>> strokes = new ArrayList<>();
            if (extending) strokes.addAll(ClientState.draft.get(ClientState.draft.size() - 1).strokes());
            strokes.add(current);
            Rune rune = Rune.match(strokes);
            name = rune == null ? "…" : ClientKnowledge.name(rune.signature);
            if (rune != null) tint = Draw.color(rune);
        } else if (ClientState.draft.isEmpty()) {
            name = "Тяните мышью по точкам";
            tint = 0x80FFFFFF;
        }
        g.drawString(font, name, panelX - 12 - font.width(name), 9, tint);
    }

    private void drawGrid(GuiGraphics g, int mouseX, int mouseY, long time) {
        int rows = (int) (canvasBottom / (SIZE * 0.866f)) / 2 + 2;
        int columns = (int) (panelX / SIZE) / 2 + 2;
        for (int r = -rows; r <= rows; r++) {
            for (int q = -columns - rows; q <= columns + rows; q++) {
                Hex.Point p = new Hex.Point(q, r);
                float x = Draw.x(p, originX(), SIZE);
                float y = Draw.y(p, originY(), SIZE);
                if (!onCanvas(x, y)) continue;
                double distance = Math.hypot(x - mouseX, y - mouseY);
                if (distance < SIZE * 2.2) {
                    int light = (int) (255 * (1 - distance / (SIZE * 2.2)));
                    Draw.dot(g, x, y, distance < SIZE * 0.6 ? 3 : 2, Draw.alpha(0xC8B8FF, 80 + light * 175 / 255));
                } else {
                    int twinkle = (int) (30 * Math.sin(time / 700.0 + q * 1.7 + r * 2.9));
                    Draw.dot(g, x, y, 1, Draw.alpha(0x9C8CD0, 90 + twinkle));
                }
            }
        }
    }

    private int rows() {
        return Math.max(1, (statusTop - 22) / ROW);
    }

    private void drawChain(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(font, "Заклинание", panelX + 4, 8, Draw.GOLD);
        scroll = Math.min(scroll, Math.max(0, ClientState.draft.size() - rows()));
        int depth = 0;
        for (int i = 0; i < ClientState.draft.size(); i++) {
            String token = ClientState.draft.get(i).signature();
            Rune rune = Rune.find(token);
            if (rune == Rune.CLOSE) depth = Math.max(0, depth - 1);
            int row = i - scroll;
            if (row >= 0 && row < rows()) {
                int y = 20 + row * ROW;
                if (i == errorAt) g.fill(panelX, y, width - 5, y + ROW, 0x60FF3030);
                else if (mouseX >= panelX && mouseY >= y && mouseY < y + ROW) g.fill(panelX, y, width - 5, y + ROW, 0x30FFFFFF);
                int x = panelX + 2 + Math.min(depth, 4) * 6;
                Draw.token(g, font, token, x + 7, y + 7);
                String text = token.equals("?") ? "пока не руна" : ClientKnowledge.name(token);
                g.drawString(font, font.plainSubstrByWidth(text, width - x - 22), x + 16, y + 3, Draw.color(token));
            }
            if (rune == Rune.OPEN) depth++;
        }
    }

    private void drawStatus(GuiGraphics g) {
        g.fill(panelX, statusTop, width - 5, statusTop + 1, 0xFF6B4FA8);
        int w = width - panelX - 10;
        String text;
        int tint;
        if (ClientState.draft.isEmpty()) {
            text = "Сначала данные, потом действие. Пример: Я, число 60, Ночной взор";
            tint = 0xFFAAAAAA;
        } else if (!ClientKnowledge.unlockedAll()
                && Knowledge.firstUnknown(program(), ClientState.known) >= 0) {
            text = "✖ " + (Knowledge.firstUnknown(program(), ClientState.known) + 1) + ". руна не изучена";
            tint = 0xFFFF8080;
        } else if (report.error() != null) {
            text = "✖ " + (errorAt >= 0 ? (errorAt + 1) + ". " : "") + report.failedRune() + ": "
                    + Component.translatable("runeweave.error." + report.error()).getString();
            Rune rune = errorAt >= 0 ? Rune.find(ClientState.draft.get(errorAt).signature()) : null;
            if (rune != null && !rune.stack.isEmpty()) text += ". Стек руны: " + rune.stack;
            tint = 0xFFFF8080;
        } else {
            text = "✔ Мана ≈ " + (int) Math.ceil(report.cost()) + ". Останется: "
                    + (report.stack().isEmpty() ? "пусто" : String.join(", ", report.stack()));
            tint = report.cost() > ClientState.mana ? 0xFFFFB060 : 0xFF9CFF9C;
        }
        var lines = font.split(Component.literal(text), w);
        for (int i = 0; i < Math.min(6, lines.size()); i++) {
            g.drawString(font, lines.get(i), panelX + 4, statusTop + 5 + i * 10, tint);
        }
    }

    private void drawTooltip(GuiGraphics g, int mouseX, int mouseY) {
        if (!current.isEmpty()) return;
        int index = -1;
        if (mouseX >= panelX && mouseY >= 20 && mouseY < statusTop) {
            int row = (mouseY - 20) / ROW;
            if (row < rows() && row + scroll < ClientState.draft.size()) index = row + scroll;
        } else if (onCanvas(mouseX, mouseY)) {
            Hex.Point p = pointAt(mouseX, mouseY, SIZE * 0.5f);
            if (p != null) index = owner(p);
        }
        if (index < 0 || index >= after.size()) return;
        String token = ClientState.draft.get(index).signature();
        Rune rune = Rune.find(token);
        String title = (index + 1) + ". " + (token.equals("?") ? "Пока не руна" : ClientKnowledge.name(token));
        List<String> text = new ArrayList<>();
        text.add(title);
        if (rune != null && !ClientKnowledge.knows(rune)) {
            text.add("Найдите свиток, чтобы изучить её");
        } else if (rune != null) {
            if (!rune.stack.isEmpty()) text.add("Стек: " + rune.stack);
            text.add(rune.hint);
        } else if (token.equals("?")) {
            text.add("Дорисуйте: начните линию с любой точки этой фигуры");
        }
        text.add("После неё на стеке: " + after.get(index));
        text.add("ПКМ по строке списка - удалить");
        g.renderTooltip(font, text.stream()
                .flatMap(s -> font.split(Component.literal(s), 170).stream()).toList(), mouseX, mouseY);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
