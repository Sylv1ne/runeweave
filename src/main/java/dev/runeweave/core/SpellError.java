package dev.runeweave.core;

/** Ошибка заклинания. key - суффикс ключа перевода runeweave.error.*. */
public class SpellError extends RuntimeException {
    public final String key;

    public SpellError(String key) {
        super(key);
        this.key = key;
    }
}
