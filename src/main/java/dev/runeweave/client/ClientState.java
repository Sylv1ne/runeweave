package dev.runeweave.client;

import dev.runeweave.core.Hex;
import dev.runeweave.core.Layout;
import dev.runeweave.core.Rune;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Deque;
import java.util.List;

/** Данные клиента без классов Minecraft, чтобы класс можно было загрузить где угодно. */
public final class ClientState {
    private ClientState() {}

    public static final int MAX_SIZE = 512;

    /** Остаток от начатого аметиста, присылает сервер. */
    public static volatile double charge;
    public static volatile int level;
    /** Изученные руны (имена констант), присылает сервер. */
    public static volatile java.util.Set<String> known = java.util.Set.of();

    /**
     * Элемент черновика. page == -1 - место на холсте ещё не выбрано.
     * strokes == null, если рисунка нет (число или ещё не разложено).
     */
    public record Drawn(String signature, List<List<Hex.Point>> strokes, int page) {
        /** Руна по форме нарисованных штрихов; "?" пока форма не распознана. */
        static Drawn of(List<List<Hex.Point>> strokes, int page) {
            Rune rune = Rune.match(strokes);
            return new Drawn(rune == null ? "?" : rune.signature, strokes, page);
        }
    }

    /** Черновик переживает закрытие холста. */
    public static final List<Drawn> draft = new ArrayList<>();
    /** Открытая страница холста. */
    public static int page;
    /** Выбранный элемент (новые встают после него) или -1 - в конец. */
    public static int cursor = -1;

    private static final Deque<List<Drawn>> undo = new ArrayDeque<>();
    private static final Deque<List<Drawn>> redo = new ArrayDeque<>();

    /** Вызывать перед каждым изменением черновика. */
    static void remember() {
        undo.push(List.copyOf(draft));
        if (undo.size() > 64) undo.removeLast();
        redo.clear();
    }

    static void undo() {
        restore(undo, redo);
    }

    static void redo() {
        restore(redo, undo);
    }

    private static void restore(Deque<List<Drawn>> from, Deque<List<Drawn>> to) {
        if (from.isEmpty()) return;
        to.push(List.copyOf(draft));
        draft.clear();
        draft.addAll(from.pop());
        cursor = -1;
    }

    /** Ставит элемент после выбранного или в конец. */
    static void insert(Drawn drawn) {
        if (draft.size() >= MAX_SIZE) return;
        if (cursor >= 0 && cursor < draft.size()) draft.add(++cursor, drawn);
        else draft.add(drawn);
    }

    public static void add(String token) {
        remember();
        insert(new Drawn(token, null, -1));
    }

    static void remove(int index) {
        if (index < 0 || index >= draft.size()) return;
        remember();
        draft.remove(index);
        if (cursor >= index) cursor--;
    }

    static void clear() {
        remember();
        draft.clear();
        page = 0;
        cursor = -1;
    }

    /** Заменяет черновик заклинанием; layout может быть короче программы или пустым. */
    public static void load(List<String> program, List<String> layout) {
        remember();
        draft.clear();
        page = 0;
        cursor = -1;
        for (int i = 0; i < program.size() && i < MAX_SIZE; i++) {
            Layout place = i < layout.size() ? Layout.decode(layout.get(i)) : new Layout(-1, null);
            List<List<Hex.Point>> strokes = place.strokes();
            Rune rune = Rune.find(program.get(i));
            // рисунок должен соответствовать руне, иначе она раскладывается заново
            if (rune != null && (strokes == null || Rune.match(strokes) != rune)) {
                draft.add(new Drawn(program.get(i), null, -1));
            } else {
                draft.add(new Drawn(program.get(i), rune == null ? null : strokes, place.page()));
            }
        }
    }

    static List<String> program() {
        return draft.stream().map(Drawn::signature).toList();
    }

    static List<String> layout() {
        List<String> out = draft.stream()
                .map(d -> new Layout(Math.max(0, d.page()), d.strokes()).encode()).toList();
        if (out.stream().mapToInt(s -> s.length() + 2).sum() <= dev.runeweave.game.Net.LAYOUT_BUDGET) return out;
        // слишком много рисунков: сохраняем только страницы
        return draft.stream().map(d -> Integer.toString(Math.max(0, d.page()))).toList();
    }

    static int pages() {
        int max = page;
        for (Drawn d : draft) max = Math.max(max, d.page());
        return max + 1;
    }
}
