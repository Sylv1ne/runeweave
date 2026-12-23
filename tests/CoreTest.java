import dev.runeweave.core.*;
import java.util.*;

public class CoreTest {
    static int failures;

    static void check(boolean ok, String what) {
        if (!ok) { failures++; System.out.println("FAIL: " + what); }
    }

    /** Мир-заглушка: считает ману и записывает действия. */
    static class FakeHost implements SpellHost {
        double mana = 1000;
        final List<String> log = new ArrayList<>();
        final Object me = new Object() { public String toString() { return "me"; } };
        public Object caster() { return me; }
        public Vec position(Object e) { return new Vec(0, 64, 0); }
        public Vec eyes(Object e) { return new Vec(0, 65.6, 0); }
        public Vec look(Object e) { return new Vec(1, 0, 0); }
        public Vec velocity(Object e) { return new Vec(0, 0, 0); }
        public double health(Object e) { return 20; }
        public Vec raycastBlock(Vec f, Vec d) { return new Vec(5, 64, 0); }
        public Vec raycastFace(Vec f, Vec d) { return new Vec(-1, 0, 0); }
        public Object raycastEntity(Vec f, Vec d) { return null; }
        public List<Object> entitiesAround(Vec c, double r) { return List.of(me); }
        public boolean isAir(Vec p) { return true; }
        public void spend(double a) { if (a > mana) throw new SpellError("mana"); mana -= a; }
        public double mana() { return mana; }
        public void push(Object e, Vec v) { log.add("push " + Spell.format(v)); }
        public void blink(Object e, double d) { log.add("blink " + Spell.format(d)); }
        public void breakBlock(Vec p) { log.add("break " + Spell.format(p)); }
        public void placeBlock(Vec p) { log.add("place"); }
        public void light(Vec p) { log.add("light " + Spell.format(p)); }
        public void ignite(Vec p) { log.add("ignite"); }
        public void extinguish(Vec p) { log.add("extinguish"); }
        public void water(Vec p) { log.add("water"); }
        public void freeze(Vec p) { log.add("freeze"); }
        public void grow(Vec p) { log.add("grow"); }
        public void explode(Vec p, double s) { log.add("explode"); }
        public void lightning(Vec p) { log.add("lightning"); }
        public void heal(Object e, double a) { log.add("heal"); }
        public void harm(Object e, double a) { log.add("harm"); }
        public void effect(Object e, Effect f, double s) { log.add(f + " " + Spell.format(s)); }
        public void spark(Vec p) { log.add("spark"); }
        public void say(String t) { log.add("say " + t); }
    }

    static String s(Rune r) { return r.signature; }
    static String n(String tail) { return Rune.NUMBER_PREFIX + tail; }

    static List<String> program(Object... parts) {
        List<String> out = new ArrayList<>();
        for (Object p : parts) out.add(p instanceof Rune r ? r.signature : (String) p);
        return out;
    }

    static String run(FakeHost host, Object... parts) {
        Spell spell = new Spell(program(parts));
        Spell.Result r = spell.run(host);
        while (r.status() == Spell.Status.WAITING) r = spell.run(host);
        if (r.status() == Spell.Status.FAILED) return "error:" + r.error();
        return Spell.format(new ArrayList<>(spell.stack()));
    }

    static void expect(String want, Object... parts) {
        String got = run(new FakeHost(), parts);
        check(got.equals(want), Arrays.toString(parts) + " -> " + got + ", want " + want);
    }

    public static void main(String[] args) {
        Map<String, Rune> seen = new HashMap<>();
        for (Rune r : Rune.values()) {
            check(Hex.drawable(r.signature), "not drawable: " + r + " " + r.signature);
            Rune other = seen.put(r.signature, r);
            check(other == null, "duplicate signature: " + r + " / " + other);
            check(!r.signature.startsWith(Rune.NUMBER_PREFIX), "clashes with numbers: " + r);
        }
        check(Hex.drawable(Rune.NUMBER_PREFIX), "number prefix not drawable");

        // подпись не зависит от поворота и восстанавливается из пути
        for (Rune r : Rune.values()) {
            for (int d = 0; d < 6; d++) {
                String back = Hex.signature(Hex.path(new Hex.Point(2, -1), d, r.signature));
                check(back.equals(r.signature), "roundtrip " + r + " dir " + d);
            }
        }

        // каждое число от -20 до 40 можно начертить
        for (int target = -20; target <= 40; target++) {
            String tail = tailFor(target);
            check(tail != null && Hex.drawable(n(tail)) && Rune.number(n(tail)) == target, "number " + target);
        }

        expect("[5]", n("q"));
        expect("[8]", n("q"), n("www"), Rune.ADD);
        expect("[2]", n("q"), n("www"), Rune.SUB);
        expect("error:zero", n("q"), n(""), Rune.DIV);
        expect("error:underflow", Rune.ADD);
        expect("error:unknown", "wwwwwwww");
        expect("error:unclosed", Rune.OPEN, Rune.SELF);
        expect("error:unopened", Rune.CLOSE);
        expect("[1, 2, 3]", n("w"), n("ww"), n("www"), Rune.VECTOR, Rune.SPLIT);
        expect("[2, 3, 1]", n("w"), n("ww"), n("www"), Rune.ROTATE);
        expect("[1]", Rune.TRUE, n("w"), n("ww"), Rune.IF);
        // повтор: 1, затем трижды удвоить
        expect("[8]", n("w"), Rune.OPEN, Rune.DUP, Rune.ADD, Rune.CLOSE, n("www"), Rune.REPEAT);
        // вложенные скобки
        expect("[5]", Rune.OPEN, Rune.OPEN, n("q"), Rune.CLOSE, Rune.EXEC, Rune.CLOSE, Rune.EXEC);
        // цитата скобки внутри списка не меняет вложенность
        expect("[Закрыть скобку]", Rune.OPEN, Rune.QUOTE, Rune.CLOSE, Rune.CLOSE, Rune.EXEC, "error:none".equals("") ? Rune.DUP : Rune.DEPTH, Rune.DROP);
        // сумма списка через «для каждого»
        expect("[6]", n(""), Rune.OPEN, Rune.ADD, Rune.CLOSE,
                Rune.EMPTY, n("w"), Rune.APPEND, n("ww"), Rune.APPEND, n("www"), Rune.APPEND, Rune.FOREACH);
        expect("[7]", n("qww"), Rune.STORE, Rune.LOAD);

        // бесконечная самоисполняющаяся цепочка обязана остановиться
        String loop = run(new FakeHost(), Rune.OPEN, Rune.DUP, Rune.EXEC, Rune.CLOSE, Rune.DUP, Rune.EXEC);
        check(loop.startsWith("error:"), "quine must stop: " + loop);
        // раздувание вложенных списков обязано остановиться
        String bomb = run(new FakeHost(), Rune.EMPTY, Rune.OPEN, Rune.DUP, Rune.APPEND, Rune.CLOSE, n("eeee"), Rune.REPEAT);
        check(bomb.equals("error:overflow"), "bomb: " + bomb);

        FakeHost host = new FakeHost();
        run(host, Rune.SELF, Rune.EYES, Rune.SELF, Rune.LOOK, Rune.RAY_BLOCK, Rune.BREAK);
        check(host.log.equals(List.of("break (5, 64, 0)")), "break: " + host.log);
        check(host.mana == 1000 - 1 - 5, "mana: " + host.mana);

        host = new FakeHost();
        host.mana = 3;
        check(run(host, Rune.SELF, Rune.EYES, Rune.LIGHTNING).equals("error:mana"), "no mana");
        check(host.log.isEmpty(), "no effect without mana");

        Spell waiting = new Spell(program(n("w"), n("ee"), Rune.WAIT, n("ww")));
        Spell.Result r = waiting.run(new FakeHost());
        check(r.status() == Spell.Status.WAITING && r.waitTicks() == 20, "wait: " + r);
        check(waiting.run(new FakeHost()).status() == Spell.Status.DONE && waiting.stack().size() == 2, "resume");

        // все руны на пустом стеке: только SpellError, никаких падений
        for (Rune rune : Rune.values()) {
            try { run(new FakeHost(), rune); } catch (RuntimeException e) { check(false, rune + " threw " + e); }
        }

        System.out.println(Rune.values().length + " runes, failures: " + failures);
        if (failures > 0) System.exit(1);
    }

    /** Поиск в ширину самого короткого начертания числа. */
    static String tailFor(int target) {
        ArrayDeque<String> queue = new ArrayDeque<>(List.of(""));
        while (!queue.isEmpty()) {
            String t = queue.poll();
            if (Rune.number(n(t)) == target) return t;
            if (t.length() >= 7) continue;
            for (String c : new String[]{"w", "q", "e", "a", "d"}) {
                if (Hex.drawable(n(t + c))) queue.add(t + c);
            }
        }
        return null;
    }
}
