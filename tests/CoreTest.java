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

    static void knowledge() {
        Set<String> learned = new HashSet<>();
        check(Knowledge.knows(Rune.SELF, learned) && !Knowledge.knows(Rune.LIGHTNING, learned), "basic");
        check(!Knowledge.knows(Rune.CLOSE, learned), "close locked");
        check(Knowledge.firstUnknown(program(Rune.AIM, Rune.LIGHTNING), learned) == 1, "first unknown");
        Random random = new Random(1);
        for (boolean ancient : new boolean[] {true, false}) {
            for (int i = 0; i < 200; i++) {
                for (Rune r : Knowledge.pick(learned, ancient, 2, random)) check(learned.add(r.name()), "dup " + r);
            }
        }
        for (Rune r : Rune.values()) check(Knowledge.knows(r, learned), "unreachable " + r);
        for (Examples.Example e : Examples.ALL) {
            Preview.Report report = Preview.run(e.program());
            check(report.error() == null, e.id() + ": " + report.error());
        }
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
            Rune other = seen.put(Hex.shapeKey(r.signature), r);
            check(other == null, "same shape: " + r + " / " + other);
        }
        // любой поворот, сдвиг, направление и разбиение на штрихи дают ту же руну
        Random random = new Random(1);
        for (Rune r : Rune.values()) {
            for (int d = 0; d < 6; d++) {
                List<Hex.Point> path = new ArrayList<>(Hex.path(new Hex.Point(2, -1), d, r.signature));
                check(Rune.match(List.of(path)) == r, "rotation " + r);
                List<List<Hex.Point>> pieces = new ArrayList<>();
                for (int i = 1; i < path.size(); i++) {
                    List<Hex.Point> edge = new ArrayList<>(List.of(path.get(i - 1), path.get(i)));
                    if (random.nextBoolean()) Collections.reverse(edge);
                    pieces.add(edge);
                }
                Collections.shuffle(pieces, random);
                check(Rune.match(pieces) == r, "strokes " + r);
                Collections.reverse(path);
                check(Rune.match(List.of(path)) == r, "reverse " + r);
            }
        }

        // эффекты: число и цель необязательны
        for (List<String> p : List.of(program(Rune.NIGHT_VISION), program(Rune.SELF, Rune.NIGHT_VISION),
                program(Rune.SELF, n("60"), Rune.NIGHT_VISION), program(n("60"), Rune.NIGHT_VISION))) {
            FakeHost h = new FakeHost();
            Spell sp = new Spell(p);
            check(sp.run(h).status() == Spell.Status.DONE && h.log.size() == 1 && sp.stack().isEmpty(), "night " + p);
            check(h.log.get(0).equals("NIGHT_VISION " + (p.contains(n("60")) ? "60" : "30")), "seconds " + h.log);
        }
        for (Examples.Example example : Examples.ALL) {
            Preview.Report report = Preview.run(example.program());
            check(report.error() == null && report.stack().isEmpty(), example.title() + " " + report);
        }
        check(Preview.run(program(Rune.SELF)).stack().equals(List.of("я")), "preview stack");
        check("type".equals(Preview.run(program(n("1"), Rune.POSITION)).error()), "preview error");
        check(Rune.number("#abc") == null && Rune.number("#NaN") == null && Rune.number("#-2.5") == -2.5, "numbers");

        expect("[5]", n("5"));
        expect("[8]", n("5"), n("3"), Rune.ADD);
        expect("[2]", n("5"), n("3"), Rune.SUB);
        expect("error:zero", n("5"), n("0"), Rune.DIV);
        expect("error:underflow", Rune.ADD);
        expect("error:unknown", "wwwwwwww");
        expect("error:unclosed", Rune.OPEN, Rune.SELF);
        expect("error:unopened", Rune.CLOSE);
        expect("[1, 2, 3]", n("1"), n("2"), n("3"), Rune.VECTOR, Rune.SPLIT);
        expect("[2, 3, 1]", n("1"), n("2"), n("3"), Rune.ROTATE);
        expect("[1]", Rune.TRUE, n("1"), n("2"), Rune.IF);
        // повтор: 1, затем трижды удвоить
        expect("[8]", n("1"), Rune.OPEN, Rune.DUP, Rune.ADD, Rune.CLOSE, n("3"), Rune.REPEAT);
        // вложенные скобки
        expect("[5]", Rune.OPEN, Rune.OPEN, n("5"), Rune.CLOSE, Rune.EXEC, Rune.CLOSE, Rune.EXEC);
        // цитата скобки внутри списка не меняет вложенность
        expect("[Закрыть скобку]", Rune.OPEN, Rune.QUOTE, Rune.CLOSE, Rune.CLOSE, Rune.EXEC, "error:none".equals("") ? Rune.DUP : Rune.DEPTH, Rune.DROP);
        // сумма списка через «для каждого»
        expect("[6]", n("0"), Rune.OPEN, Rune.ADD, Rune.CLOSE,
                Rune.EMPTY, n("1"), Rune.APPEND, n("2"), Rune.APPEND, n("3"), Rune.APPEND, Rune.FOREACH);
        expect("[7]", n("7"), Rune.STORE, Rune.LOAD);

        // бесконечная самоисполняющаяся цепочка обязана остановиться
        String loop = run(new FakeHost(), Rune.OPEN, Rune.DUP, Rune.EXEC, Rune.CLOSE, Rune.DUP, Rune.EXEC);
        check(loop.startsWith("error:"), "quine must stop: " + loop);
        // раздувание вложенных списков обязано остановиться
        String bomb = run(new FakeHost(), Rune.EMPTY, Rune.OPEN, Rune.DUP, Rune.APPEND, Rune.CLOSE, n("40"), Rune.REPEAT);
        check(bomb.equals("error:overflow"), "bomb: " + bomb);

        FakeHost host = new FakeHost();
        run(host, Rune.SELF, Rune.EYES, Rune.SELF, Rune.LOOK, Rune.RAY_BLOCK, Rune.BREAK);
        check(host.log.equals(List.of("break (5, 64, 0)")), "break: " + host.log);
        check(host.mana == 1000 - 1 - 5, "mana: " + host.mana);

        host = new FakeHost();
        host.mana = 3;
        check(run(host, Rune.SELF, Rune.EYES, Rune.LIGHTNING).equals("error:mana"), "no mana");
        check(host.log.isEmpty(), "no effect without mana");

        Spell waiting = new Spell(program(n("1"), n("20"), Rune.WAIT, n("2")));
        Spell.Result r = waiting.run(new FakeHost());
        check(r.status() == Spell.Status.WAITING && r.waitTicks() == 20, "wait: " + r);
        check(waiting.run(new FakeHost()).status() == Spell.Status.DONE && waiting.stack().size() == 2, "resume");

        // все руны на пустом стеке: только SpellError, никаких падений
        for (Rune rune : Rune.values()) {
            try { run(new FakeHost(), rune); } catch (RuntimeException e) { check(false, rune + " threw " + e); }
        }

        knowledge();
        FakeHost area = new FakeHost();
        run(area, Rune.AIM, n("1"), Rune.BREAK);
        check(area.log.size() == 19 && area.mana == 1000 - 1 - 5 - 5, "area: " + area.log.size() + " " + area.mana);
        System.out.println(Rune.values().length + " runes, failures: " + failures);
        if (failures > 0) System.exit(1);
    }
}
