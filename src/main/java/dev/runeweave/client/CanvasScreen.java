package dev.runeweave.client;

import dev.runeweave.core.Hex;
import dev.runeweave.core.Knowledge;
import dev.runeweave.core.Layout;
import dev.runeweave.core.Preview;
import dev.runeweave.core.Rune;
import dev.runeweave.core.SpellText;
import dev.runeweave.game.Casting;
import dev.runeweave.game.Content;
import dev.runeweave.game.Net;
import dev.runeweave.game.SpellData;
import dev.runeweave.game.StaffItem;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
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
    private Preview.Report report;
    private int errorAt = -1;

    public CanvasScreen() {
        super(Component.translatable("runeweave.canvas"));
    }

    @Override
    protected void init() {
        panelX = width - Math.max(130, Math.min(180, width * 36 / 100));
        canvasBottom = height - 72;
        statusTop = canvasBottom - 62;
        int w = (width - 20) / 4;
        numberBox = new EditBox(font, 5, height - 67, w / 2 - 2, 18, Component.literal("Число"));
        numberBox.setMaxLength(10);
        numberBox.setFilter(s -> s.matches("-?\\d{0,6}(\\.\\d{0,3})?"));
        addRenderableWidget(numberBox);
        addRenderableWidget(Button.builder(Component.literal("+ число"), b -> addNumber())
                .bounds(4 + w / 2 + 1, height - 68, w - w / 2 - 1, 20).build());
        button("Отменить", 1, 0, w, ClientState::undo);
        button("Вернуть", 2, 0, w, ClientState::redo);
        button("Разложить", 3, 0, w, this::arrange);
        button("Копировать", 0, 1, w, this::copy);
        button("Вставить", 1, 1, w, this::paste);
        button("Из предмета", 2, 1, w, this::fromItem);
        button("Стереть всё", 3, 1, w, ClientState::clear);
        button("✦ Сотворить", 0, 2, w, () -> {
            submit(Net.CAST);
            onClose();
        });
        button("В предмет", 1, 2, w, () -> submit(Net.SAVE));
        button("Гримуар", 2, 2, w, () -> minecraft.setScreen(new CodexScreen(this, ClientKnowledge.unlockedAll())));
        button("Прервать чары", 3, 2, w, () -> submit(Net.STOP));
        addRenderableWidget(Button.builder(Component.literal("<"), b -> turn(-1))
                .bounds(8, canvasBottom - 20, 18, 16).build());
        addRenderableWidget(Button.builder(Component.literal(">"), b -> turn(1))
                .bounds(84, canvasBottom - 20, 18, 16).build());
    }

    private void button(String text, int column, int row, int w, Runnable action) {
        addRenderableWidget(Button.builder(Component.literal(text), b -> {
                    action.run();
                    setFocused(null);
                })
                .bounds(4 + column * (w + 4), height - 68 + row * 22, w, 20)
                .build());
    }

    private void turn(int by) {
        int last = 0;
        for (ClientState.Drawn d : ClientState.draft) last = Math.max(last, d.page() + 1);
        // дальше последней занятой можно открыть только одну чистую страницу
        ClientState.page = Math.max(0, Math.min(Math.min(last, Layout.MAX_PAGES - 1), ClientState.page + by));
        ClientState.cursor = -1;
        current.clear();
    }

    private void addNumber() {
        String token = Rune.NUMBER_PREFIX + numberBox.getValue();
        if (Rune.number(token) == null) return;
        ClientState.add(token);
        numberBox.setValue("");
        follow();
        chime(1.2f);
    }

    /** Прокручивает список к выбранному элементу или в конец. */
    private void follow() {
        scroll = ClientState.cursor < 0 ? Integer.MAX_VALUE : Math.max(0, ClientState.cursor - rows() / 2);
    }

    private void chime(float pitch) {
        minecraft.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.AMETHYST_BLOCK_CHIME, pitch));
    }

    private void note(String text) {
        if (minecraft.player != null) minecraft.player.displayClientMessage(Component.literal(text), true);
    }

    private void submit(int mode) {
        List<String> program = ClientState.program();
        if (mode == Net.CAST && program.isEmpty()) return;
        List<String> layout = mode == Net.SAVE ? ClientState.layout() : List.of();
        PacketDistributor.sendToServer(new Net.Submit(mode == Net.STOP ? List.of() : program, layout, mode));
    }

    private void copy() {
        String text = SpellText.write(ClientState.draft.stream()
                .map(d -> new SpellText.Token(d.signature(), Math.max(0, d.page()))).toList());
        minecraft.keyboardHandler.setClipboard(text);
        note("Заклинание скопировано");
    }

    private void paste() {
        List<SpellText.Token> tokens = SpellText.read(minecraft.keyboardHandler.getClipboard(), ClientState.MAX_SIZE);
        if (tokens == null || tokens.isEmpty()) {
            note("В буфере нет заклинания");
            return;
        }
        ClientState.load(tokens.stream().map(SpellText.Token::signature).toList(),
                tokens.stream().map(t -> Integer.toString(t.page())).toList());
        scroll = 0;
    }

    private void fromItem() {
        if (minecraft.player == null) return;
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack stack = minecraft.player.getItemInHand(hand);
            SpellData data = stack.is(Content.STAFF.get()) ? StaffItem.active(stack)
                    : stack.is(Content.TABLET.get())
                    ? new SpellData(stack.getOrDefault(Content.SPELL.get(), List.of()),
                            stack.getOrDefault(Content.LAYOUT.get(), List.of()))
                    : null;
            if (data != null) {
                ClientState.load(data.program(), data.layout());
                scroll = 0;
                return;
            }
        }
        note("Возьмите табличку или посох");
    }

    private void check() {
        arrangeNew();
        List<String> program = ClientState.program();
        if (program.equals(checked)) return;
        checked = program;
        report = Preview.run(program);
        errorAt = report.errorAt();
    }

    // ---------- раскладка по страницам ----------

    private void arrange() {
        ClientState.remember();
        ClientState.draft.replaceAll(d -> new ClientState.Drawn(d.signature(),
                Rune.find(d.signature()) == null ? d.strokes() : null,
                Rune.find(d.signature()) == null && d.strokes() != null ? d.page() : -1));
        ClientState.page = 0;
        arrangeNew();
    }

    /** Находит место рунам без него; когда страница кончается, переходит на следующую. */
    private void arrangeNew() {
        if (ClientState.draft.stream().noneMatch(d -> d.page() < 0)) return;
        List<Hex.Point> spots = new ArrayList<>();
        int rows = (int) (canvasBottom / (SIZE * 0.866f)) / 2 + 2;
        int columns = (int) (panelX / SIZE) / 2 + 2;
        for (int r = -rows; r <= rows; r++) {
            for (int q = -columns - rows; q <= columns + rows; q++) {
                Hex.Point p = new Hex.Point(q, r);
                if (placeable(p)) spots.add(p);
            }
        }
        int previous = ClientState.page;
        for (int i = 0; i < ClientState.draft.size(); i++) {
            ClientState.Drawn d = ClientState.draft.get(i);
            if (d.page() >= 0) {
                previous = d.page();
                continue;
            }
            Rune rune = Rune.find(d.signature());
            if (rune == null) {
                ClientState.draft.set(i, new ClientState.Drawn(d.signature(), d.strokes(), previous));
                continue;
            }
            ClientState.Drawn placed = null;
            for (int page = previous; page < Layout.MAX_PAGES && placed == null; page++) {
                List<Hex.Point> path = fit(rune, page, spots);
                if (path != null) placed = new ClientState.Drawn(d.signature(), List.of(path), page);
            }
            if (placed == null) placed = new ClientState.Drawn(d.signature(), null, Layout.MAX_PAGES - 1);
            ClientState.draft.set(i, placed);
            previous = placed.page();
        }
    }

    private boolean placeable(Hex.Point p) {
        float x = Draw.x(p, originX(), SIZE), y = Draw.y(p, originY(), SIZE);
        // сверху шкала маны, снизу кнопки страниц
        return onCanvas(x, y) && y > 32 && y < canvasBottom - 28;
    }

    private List<Hex.Point> fit(Rune rune, int page, List<Hex.Point> spots) {
        Set<Hex.Point> blocked = new HashSet<>();
        for (ClientState.Drawn d : ClientState.draft) {
            if (d.page() != page || d.strokes() == null) continue;
            for (List<Hex.Point> stroke : d.strokes()) {
                for (Hex.Point p : stroke) {
                    blocked.add(p);
                    for (int dir = 0; dir < 6; dir++) blocked.add(p.step(dir));
                }
            }
        }
        List<Hex.Point> shape = Hex.path(new Hex.Point(0, 0), 0, rune.signature);
        Hex.Point first = shape.get(0);
        for (Hex.Point p : shape) {
            if (p.r() < first.r() || (p.r() == first.r() && p.q() < first.q())) first = p;
        }
        for (Hex.Point spot : spots) {
            if (blocked.contains(spot)) continue;
            List<Hex.Point> moved = new ArrayList<>(shape.size());
            for (Hex.Point p : shape) {
                Hex.Point q = new Hex.Point(p.q() - first.q() + spot.q(), p.r() - first.r() + spot.r());
                if (blocked.contains(q) || !placeable(q)) break;
                moved.add(q);
            }
            if (moved.size() == shape.size()) return moved;
        }
        return null;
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

    /** Номер нарисованной руны на открытой странице, занимающей точку, или -1. */
    private int owner(Hex.Point p) {
        for (int i = 0; i < ClientState.draft.size(); i++) {
            ClientState.Drawn d = ClientState.draft.get(i);
            if (d.page() == ClientState.page && d.strokes() != null
                    && d.strokes().stream().anyMatch(s -> s.contains(p))) return i;
        }
        return -1;
    }

    /** Руна, которую продолжит новая линия: выбранная или последняя. */
    private int active() {
        return ClientState.cursor >= 0 ? ClientState.cursor : ClientState.draft.size() - 1;
    }

    private boolean free(Hex.Point p) {
        int owner = owner(p);
        return owner < 0 || (extending && owner == active());
    }

    private int rowAt(double mx, double my) {
        if (mx < panelX || my < 20 || my >= statusTop) return -1;
        int row = (int) ((my - 20) / ROW);
        return row < rows() && row + scroll < ClientState.draft.size() ? row + scroll : -1;
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        // сначала кнопки, в том числе переключатели страниц поверх холста
        if (super.mouseClicked(mx, my, button)) return true;
        if (onCanvas(mx, my)) {
            numberBox.setFocused(false);
            setFocused(null);
            if (button == 1) {
                ClientState.undo();
                return true;
            }
            Hex.Point p = pointAt(mx, my, SIZE * 0.6f);
            if (button == 0 && p != null) {
                int owner = owner(p);
                // с точки активной руны - дорисовываем, со свободной - новая, с чужой - выбираем её
                if (owner >= 0 && owner != active()) {
                    ClientState.cursor = owner;
                    follow();
                } else if (owner >= 0 || ClientState.draft.size() < Casting.MAX_PROGRAM) {
                    extending = owner >= 0;
                    current.clear();
                    current.add(p);
                }
                return true;
            }
        }
        int index = rowAt(mx, my);
        if (index >= 0) {
            if (button == 1) {
                ClientState.remove(index);
            } else {
                ClientState.cursor = ClientState.cursor == index ? -1 : index;
                int page = ClientState.draft.get(index).page();
                if (page >= 0) ClientState.page = page;
            }
            return true;
        }
        return false;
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
            ClientState.remember();
            ClientState.Drawn drawn;
            if (extending) {
                int index = active();
                strokes.addAll(ClientState.draft.get(index).strokes());
                strokes.add(List.copyOf(current));
                drawn = ClientState.Drawn.of(strokes, ClientState.page);
                ClientState.draft.set(index, drawn);
            } else {
                strokes.add(List.copyOf(current));
                drawn = ClientState.Drawn.of(strokes, ClientState.page);
                ClientState.insert(drawn);
                follow();
            }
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
        if (!numberBox.isFocused()) {
            if (key == 266 || key == 263) { // PageUp, стрелка влево
                turn(-1);
                return true;
            }
            if (key == 267 || key == 262) { // PageDown, стрелка вправо
                turn(1);
                return true;
            }
            if (Screen.hasControlDown() && key == 90) {
                ClientState.undo();
                return true;
            }
            if (Screen.hasControlDown() && key == 89) {
                ClientState.redo();
                return true;
            }
            if (key == 261) { // Delete
                ClientState.remove(active());
                return true;
            }
        }
        return super.keyPressed(key, scan, modifiers);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double scrollX, double scrollY) {
        if (onCanvas(mx, my)) turn(-(int) Math.signum(scrollY));
        else scroll = Math.max(0, scroll - (int) Math.signum(scrollY) * 2);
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
        int hovered = rowAt(mouseX, mouseY);
        for (int i = 0; i < ClientState.draft.size(); i++) {
            ClientState.Drawn drawn = ClientState.draft.get(i);
            if (drawn.strokes() == null || drawn.page() != ClientState.page) continue;
            Hex.Point start = drawn.strokes().get(0).get(0);
            if (previousEnd != null) {
                float x1 = Draw.x(previousEnd, originX(), SIZE), y1 = Draw.y(previousEnd, originY(), SIZE);
                float x2 = Draw.x(start, originX(), SIZE), y2 = Draw.y(start, originY(), SIZE);
                Draw.line(g, x1, y1, x2, y2, 1, 0x50FFFFFF);
                float t = (time % 1200) / 1200f; // искра бежит по связи от руны к руне
                Draw.dot(g, x1 + (x2 - x1) * t, y1 + (y2 - y1) * t, 2, Draw.GOLD);
            }
            boolean marked = i == ClientState.cursor || i == hovered;
            Draw.glow(g, drawn.strokes(), originX(), originY(), SIZE,
                    marked ? 0xFFFFFFFF : Draw.color(drawn.signature()));
            g.drawString(font, String.valueOf(i + 1),
                    (int) Draw.x(start, originX(), SIZE) + 3, (int) Draw.y(start, originY(), SIZE) - 10, 0xFFFFFFFF);
            List<Hex.Point> lastStroke = drawn.strokes().get(drawn.strokes().size() - 1);
            previousEnd = lastStroke.get(lastStroke.size() - 1);
        }
        g.drawCenteredString(font, "стр. " + (ClientState.page + 1) + "/" + ClientState.pages(),
                55, canvasBottom - 16, Draw.GOLD);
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
        g.drawString(font, (int) ClientState.mana + "  ур. " + ClientState.level, barWidth + 13, 9, 0xFF7FE3FF);

        String name = "";
        int tint = 0xFFFFFF80;
        if (!current.isEmpty() && current.size() >= 2) {
            List<List<Hex.Point>> strokes = new ArrayList<>();
            if (extending) strokes.addAll(ClientState.draft.get(active()).strokes());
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
        g.drawString(font, "Чары " + ClientState.draft.size() + "/" + ClientState.MAX_SIZE,
                panelX + 4, 8, Draw.GOLD);
        scroll = Math.max(0, Math.min(scroll, ClientState.draft.size() - rows()));
        int depth = 0;
        int page = 0;
        for (int i = 0; i < ClientState.draft.size(); i++) {
            ClientState.Drawn drawn = ClientState.draft.get(i);
            String token = drawn.signature();
            Rune rune = Rune.find(token);
            if (rune == Rune.CLOSE) depth = Math.max(0, depth - 1);
            int row = i - scroll;
            if (row >= 0 && row < rows()) {
                int y = 20 + row * ROW;
                if (i == errorAt) g.fill(panelX, y, width - 5, y + ROW, 0x60FF3030);
                else if (i == ClientState.cursor) g.fill(panelX, y, width - 5, y + ROW, 0x808060D0);
                else if (mouseX >= panelX && mouseY >= y && mouseY < y + ROW) g.fill(panelX, y, width - 5, y + ROW, 0x30FFFFFF);
                if (i > 0 && drawn.page() != page) g.fill(panelX + 2, y, width - 7, y + 1, 0x90FFD27F);
                int x = panelX + 2 + Math.min(depth, 4) * 6;
                Draw.token(g, font, token, x + 7, y + 7);
                String text = token.equals("?") ? "пока не руна" : ClientKnowledge.name(token);
                g.drawString(font, font.plainSubstrByWidth(text, width - x - 22), x + 16, y + 3, Draw.color(token));
            }
            page = drawn.page();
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
                && Knowledge.firstUnknown(checked, ClientState.known) >= 0) {
            text = "✖ " + (Knowledge.firstUnknown(checked, ClientState.known) + 1) + ". руна не изучена";
            tint = 0xFFFF8080;
        } else if (report.error() != null) {
            text = "✖ " + (errorAt >= 0 ? (errorAt + 1) + ". " : "") + report.failedRune() + ": "
                    + Component.translatable("runeweave.error." + report.error()).getString();
            Rune rune = errorAt >= 0 ? Rune.find(ClientState.draft.get(errorAt).signature()) : null;
            if (rune != null && !rune.stack.isEmpty()) text += ". Стек руны: " + rune.stack;
            tint = 0xFFFF8080;
        } else {
            double cost = report.cost() * ClientKnowledge.costFactor();
            text = "✔ Мана ≈ " + (int) Math.ceil(cost) + ". Останется: "
                    + (report.stack().isEmpty() ? "пусто" : String.join(", ", report.stack()));
            tint = cost > ClientState.mana ? 0xFFFFB060 : 0xFF9CFF9C;
        }
        var lines = font.split(Component.literal(text), w);
        for (int i = 0; i < Math.min(5, lines.size()); i++) {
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
        if (index < 0 || index >= report.after().size()) return;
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
        text.add("После неё на стеке: " + report.after().get(index));
        text.add("ЛКМ - выбрать (новые встанут после), ПКМ - удалить");
        g.renderTooltip(font, text.stream()
                .flatMap(s -> font.split(Component.literal(s), 170).stream()).toList(), mouseX, mouseY);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
