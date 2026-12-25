package dev.runeweave.core;

import java.util.List;

/**
 * Всё, что заклинание может сделать с миром. Сущности передаются как непрозрачные объекты.
 * Методы бросают SpellError, если действие запрещено или цель не подходит.
 */
public interface SpellHost {
    Object caster();
    Vec position(Object entity);
    Vec eyes(Object entity);
    Vec look(Object entity);
    Vec velocity(Object entity);
    double health(Object entity);
    /** Позиция блока под прицелом или null. */
    Vec raycastBlock(Vec from, Vec dir);
    /** Нормаль грани под прицелом или null. */
    Vec raycastFace(Vec from, Vec dir);
    Object raycastEntity(Vec from, Vec dir);
    List<Object> entitiesAround(Vec center, double radius);
    boolean isAir(Vec pos);

    /** Следующие траты можно оплатить только аметистом, без здоровья (лечащие руны). */
    default void shardsOnly(boolean value) {}

    /** Расходует аметист (100 = один осколок) или бросает SpellError("mana"). */
    void spend(double amount);
    double mana();

    void push(Object entity, Vec impulse);
    void blink(Object entity, double distance);
    void breakBlock(Vec pos);
    void placeBlock(Vec pos);
    void light(Vec pos);
    void ignite(Vec pos);
    void extinguish(Vec pos);
    void water(Vec pos);
    void freeze(Vec pos);
    void grow(Vec pos);
    void explode(Vec pos, double power);
    void lightning(Vec pos);
    void heal(Object entity, double amount);
    void harm(Object entity, double amount);
    /** amplifier: 0..2, то есть уровень эффекта I..III. */
    void effect(Object entity, Effect effect, double seconds, int amplifier);
    /** Проверяет, что перенос возможен, и возвращает расстояние: плата берётся только после проверки. */
    double travel(Object entity, Vec to);
    void teleport(Object entity, Vec to);
    void exchange(Object a, Object b);
    void bolt(double damage, int ricochets);
    void cleanse(Object entity);
    void collect(Vec center, double radius);
    void harvest(Vec pos);
    void smelt(Vec pos);
    void chime(Vec pos);
    boolean is(Object entity, Kind kind);
    void spark(Vec pos);
    void say(String text);
    /** Урон, полученный за последнюю секунду. */
    double recentDamage(Object entity);
    double fallDistance(Object entity);
    boolean sneaking(Object entity);
    /** Лежащий предмет под взором или null. */
    Object lookedItem();
    void write(Object item, List<String> code);
    List<String> read(Object item);
    void dispel();
    /** target - лежащий предмет или точка; возвращает созданный предмет. */
    Object craft(Object target);
    void store(Object items, Vec from, Vec to);
    /** sample - предмет-образец или null; возвращает выложенный предмет или null. */
    Object take(Object sample, int count, Vec from, Vec to);
    void unfold(List<String> code);

    enum Effect { SPEED, JUMP, SLOW_FALL, LEVITATE, GLOW, NIGHT_VISION, SLOWNESS, REGEN, STRENGTH, RESISTANCE,
        FIRE_WARD, BREATHING, INVISIBILITY, HASTE, POISON, WEAKNESS }

    enum Kind { MONSTERS, ANIMALS, PLAYERS, ITEMS }
}
