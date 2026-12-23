package dev.runeweave.core;

import java.util.HashMap;
import java.util.Map;

/** Каталог рун: подпись, цена в мане, что снимает со стека и что кладёт, названия. */
public enum Rune {
    // связки
    OPEN("qqq", 0, "Связки", "", "Открыть скобку", "Open bracket", "Всё до закрывающей скобки станет списком рун"),
    CLOSE("eee", 0, "Связки", "→ список", "Закрыть скобку", "Close bracket", "Кладёт записанный список на стек"),
    QUOTE("qqaw", 0, "Связки", "→ руна", "Цитата", "Quote", "Следующая руна кладётся на стек, а не исполняется"),
    EXEC("deaqq", 1, "Связки", "список →", "Исполнить", "Execute", "Исполняет список рун"),
    IF("awdd", 0, "Связки", "усл A B → A|B", "Выбор", "Select", "Истина оставляет A, ложь оставляет B"),
    FOREACH("dadad", 2, "Связки", "руны список →", "Для каждого", "For each", "Кладёт элемент и исполняет руны"),
    REPEAT("adada", 2, "Связки", "руны N →", "Повтор", "Repeat", "Исполняет руны N раз"),
    HALT("aqdee", 0, "Связки", "", "Стоп", "Halt", "Прерывает заклинание"),
    WAIT("qqqaw", 1, "Связки", "тики →", "Ожидание", "Wait", "Пауза, 20 тиков = 1 секунда"),
    STORE("deeed", 0, "Связки", "x →", "Запомнить", "Store", "Сохраняет значение в ячейку разума"),
    LOAD("aqqqa", 0, "Связки", "→ x", "Вспомнить", "Recall", "Достаёт значение из ячейки"),

    // стек
    DUP("aadaa", 0, "Стек", "x → x x", "Двойник", "Duplicate", "Копирует верхнее значение"),
    DROP("a", 0, "Стек", "x →", "Отбросить", "Drop", "Убирает верхнее значение"),
    SWAP("aawdd", 0, "Стек", "a b → b a", "Обмен", "Swap", "Меняет два верхних местами"),
    OVER("aaedd", 0, "Стек", "a b → a b a", "Перенос", "Over", "Копирует второе значение наверх"),
    ROTATE("aaeaa", 0, "Стек", "a b c → b c a", "Вращение", "Rotate", "Поднимает третье значение наверх"),
    DEPTH("qwaeawq", 0, "Стек", "→ N", "Глубина", "Depth", "Сколько значений на стеке"),

    // разум и взор
    SELF("qaq", 0, "Взор", "→ сущность", "Я", "Self", "Кладёт заклинателя"),
    POSITION("aa", 0, "Взор", "сущность → вектор", "Место", "Position", "Где стоит сущность"),
    EYES("dd", 0, "Взор", "сущность → вектор", "Глаза", "Eyes", "Где глаза сущности"),
    LOOK("wa", 0, "Взор", "сущность → вектор", "Взгляд", "Look", "Куда смотрит сущность"),
    VELOCITY("wq", 0, "Взор", "сущность → вектор", "Бег", "Velocity", "Скорость сущности"),
    HEALTH("de", 0, "Взор", "сущность → N", "Жизнь", "Health", "Здоровье сущности"),
    RAY_BLOCK("wqaawdd", 1, "Взор", "откуда напр → вектор", "Луч: блок", "Block ray", "Блок под прицелом"),
    RAY_FACE("weddwaa", 1, "Взор", "откуда напр → вектор", "Луч: грань", "Face ray", "Сторона блока под прицелом"),
    RAY_ENTITY("weaqa", 1, "Взор", "откуда напр → сущность", "Луч: существо", "Entity ray", "Существо под прицелом"),
    AROUND("qqqqqwded", 3, "Взор", "центр радиус → список", "Окружение", "Around", "Все сущности вокруг"),
    IS_AIR("wqwq", 0, "Взор", "вектор → да/нет", "Пустота", "Is air", "Свободен ли блок"),
    MANA("qede", 0, "Взор", "→ N", "Запас", "Mana", "Сколько маны осталось"),

    // числа и векторы
    ADD("waaw", 0, "Расчёт", "a b → a+b", "Сложить", "Add", "Числа или векторы"),
    SUB("wddw", 0, "Расчёт", "a b → a-b", "Вычесть", "Subtract", "Числа или векторы"),
    MUL("waqaw", 0, "Расчёт", "a b → a*b", "Умножить", "Multiply", "Число на число или на вектор"),
    DIV("wdedw", 0, "Расчёт", "a b → a/b", "Разделить", "Divide", "Число или вектор на число"),
    MOD("addwaad", 0, "Расчёт", "a b → a%b", "Остаток", "Modulo", "Остаток от деления"),
    ABS("wqaqw", 0, "Расчёт", "a → |a|", "Модуль", "Length", "Модуль числа или длина вектора"),
    FLOOR("ewq", 0, "Расчёт", "a → a", "Округлить вниз", "Floor", "Число или вектор"),
    RANDOM("eqqq", 0, "Расчёт", "→ 0..1", "Жребий", "Random", "Случайное число"),
    NORMALIZE("wqaqwa", 0, "Расчёт", "v → v", "Единичный", "Normalize", "Вектор длины 1"),
    VECTOR("eqqqqq", 0, "Расчёт", "x y z → вектор", "Собрать вектор", "Make vector", "Три числа в вектор"),
    SPLIT("qeeeee", 0, "Расчёт", "вектор → x y z", "Разобрать вектор", "Split vector", "Вектор в три числа"),
    DOT("wede", 0, "Расчёт", "u v → N", "Скалярное", "Dot", "Скалярное произведение"),
    CROSS("wqaq", 0, "Расчёт", "u v → вектор", "Векторное", "Cross", "Векторное произведение"),

    // логика
    TRUE("aqae", 0, "Логика", "→ да", "Истина", "True", "Кладёт «да»"),
    FALSE("dedq", 0, "Логика", "→ нет", "Ложь", "False", "Кладёт «нет»"),
    NULL("d", 0, "Логика", "→ ничто", "Ничто", "Null", "Кладёт пустое значение"),
    EQUALS("ad", 0, "Логика", "a b → да/нет", "Равно", "Equals", "Одинаковы ли значения"),
    GREATER("eq", 0, "Логика", "a b → да/нет", "Больше", "Greater", "a больше b"),
    LESS("qe", 0, "Логика", "a b → да/нет", "Меньше", "Less", "a меньше b"),
    NOT("dw", 0, "Логика", "x → да/нет", "Не", "Not", "Отрицание"),
    AND("wdw", 0, "Логика", "a b → да/нет", "И", "And", "Оба истинны"),
    OR("waw", 0, "Логика", "a b → да/нет", "Или", "Or", "Хотя бы одно истинно"),

    // списки
    EMPTY("qqaeaae", 0, "Списки", "→ список", "Пустой список", "Empty list", "Список без элементов"),
    APPEND("edqde", 0, "Списки", "список x → список", "Добавить", "Append", "Элемент в конец"),
    CONCAT("qaeaq", 0, "Списки", "A B → A+B", "Сцепить", "Concat", "Два списка в один"),
    INDEX("deeedw", 0, "Списки", "список N → x", "Взять", "Index", "Элемент по номеру с нуля"),
    SIZE("aqaeww", 0, "Списки", "список → N", "Длина", "Size", "Число элементов"),

    // действия
    PUSH("awqqqwaq", 4, "Чары", "сущность вектор →", "Толчок", "Push", "Цена растёт с силой"),
    BLINK("awqqqwaqw", 8, "Чары", "сущность N →", "Скачок", "Blink", "Перенос вдоль взгляда на N блоков"),
    BREAK("qaqqqqq", 5, "Чары", "вектор →", "Разрушить", "Break", "Ломает блок, не прочнее алмазной кирки"),
    PLACE("eeeeede", 3, "Чары", "вектор →", "Поставить", "Place", "Ставит блок из левой руки"),
    LIGHT("aqaeaw", 3, "Чары", "вектор →", "Огонёк", "Light", "Висящий источник света"),
    IGNITE("aaqawawa", 4, "Чары", "вектор →", "Поджечь", "Ignite", "Огонь в свободной клетке"),
    EXTINGUISH("ddedwdwd", 2, "Чары", "вектор →", "Погасить", "Extinguish", "Тушит огонь"),
    WATER("aqawqadaq", 8, "Чары", "вектор →", "Родник", "Water", "Источник воды"),
    FREEZE("edewedq", 4, "Чары", "вектор →", "Стужа", "Freeze", "Вода в лёд, лава в обсидиан"),
    GROW("wqaqwawqaqw", 6, "Чары", "вектор →", "Всходы", "Grow", "Как костная мука"),
    EXPLODE("aawaawaa", 15, "Чары", "вектор сила →", "Взрыв", "Explode", "Сила до 4, блоки не ломает"),
    LIGHTNING("waadwawdaaw", 40, "Чары", "вектор →", "Молния", "Lightning", "Удар молнии"),
    HEAL("aqwqa", 10, "Чары", "сущность N →", "Исцеление", "Heal", "Цена растёт с N"),
    HARM("dewed", 8, "Чары", "сущность N →", "Увечье", "Harm", "Урон магией"),
    SPEED("qaqwqaq", 6, "Чары", "сущность сек →", "Проворство", "Speed", "Ускорение"),
    JUMP("qaqwded", 4, "Чары", "сущность сек →", "Прыгучесть", "Jump", "Высокий прыжок"),
    SLOW_FALL("eaeweae", 5, "Чары", "сущность сек →", "Перо", "Slow fall", "Плавное падение"),
    LEVITATE("qqawwaqq", 8, "Чары", "сущность сек →", "Левитация", "Levitate", "Подъём в воздух"),
    GLOW("deqed", 2, "Чары", "сущность сек →", "Метка", "Glow", "Свечение"),
    NIGHT_VISION("eawae", 4, "Чары", "сущность сек →", "Ночной взор", "Night vision", "Зрение в темноте"),
    SLOWNESS("qdwdq", 5, "Чары", "сущность сек →", "Путы", "Slowness", "Замедление"),
    SPARK("weq", 0, "Чары", "вектор →", "Искра", "Spark", "Частицы, удобно для отладки"),
    PRINT("dqd", 0, "Чары", "x → x", "Изречь", "Reveal", "Пишет верхнее значение в чат");

    /** Начало числовой руны. Дальше: w +1, q +5, e +10, a *2, d смена знака. */
    public static final String NUMBER_PREFIX = "aqwa";

    public final String signature;
    public final int cost;
    public final String category;
    public final String stack;
    public final String ru;
    public final String en;
    public final String hint;

    Rune(String signature, int cost, String category, String stack, String ru, String en, String hint) {
        this.signature = signature;
        this.cost = cost;
        this.category = category;
        this.stack = stack;
        this.ru = ru;
        this.en = en;
        this.hint = hint;
    }

    private static final Map<String, Rune> BY_SIGNATURE = new HashMap<>();

    static {
        for (Rune rune : values()) BY_SIGNATURE.put(rune.signature, rune);
    }

    public static Rune find(String signature) {
        return BY_SIGNATURE.get(signature);
    }

    /** Значение числовой руны или null, если подпись не числовая. */
    public static Double number(String signature) {
        if (!signature.startsWith(NUMBER_PREFIX)) return null;
        double value = 0;
        for (char c : signature.substring(NUMBER_PREFIX.length()).toCharArray()) {
            switch (c) {
                case 'w' -> value += 1;
                case 'q' -> value += 5;
                case 'e' -> value += 10;
                case 'a' -> value *= 2;
                case 'd' -> value = -value;
                default -> { return null; }
            }
        }
        return value;
    }

    public static String describe(String signature) {
        Double n = number(signature);
        if (n != null) return "Число " + Spell.format(n);
        Rune rune = find(signature);
        return rune == null ? "Неизвестная руна" : rune.ru;
    }
}
