package dev.runeweave.client;

import dev.runeweave.core.Hex;
import dev.runeweave.core.Rune;

import java.util.ArrayList;
import java.util.List;

/** Данные клиента без классов Minecraft, чтобы класс можно было загрузить где угодно. */
public final class ClientState {
    private ClientState() {}

    public static volatile double mana = 100;

    /** Элемент черновика. strokes == null, если на холсте его нет (число, гримуар, табличка). */
    public record Drawn(String signature, List<List<Hex.Point>> strokes) {
        /** Руна по форме нарисованных штрихов; "?" пока форма не распознана. */
        static Drawn of(List<List<Hex.Point>> strokes) {
            Rune rune = Rune.match(strokes);
            return new Drawn(rune == null ? "?" : rune.signature, strokes);
        }
    }

    /** Черновик переживает закрытие холста. */
    public static final List<Drawn> draft = new ArrayList<>();

    public static void add(String token) {
        if (draft.size() < 256) draft.add(new Drawn(token, null));
    }
}
