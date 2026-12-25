package dev.runeweave.client;

import dev.runeweave.core.Examples;
import dev.runeweave.core.Knowledge;
import dev.runeweave.core.Rune;
import dev.runeweave.game.Ether;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/** Гримуар: слева оглавление, справа объяснение, узор и кнопка добавления в заклинание. */
public class CodexScreen extends Screen {
    private record Entry(String title, String text, Rune rune, Examples.Example example, boolean header) {}

    private static final int ROW = 14;

    private final Screen parent;
    private final List<Entry> entries = new ArrayList<>();
    private int selected = 1;
    private int scroll;
    private Button action;
    private final boolean creative;

    public CodexScreen(Screen parent, boolean creative) {
        super(Component.translatable("runeweave.codex"));
        this.parent = parent;
        this.creative = creative;
        header("Обучение");
        guide("С чего начать", "У заклинания есть стек - стопка значений. Одни руны кладут значения на верх "
                + "стопки, другие забирают их оттуда. Поэтому сначала идут данные, а потом действие: "
                + "Я, число 60, Ночной взор. Руна «Исполнить» нужна только для списка рун в скобках.");
        guide("Как рисовать", "Важна только форма: порядок и направление линий любые. Можно поворачивать, "
                + "но не отражать. Фигуру можно чертить в несколько приёмов: новая линия из точки последней руны "
                + "дополняет её, из свободной точки - начинает новую. ПКМ по холсту отменяет последнюю.");
        guide("Числа и длительность", "Числа не чертятся: введите в поле внизу холста и нажмите Enter. "
                + "Длительность эффекта - число в секундах прямо перед руной эффекта. Без числа 1 секунда, "
                + "максимум 180. Без цели эффект идёт на вас.");
        guide("Колдовство и письмо", "Начертите руну Исполнить, чтобы сотворить начерченное. Ею же творятся "
                + "остальные чары. Табличку, посох и талисман заполняют руны раздела Письмо: вещь должна лежать "
                + "на земле, а вы - смотреть на неё. Горячие клавиши холста: Ctrl+Z, Ctrl+Y, Ctrl+C, Ctrl+V, "
                + "Delete удаляет выбранную руну.");
        guide("Чутьё и вечные чары", "Боль, Падение и Присед сообщают, что происходит с существом. С Вечностью и "
                + "Ожиданием из них собираются заклинания, которые сами ждут своего часа. Развеять их прерывает.");
        guide("Скобки и повтор", "Открыть скобку, руны, Закрыть скобку - получится список. Затем число и "
                + "Повтор, чтобы выполнить его несколько раз. Ожидание считает в тиках: 20 = 1 секунда.");
        guide("Аметист", "Чары тратят аметист из инвентаря, сам он не восполняется. Осколок - 1, эфирный "
                + "кристалл - 2, аметистовый блок - 4. Многие руны стоят доли осколка: остаток не пропадает, "
                + "а уходит в заряд. Сначала тратится заряд, потом осколки, кристаллы, блоки. Не хватило - чары заберут всё и возьмут остаток здоровьем: сердце за осколок. Исцеление и регенерацию здоровьем не оплатить. С талисманом в левой руке инвентарь не трогается.");
        guide("Свитки", "Сначала вы знаете лишь несколько рун. Остальные открывают свитки из сундуков структур: "
                + "обычный даёт три руны, древний - две редкие.");
        guide("Страницы", "Если холст заполнен, листайте дальше: кнопки < >, колесо мыши или стрелки. "
                + "Заклинание идёт по номерам через все страницы, до 512 элементов. Щелчок по строке списка "
                + "выбирает руну: новые встанут после неё. Ctrl+Z / Ctrl+Y - отмена и возврат.");
        guide("Усиление и ячейки", "Усиление поднимает уровень следующих чар (до III), цена растёт. "
                + "Ячейки 0..15 хранят значения между заклинаниями, пока вы не вышли из мира.");
        guide("Мастерство", "Чем больше потрачено аметиста, тем выше уровень (до 10): каждый уровень "
                + "снижает цену чар на 2%.");
        guide("Вещи мага", "Посох: 4 заклинания и скидка 5%, Shift+ПКМ меняет ячейку; заклинание в "
                + "него записывается рунами, пока он лежит на земле. Амулет: +10% с каждого аметиста. Кольцо: -10% цены. "
                + "Талисман: см. ниже.");
        guide("Талисман и алтарь", "Положите талисман на зарядный алтарь (ПКМ), затем жмите по алтарю "
                + "осколками, кристаллами или блоками аметиста; кнопку можно держать. Пустая рука забирает талисман. "
                + "Вмещает 128 осколков. В левой руке чары тратят только его. Руна Поставить при этом берёт "
                + "блок с панели быстрого доступа.");
        guide("Активные талисманы", "Падение, боль, присед, огонь, грань (меньше 30% здоровья) и удар. "
                + "Запишите заклинание, пока талисман лежит на земле, и носите в инвентаре: сработает сам и "
                + "потратит осколки. Без единого осколка молчит. Крафт: эфирная нить сверху, ядро снизу, "
                + "слитки по бокам, в центре перо, железо, кожа, сгусток магмы, золотое яблоко или кремень.");
        guide("Координаты", "В поле числа можно ввести ~ или ~5: это ваше место плюс смещение по этой оси. "
                + "Три значения с ^ дают точку по взгляду: влево, вверх, вперёд от глаз. Затем Собрать вектор.");
        guide("Отдача", "Неверно составленное заклинание взрывается. Холст показывает такие ошибки заранее.");
        guide("Ступени талисмана", "Вместимость 128, 256, 512, 1024. Талисман в центре верстака даёт "
                + "незаконченный. II: по углам эфирные слитки, сверху и снизу ядра, по бокам золото. III: то же, "
                + "по бокам алмазы. IV: по углам эфирные блоки, по бокам ядра, сверху звезда Незера, снизу "
                + "незерит. Затем бросьте на землю и примените Создание: 32, 96 или 256 осколков.");
        guide("Создание и склад", "Создание берёт всё, что лежит рядом с целью: должно быть ровно нужное "
                + "для рецепта или кратное. Из похожих выбирается тот, что даёт больше. Убрать и Достать "
                + "работают с сундуками, бочками и шалкерами; два вектора задают область до 16 блоков.");
        guide("Книги и цвет", "Записать на лежащую книгу делает подписанную книгу с заклинанием: прочесть "
                + "может человек и руна Прочесть. Табличка, посох или талисман с красителем на верстаке "
                + "красят магию.");
        guide("Мантии", "Ученика: -1% цены за часть. Архимага: -2.5% за часть, весь комплект даёт +8 к дальности.");
        guide("Зачарование посоха", "«Бережливое плетение» I-III: чары из посоха дешевле на 2, 4 и 7%. "
                + "Стол зачарований или книга на наковальне.");
        guide("Материалы", "Пыль: из осколка аметиста. Нить: нитка и пыль. Ткань: 4 нити. Чернила: мешок "
                + "и 2 пыли. Слиток: железо, кристалл и 2 пыли. Ядро: кристалл, 4 пыли и 4 кусочка золота.");
        header("Готовые заклинания");
        for (Examples.Example e : Examples.ALL) entries.add(new Entry(e.title(), e.text(), null, e, false));
        // каждый раздел один раз, хотя в Rune его руны могут стоять не подряд
        Set<String> categories = new LinkedHashSet<>();
        for (Rune rune : Rune.values()) categories.add(rune.category);
        for (String category : categories) {
            header(category);
            for (Rune rune : Rune.values()) {
                if (rune.category.equals(category)) entries.add(new Entry(rune.ru, rune.hint, rune, null, false));
            }
        }
    }

    private void header(String title) {
        entries.add(new Entry(title, "", null, null, true));
    }

    private void guide(String title, String text) {
        entries.add(new Entry(title, text, null, null, false));
    }

    private int split() {
        return Math.max(120, width * 36 / 100);
    }

    private int rows() {
        return Math.max(1, (height - 34) / ROW);
    }

    @Override
    protected void init() {
        int x = split() + 8;
        int w = (width - x - 12) / 2;
        action = addRenderableWidget(Button.builder(Component.literal(""), b -> act())
                .bounds(x, height - 28, w, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Назад"), b -> onClose())
                .bounds(x + w + 4, height - 28, w, 20).build());
        refresh();
    }

    private boolean locked(Entry e) {
        if (creative) return false;
        if (e.rune() != null) return !Knowledge.knows(e.rune(), ClientState.known);
        return e.example() != null && Knowledge.firstUnknown(e.example().program(), ClientState.known) >= 0;
    }

    private String title(Entry e) {
        if (!locked(e)) return e.title();
        return e.rune() != null ? "??? не изучена" : "??? " + e.title();
    }

    private void refresh() {
        Entry e = entries.get(selected);
        action.visible = !locked(e) && (e.rune() != null || e.example() != null);
        action.setMessage(Component.literal(e.example() != null ? "Загрузить на холст" : "+ в заклинание"));
    }

    private void act() {
        Entry e = entries.get(selected);
        if (e.rune() != null) {
            ClientState.add(e.rune().signature);
        } else if (e.example() != null) {
            ClientState.load(e.example().program(), java.util.List.of());
            minecraft.setScreen(new CanvasScreen());
        }
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        int row = (int) Math.floor((my - 24) / ROW);
        if (mx < split() && row >= 0 && row < rows() && row + scroll < entries.size()) {
            if (!entries.get(row + scroll).header()) {
                selected = row + scroll;
                refresh();
            }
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
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        g.fillGradient(0, 0, width, height, 0xC0100820, 0xE0050310);
        Draw.frame(g, 3, 3, split() - 2, height - 3);
        Draw.frame(g, split() + 2, 3, width - 3, height - 3);
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
        refresh();
        super.render(g, mouseX, mouseY, partialTick);
        int split = split();
        long total = java.util.Arrays.stream(Rune.values()).filter(r -> r != Rune.CLOSE).count();
        long open = java.util.Arrays.stream(Rune.values())
                .filter(r -> r != Rune.CLOSE && (creative || Knowledge.knows(r, ClientState.known))).count();
        g.drawString(font, creative ? "✦ Гримуар творца" : "✦ Гримуар " + open + "/" + total, 9, 9, Draw.GOLD);
        for (int i = 0; i < rows() && i + scroll < entries.size(); i++) {
            Entry e = entries.get(i + scroll);
            int y = 24 + i * ROW;
            if (i + scroll == selected) g.fill(6, y, split - 5, y + ROW, 0x506B4FA8);
            if (e.header()) {
                g.drawString(font, e.title(), 9, y + 3, Draw.GOLD);
                continue;
            }
            if (e.rune() != null) Draw.token(g, font, locked(e) ? "?" : e.rune().signature, 15, y + 7);
            int x = e.rune() != null ? 25 : 14;
            g.drawString(font, font.plainSubstrByWidth(title(e), split - x - 8), x, y + 3, locked(e) ? 0xFF706888 : 0xFFE8E0FF);
        }

        Entry e = entries.get(selected);
        int x = split + 10;
        int w = width - x - 12;
        int y = 11;
        if (locked(e)) {
            g.drawString(font, title(e), x, y, 0xFF9088A8);
            paragraph(g, e.rune() == null ? "Изучите все руны этого заклинания, чтобы открыть запись."
                    : e.rune().category + ". Найдите "
                    + (Knowledge.ANCIENT.contains(e.rune()) ? "древний свиток." : "свиток рун."), x, y + 16, w, 0xFFAAAAAA);
            return;
        }
        g.drawString(font, e.title(), x, y, e.rune() != null ? Draw.color(e.rune()) : Draw.GOLD);
        y += 16;
        Rune rune = e.rune();
        if (rune != null) {
            g.drawString(font, rune.category + " · осколков: " + Ether.shards(rune.cost * (double) Ether.BASE_PRICE), x, y, 0xFFAAAAAA);
            y += 12;
            if (!rune.stack.isEmpty()) y = paragraph(g, "Стек: " + rune.stack, x, y, w, 0xFFC89BFF) + 3;
        }
        y = paragraph(g, e.text(), x, y, w, 0xFFFFFFFF) + 8;
        if (rune != null) {
            int box = Math.min(80, height - y - 44);
            if (box > 12) Draw.icon(g, rune.signature, x + w / 2f, y + box / 2f + 4, box, Draw.color(rune));
        } else if (e.example() != null) {
            List<String> program = e.example().program();
            for (int i = 0; i < program.size() && y < height - 42; i++, y += ROW) {
                Draw.token(g, font, program.get(i), x + 7, y + 7);
                g.drawString(font, Rune.describe(program.get(i)), x + 18, y + 3, Draw.color(program.get(i)));
            }
        }
    }

    private int paragraph(GuiGraphics g, String text, int x, int y, int width, int color) {
        g.drawWordWrap(font, Component.literal(text), x, y, width, color);
        return y + font.split(Component.literal(text), width).size() * 9;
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
