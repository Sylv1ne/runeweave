package dev.runeweave.core;

import java.util.ArrayList;
import java.util.List;

/** Готовые заклинания из гримуара. */
public final class Examples {
    private Examples() {}

    public record Example(String title, String text, List<String> program) {}

    private static Example of(String title, String text, Object... parts) {
        List<String> program = new ArrayList<>();
        for (Object part : parts) {
            program.add(part instanceof Rune rune ? rune.signature : Rune.NUMBER_PREFIX + part);
        }
        return new Example(title, text, List.copyOf(program));
    }

    public static final List<Example> ALL = List.of(
            of("Ночной взор", "60 секунд ночного зрения. Число стоит перед руной эффекта.",
                    Rune.SELF, 60, Rune.NIGHT_VISION),
            of("Копать взглядом", "Ломает блок под прицелом.", Rune.AIM, Rune.BREAK),
            of("Фонарь", "Огонёк перед блоком, на который вы смотрите.", Rune.AIM_NEAR, Rune.LIGHT),
            of("Прыжок вверх", "Толкает вас вверх вектором (0, 1, 0).",
                    Rune.SELF, 0, 1, 0, Rune.VECTOR, Rune.PUSH),
            of("Молния", "Бьёт в блок под прицелом.", Rune.AIM, Rune.LIGHTNING),
            of("Скачок", "Перенос на 8 блоков вперёд.", 8, Rune.BLINK),
            of("Тройная искра", "Повтор: руны в скобках выполняются 3 раза с паузой.",
                    Rune.OPEN, Rune.AIM_NEAR, Rune.SPARK, 10, Rune.WAIT, Rune.CLOSE, 3, Rune.REPEAT));
}
