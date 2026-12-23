package dev.runeweave.core;

import java.util.ArrayList;
import java.util.List;

/** Пробный прогон заклинания без мира: что окажется на стеке, где ошибка и сколько маны нужно. */
public final class Preview {
    private Preview() {}

    public record Report(List<String> stack, String error, String failedRune, double cost) {}

    public static Report run(List<String> program) {
        Dummy host = new Dummy();
        Spell spell = new Spell(program);
        Spell.Result result = spell.run(host);
        for (int i = 0; i < 32 && result.status() == Spell.Status.WAITING; i++) result = spell.run(host);
        List<String> stack = new ArrayList<>();
        for (Object value : spell.stack()) stack.add(value == host.me ? "я" : Spell.format(value));
        return new Report(stack, result.error(), result.failedRune(), host.cost);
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
        public void effect(Object e, Effect effect, double seconds) {}
        public void spark(Vec pos) {}
        public void say(String text) {}
    }
}
