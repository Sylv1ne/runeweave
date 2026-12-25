package dev.runeweave.core;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Random;
import java.util.Set;

/** Какие руны знает игрок в выживании. Хранятся имена констант Rune. */
public final class Knowledge {
    private Knowledge() {}

    /** Известны с самого начала. */
    public static final Set<Rune> BASIC = Collections.unmodifiableSet(EnumSet.of(Rune.SELF, Rune.AIM, Rune.AIM_NEAR,
            Rune.LIGHT, Rune.SPARK, Rune.BREAK, Rune.PRINT, Rune.DUP, Rune.DROP, Rune.UP,
            Rune.EXEC, Rune.OPEN, Rune.ITEM_AIM, Rune.WRITE, Rune.READ, Rune.DISPEL,
            Rune.UNFOLD, Rune.CRAFT));

    /** Только из древних свитков. */
    public static final Set<Rune> ANCIENT = Collections.unmodifiableSet(EnumSet.of(Rune.EXPLODE, Rune.LIGHTNING,
            Rune.BLINK, Rune.LEVITATE, Rune.HARM, Rune.HEAL, Rune.WATER, Rune.PLACE, Rune.FREEZE,
            Rune.AROUND, Rune.RAY_ENTITY, Rune.FOREACH, Rune.REPEAT, Rune.STORE, Rune.LOAD, Rune.AMPLIFY, Rune.TELEPORT, Rune.EXCHANGE,
            Rune.BOLT, Rune.REGEN, Rune.RESISTANCE, Rune.INVISIBILITY, Rune.SMELT));

    public static boolean knows(Rune rune, Collection<String> learned) {
        // закрывающая скобка изучается вместе с открывающей
        if (rune == Rune.CLOSE) rune = Rune.OPEN;
        return BASIC.contains(rune) || learned.contains(rune.name());
    }

    /** Номер первой неизученной руны в заклинании или -1. */
    public static int firstUnknown(List<String> program, Collection<String> learned) {
        for (int i = 0; i < program.size(); i++) {
            Rune rune = Rune.find(program.get(i));
            if (rune != null && !knows(rune, learned)) return i;
        }
        return -1;
    }

    private static List<Rune> missing(boolean ancient, Collection<String> learned) {
        List<Rune> pool = new ArrayList<>();
        for (Rune rune : Rune.values()) {
            if (rune != Rune.CLOSE && ANCIENT.contains(rune) == ancient && !knows(rune, learned)) pool.add(rune);
        }
        return pool;
    }

    /** До count новых рун из свитка. Древний свиток, когда редкие кончились, даёт обычные. */
    public static List<Rune> pick(Collection<String> learned, boolean ancient, int count, Random random) {
        List<Rune> pool = missing(ancient, learned);
        if (pool.isEmpty() && ancient) pool = missing(false, learned);
        Collections.shuffle(pool, random);
        return List.copyOf(pool.subList(0, Math.min(count, pool.size())));
    }
}
