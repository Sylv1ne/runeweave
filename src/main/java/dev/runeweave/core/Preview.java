package dev.runeweave.core;

import java.util.ArrayList;
import java.util.List;

/** Пробный прогон заклинания без мира: что окажется на стеке, где ошибка и сколько маны нужно. */
public final class Preview {
    private Preview() {}

    /** after[i] - стек после i-го элемента цепочки; errorAt - на каком элементе сбой, иначе -1. */
    public record Report(List<String> stack, String error, String failedRune, double cost,
                         List<String> after, int errorAt) {}

    private static final int SHOWN = 8;

    public static Report run(List<String> program) {
        Dummy host = new Dummy();
        Spell spell = new Spell(program);
        String[] after = new String[program.size()];
        spell.observe(i -> after[i] = String.join(", ", describe(spell, host, SHOWN)));
        Spell.Result result = spell.run(host);
        for (int i = 0; i < 64 && result.status() == Spell.Status.WAITING; i++) result = spell.run(host);
        boolean failed = result.error() != null && !result.error().equals("unclosed");
        List<String> states = new ArrayList<>(program.size());
        for (String state : after) states.add(state == null ? "не выполняется" : state.isEmpty() ? "пусто" : state);
        return new Report(describe(spell, host, Spell.MAX_STACK), result.error(), result.failedRune(), host.cost,
                states, failed ? spell.position() : -1);
    }

    /** Запустит ли начерченное после этих рун «Исполнить» всё заклинание (а не список на стеке). */
    public static boolean castsAfter(List<String> program) {
        Spell spell = new Spell(program);
        Spell.Result result = spell.run(new Dummy());
        for (int i = 0; i < 64 && result.status() == Spell.Status.WAITING; i++) result = spell.run(new Dummy());
        if (spell.capturing()) return false;
        if (result.status() != Spell.Status.DONE || spell.stack().isEmpty()) return true;
        Object top = spell.stack().get(spell.stack().size() - 1);
        return !(top instanceof Spell.Glyph
                || top instanceof List<?> l && l.stream().allMatch(o -> o instanceof Spell.Glyph));
    }

    private static List<String> describe(Spell spell, Dummy host, int limit) {
        List<Object> values = spell.stack();
        List<String> out = new ArrayList<>();
        if (values.size() > limit) out.add("…");
        for (Object value : values.subList(Math.max(0, values.size() - limit), values.size())) {
            out.add(value == host.me ? "я" : Spell.format(value));
        }
        return out;
    }

    /** Мир-пустышка: действия ничего не делают, мана только подсчитывается. */
    private static final class Dummy implements SpellHost {
        final Object me = new Object();
        final Object other = new Object();
        double cost;
        public Object caster() { return me; }
        public Vec position(Object e) { return new Vec(0, 0, 0); }
        public Vec eyes(Object e) { return new Vec(0, 1.6, 0); }
        public Vec look(Object e) { return new Vec(1, 0, 0); }
        public Vec velocity(Object e) { return new Vec(0, 0, 0); }
        public double health(Object e) { return 20; }
        public Vec raycastBlock(Vec from, Vec dir) { return new Vec(4, 0, 0); }
        public Vec raycastFace(Vec from, Vec dir) { return new Vec(-1, 0, 0); }
        public Object raycastEntity(Vec from, Vec dir) { return other; }
        public List<Object> entitiesAround(Vec center, double radius) { return List.of(me); }
        public boolean isAir(Vec pos) { return true; }
        public void spend(double amount) { cost += amount; }
        public double mana() { return 100; }
        public void push(Object e, Vec impulse) {}
        public void blink(Object e, double distance) {}
        public void breakBlock(Vec pos) {}
        public void placeBlock(Vec pos) {}
        public void light(Vec pos) {}
        public void ignite(Vec pos) {}
        public void extinguish(Vec pos) {}
        public void water(Vec pos) {}
        public void freeze(Vec pos) {}
        public void grow(Vec pos) {}
        public void explode(Vec pos, double power) {}
        public void lightning(Vec pos) {}
        public void heal(Object e, double amount) {}
        public void harm(Object e, double amount) {}
        public void effect(Object e, Effect effect, double seconds, int amplifier) {}
        public double travel(Object e, Vec to) { return 0; } // без мира расстояние неизвестно
        public void teleport(Object e, Vec to) {}
        public void exchange(Object a, Object b) {}
        public void bolt(double damage, int ricochets) {}
        public void cleanse(Object e) {}
        public void collect(Vec center, double radius) {}
        public void harvest(Vec pos) {}
        public void smelt(Vec pos) {}
        public void chime(Vec pos) {}
        public boolean is(Object e, Kind kind) { return kind == Kind.MONSTERS && e == other; }
        public void spark(Vec pos) {}
        public void say(String text) {}
        public double recentDamage(Object e) { return 0; }
        public double fallDistance(Object e) { return 0; }
        public boolean sneaking(Object e) { return false; }
        public Object lookedItem() { return other; }
        public void write(Object item, List<String> code) {}
        public List<String> read(Object item) { return List.of(); }
        public void dispel() {}
        public Object craft(Object target) { return other; }
        public void store(Object items, Vec from, Vec to) {}
        public Object take(Object sample, int count, Vec from, Vec to) { return other; }
        public void unfold(List<String> code) {}
    }
}
