package dev.runeweave.client;

import dev.runeweave.core.Rune;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;

/** Гримуар: слева список рун, справа узор и описание. */
public class CodexScreen extends Screen {
    private record Entry(String title, Rune rune, String signature, String text) {}

    private final Screen parent;
    private final List<Entry> entries = new ArrayList<>();
    private int selected;
    private int scroll;

    public CodexScreen(Screen parent) {
        super(Component.translatable("runeweave.codex"));
        this.parent = parent;
        guide("Как колдовать", "Возьмите стило и нажмите ПКМ. Ведите мышью по точкам: одна непрерывная линия - "
                + "одна руна. Руны исполняются по порядку и передают значения через стек. Белая точка - начало узора; "
                + "поворачивать узор можно как угодно, отражать нельзя.");
        guide("Числа", "Начертите узор ниже и ведите линию дальше. Каждое следующее ребро: прямо +1, "
                + "плавно влево +5, плавно вправо +10, круто влево x2, круто вправо меняет знак. "
                + "Сам узор без продолжения - это 0.", Rune.NUMBER_PREFIX);
        guide("Пример: копать взглядом", "Я, Глаза, Я, Взгляд, Луч: блок, Разрушить.");
        guide("Пример: прыжок вверх", "Я, число 0, число 1, число 0, Собрать вектор, Толчок. "
                + "Число 0 - это сам числовой узор без продолжения.");
        guide("Пример: повтор", "Открыть скобку, ...руны..., Закрыть скобку, число N, Повтор.");
        for (Rune rune : Rune.values()) {
            entries.add(new Entry(rune.ru, rune, rune.signature, rune.hint));
        }
    }

    private void guide(String title, String text) {
        guide(title, text, null);
    }

    private void guide(String title, String text, String signature) {
        entries.add(new Entry(title, null, signature, text));
    }

    private int rows() {
        return Math.max(1, (height - 30) / 12);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int row = (int) Math.floor((my - 22) / 12);
        if (mx < width * 0.4 && row >= 0 && row < rows() && row + scroll < entries.size()) {
            selected = row + scroll;
            return true;
        }
        return super.mouseClicked(mx, my, button);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double scrollX, double scrollY) {
        int max = Math.max(0, entries.size() - rows());
        scroll = Math.max(0, Math.min(max, scroll - (int) Math.signum(scrollY) * 3));
        return true;
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        super.render(g, mouseX, mouseY, partialTick);
        int split = (int) (width * 0.4);
        g.fill(0, 0, width, height, 0xC0101018);
        g.drawString(font, "Гримуар (колесо мыши листает)", 8, 7, 0xFFFFD27F);
        for (int i = 0; i < rows() && i + scroll < entries.size(); i++) {
            Entry e = entries.get(i + scroll);
            int color = i + scroll == selected ? 0xFF7FE3FF : e.rune() == null ? 0xFFFFD27F : 0xFFDDDDDD;
            g.drawString(font, font.plainSubstrByWidth(e.title(), split - 12), 8, 22 + i * 12, color);
        }

        Entry e = entries.get(selected);
        int x = split + 8;
        int w = width - x - 8;
        int y = 10;
        g.drawString(font, e.title(), x, y, 0xFF7FE3FF);
        y += 16;
        if (e.rune() != null) {
            Rune r = e.rune();
            g.drawString(font, r.category + " · мана: " + r.cost, x, y, 0xFFAAAAAA);
            y += 12;
            if (!r.stack.isEmpty()) {
                g.drawWordWrap(font, Component.literal("Стек: " + r.stack), x, y, w, 0xFFC89BFF);
                y += font.split(Component.literal("Стек: " + r.stack), w).size() * 10 + 4;
            }
        }
        g.drawWordWrap(font, Component.literal(e.text()), x, y, w, 0xFFFFFFFF);
        y += font.split(Component.literal(e.text()), w).size() * 10 + 10;
        if (e.signature() != null) {
            int box = Math.max(30, Math.min(80, height - y - 20));
            Draw.icon(g, e.signature(), x + w / 2f, y + box / 2f + 4, box, 0xFFC89BFF);
        }
    }

    @Override
    public void onClose() {
        minecraft.setScreen(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
