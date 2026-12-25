package dev.runeweave.core;

import java.util.ArrayList;
import java.util.List;

/** Готовые заклинания из гримуара. */
public final class Examples {
    private Examples() {}

    public record Example(String id, String title, String text, List<String> program) {}

    private static Example of(String id, String title, String text, Object... parts) {
        List<String> program = new ArrayList<>();
        for (Object part : parts) {
            program.add(part instanceof Rune rune ? rune.signature : Rune.NUMBER_PREFIX + part);
        }
        return new Example(id, title, text, List.copyOf(program));
    }

    public static final List<Example> ALL = List.of(
            of("night_vision", "Ночной взор", "60 секунд ночного зрения. Число стоит перед руной эффекта.",
                    Rune.SELF, 60, Rune.NIGHT_VISION),
            of("dig", "Копать взглядом", "Ломает блок под прицелом.", Rune.AIM, Rune.BREAK),
            of("lantern", "Фонарь", "Огонёк перед блоком, на который вы смотрите.", Rune.AIM_NEAR, Rune.LIGHT),
            of("jump", "Прыжок вверх", "Толкает вас вверх вектором (0, 1, 0).",
                    Rune.SELF, 0, 1, 0, Rune.VECTOR, Rune.PUSH),
            of("lightning", "Молния", "Бьёт в блок под прицелом.", Rune.AIM, Rune.LIGHTNING),
            of("blink", "Скачок", "Перенос на 8 блоков вперёд.", 8, Rune.BLINK),
            of("sparks", "Тройная искра", "Повтор: руны в скобках выполняются 3 раза с паузой.",
                    Rune.OPEN, Rune.AIM_NEAR, Rune.SPARK, 10, Rune.WAIT, Rune.CLOSE, 3, Rune.REPEAT),
            of("heal", "Лечение", "Восстанавливает вам 4 здоровья.", Rune.SELF, 4, Rune.HEAL),
            of("feather", "Мягкое падение", "30 секунд плавного падения.", Rune.SELF, 30, Rune.SLOW_FALL),
            of("speed", "Быстрые ноги", "60 секунд ускорения.", Rune.SELF, 60, Rune.SPEED),
            of("tunnel", "Бурильщик", "Шесть раз ломает блок под прицелом с короткой паузой.",
                    Rune.OPEN, Rune.AIM, Rune.BREAK, 4, Rune.WAIT, Rune.CLOSE, 6, Rune.REPEAT),
            of("farmer", "Жнец", "Собирает и заново засевает грядки вокруг прицела.",
                    Rune.AIM_NEAR, 3, Rune.HARVEST),
            of("magnet", "Притяжение", "Собирает к вам предметы в радиусе 8.",
                    Rune.SELF, Rune.POSITION, 8, Rune.COLLECT),
            of("bulwark", "Бастион", "Усиленная стойкость и огненный щит на 45 секунд.",
                    Rune.SELF, 45, Rune.AMPLIFY, Rune.RESISTANCE, Rune.SELF, 45, Rune.FIRE_WARD),
            of("nova", "Кара чудовищ", "Ранит всех врагов в радиусе 8 от вас.",
                    Rune.OPEN, 6, Rune.HARM, Rune.CLOSE, Rune.SELF, Rune.POSITION, 8, Rune.AROUND,
                    Rune.MONSTERS, Rune.FOREACH));

    public static Example byId(String id) {
        for (Example e : ALL) if (e.id().equals(id)) return e;
        return null;
    }
}
