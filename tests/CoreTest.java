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
        boolean pure;
        final StringBuilder paid = new StringBuilder();
        public void shardsOnly(boolean v) { pure = v; }
        public void spend(double a) { paid.append(pure ? 'P' : 'b'); if (a > mana) throw new SpellError("mana"); mana -= a; }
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
        public void effect(Object e, Effect f, double s, int a) { log.add(f + " " + Spell.format(s) + (a > 0 ? " +" + a : "")); }
        public double travel(Object e, Vec v) {
            double d = v.sub(position(e)).length();
            if (d > 32) throw new SpellError("range");
            return d;
        }
        public void teleport(Object e, Vec v) { log.add("teleport " + Spell.format(v)); }
        public void exchange(Object a, Object b) { log.add("exchange"); }
        public void bolt(double d, int r) { log.add("bolt " + Spell.format(d) + (r > 0 ? " r" + r : "")); }
        public void cleanse(Object e) { log.add("cleanse"); }
        public void collect(Vec c, double r) { log.add("collect " + Spell.format(r)); }
        public void harvest(Vec p) { log.add("harvest"); }
        public void smelt(Vec p) { log.add("smelt"); }
        public void chime(Vec p) { log.add("chime"); }
        public boolean is(Object e, Kind k) { return k == Kind.PLAYERS; }
        public void spark(Vec p) { log.add("spark"); }
        public void say(String t) { log.add("say " + t); }
        double pain = 0;
        public double recentDamage(Object e) { return pain; }
        public double fallDistance(Object e) { return 5; }
        public boolean sneaking(Object e) { return true; }
        public Object lookedItem() { return item; }
        final Object item = new Object();
        List<String> written = List.of();
        public void write(Object i, List<String> code) { if (i != item) throw new SpellError("target"); written = code; }
        public List<String> read(Object i) { return written; }
        public void dispel() { log.add("dispel"); }
        public Object craft(Object t) { log.add("craft"); return item; }
        public void store(Object items, Vec a, Vec b) { log.add("put " + Spell.format(a) + Spell.format(b)); }
        public Object take(Object s, int n, Vec a, Vec b) { log.add("take " + n + (s == null ? " any " : " ") + Spell.format(a) + Spell.format(b)); return item; }
        public void unfold(List<String> code) { log.add("unfold " + code.size()); }
    }

    static void knowledge() {
        Set<String> learned = new HashSet<>();
        check(Knowledge.knows(Rune.SELF, learned) && !Knowledge.knows(Rune.LIGHTNING, learned), "basic");
        check(Knowledge.knows(Rune.CLOSE, learned) && Knowledge.knows(Rune.WRITE, learned), "writing is basic");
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

    static void newRunes() {
        expect("[[0, 1, 2]]", n("3"), Rune.RANGE_LIST);
        expect("[[2, 1, 0]]", n("3"), Rune.RANGE_LIST, Rune.REVERSE);
        expect("[[0, 2]]", n("3"), Rune.RANGE_LIST, n("1"), Rune.REMOVE);
        expect("[да]", n("3"), Rune.RANGE_LIST, n("2"), Rune.CONTAINS);
        expect("[5]", n("3"), n("0"), n("0"), Rune.VECTOR, n("0"), n("4"), n("0"), Rune.VECTOR, Rune.DISTANCE);
        expect("[2, 9, 4]", n("7"), n("2"), Rune.MIN, n("9"), n("1"), Rune.MAX, n("16"), Rune.SQRT);
        expect("[42]", n("42"), n("3"), Rune.STORE_AT, n("3"), Rune.LOAD_AT);
        expect("[]", Rune.FALSE, Rune.OPEN, n("1"), Rune.CLOSE, Rune.WHEN);
        expect("[1]", Rune.TRUE, Rune.OPEN, n("1"), Rune.CLOSE, Rune.WHEN);

        FakeHost h = new FakeHost();
        run(h, Rune.AMPLIFY, Rune.AMPLIFY, Rune.AMPLIFY, Rune.SELF, n("10"), Rune.STRENGTH, Rune.SELF, n("10"), Rune.STRENGTH);
        check(h.log.equals(List.of("STRENGTH 10 +2", "STRENGTH 10")), "amplify once: " + h.log);
        check(h.mana == 1000 - (7 * 3 + 15) - (7 + 5), "amplify cost " + h.mana);
        check(Knowledge.firstUnknown(program(Rune.UP), Set.of()) == -1, "up is basic");

        Preview.Report r = Preview.run(program(n("1"), n("2"), Rune.ADD, Rune.ADD));
        check(r.errorAt() == 3 && r.after().get(1).equals("1, 2") && r.after().get(2).equals("3"), "trace " + r);
        r = Preview.run(program(Rune.OPEN, Rune.ADD, Rune.CLOSE, n("2"), Rune.REPEAT));
        check(r.errorAt() == 4 && "underflow".equals(r.error()), "error inside loop " + r);

        List<SpellText.Token> tokens = List.of(new SpellText.Token(s(Rune.SELF), 0),
                new SpellText.Token(n("60"), 0), new SpellText.Token(s(Rune.NIGHT_VISION), 2));
        check(tokens.equals(SpellText.read(SpellText.write(tokens), 16)), "text " + SpellText.write(tokens));
        check(SpellText.read("SELF bogus", 16) == null, "bad text");

        Layout layout = new Layout(3, List.of(Hex.path(new Hex.Point(-2, 1), 0, Rune.SELF.signature)));
        check(Layout.decode(layout.encode()).equals(layout), "layout " + layout.encode());
        check(Layout.decode("2").equals(new Layout(2, null)) && Layout.decode("x|1").page() == -1, "layout junk");

        // телепорт: плата за расстояние только после проверки, в оценке расстояния нет
        h = new FakeHost();
        run(h, Rune.SELF, n("0"), n("84"), n("0"), Rune.VECTOR, Rune.TELEPORT);
        check(h.mana == 1000 - 10 - 10, "teleport cost " + h.mana);
        h = new FakeHost();
        check(run(h, Rune.SELF, n("600"), n("64"), n("0"), Rune.VECTOR, Rune.TELEPORT).equals("error:range")
                && h.mana == 990, "no distance fee on failure " + h.mana);
        check(Preview.run(program(Rune.SELF, n("600"), n("64"), n("0"), Rune.VECTOR, Rune.TELEPORT)).cost() == 10,
                "preview teleport");

        // большое заклинание на 512 элементов проходит целиком
        List<String> big = new ArrayList<>();
        for (int i = 0; i < 256; i++) { big.add(n("1")); big.add(s(Rune.DROP)); }
        check(Preview.run(big).error() == null, "big spell");
    }

    static void writing() {
        FakeHost h = new FakeHost();
        run(h, Rune.ITEM_AIM, Rune.OPEN, Rune.SELF, n("60"), Rune.NIGHT_VISION, Rune.CLOSE, Rune.WRITE, Rune.EXEC);
        check(h.written.equals(program(Rune.SELF, n("60"), Rune.NIGHT_VISION)), "write " + h.written);
        run(h, Rune.ITEM_AIM, Rune.READ, Rune.EXEC);
        check(h.log.equals(List.of("NIGHT_VISION 60")), "read and run " + h.log);
        expect("[]", Rune.EXEC);
        expect("[5]", n("5"), Rune.EXEC);
        expect("[5]", Rune.OPEN, n("5"), Rune.CLOSE, Rune.EXEC);
        check(Preview.castsAfter(program(Rune.AIM, Rune.BREAK)), "casts");
        check(!Preview.castsAfter(program(Rune.OPEN, Rune.AIM, Rune.CLOSE)), "list on top");
        check(!Preview.castsAfter(program(Rune.OPEN, Rune.AIM)), "inside brackets");
        check(!Preview.castsAfter(program(Rune.QUOTE)), "after quote");

        // вечное заклинание живёт дольше предела шагов, пока делает паузы
        h = new FakeHost();
        h.mana = 1.0e9;
        Spell spell = new Spell(program(Rune.OPEN, Rune.SELF, Rune.HURT, Rune.OPEN, Rune.SELF, Rune.HEAL, Rune.CLOSE,
                Rune.WHEN, n("1"), Rune.WAIT, Rune.CLOSE, Rune.FOREVER, Rune.EXEC));
        Spell.Result r = spell.run(h);
        for (int i = 0; i < 5000; i++) {
            h.pain = i == 4000 ? 3 : 0;
            r = spell.run(h);
        }
        check(r.status() == Spell.Status.WAITING && h.log.equals(List.of("heal")), "watcher " + r + " " + h.log);
        check("too_long".equals(Preview.run(program(Rune.OPEN, Rune.CLOSE, Rune.FOREVER)).error()), "no wait");
    }

    static void workshop() {
        FakeHost h = new FakeHost();
        run(h, Rune.ITEM_AIM, Rune.CRAFT, Rune.EXEC);
        run(h, Rune.ITEM_AIM, Rune.UP, Rune.PUT);
        run(h, Rune.ITEM_AIM, Rune.UP, Rune.UP, Rune.PUT);
        run(h, Rune.NULL, Rune.UP, Rune.TAKE);
        run(h, Rune.ITEM_AIM, Rune.UP, Rune.UP, n("5"), Rune.TAKE);
        run(h, Rune.OPEN, Rune.SELF, Rune.CLOSE, Rune.UNFOLD);
        check(h.log.equals(List.of("craft", "put (0, 1, 0)(0, 1, 0)", "put (0, 1, 0)(0, 1, 0)",
                "take 1 any (0, 1, 0)(0, 1, 0)", "take 5 (0, 1, 0)(0, 1, 0)", "unfold 1")), "workshop " + h.log);
    }

    static void healing() {
        FakeHost h = new FakeHost();
        run(h, n("4"), Rune.HEAL);
        check(h.paid.toString().equals("PP"), "heal shards only: " + h.paid);
        h = new FakeHost();
        run(h, n("4"), Rune.REGEN);
        check(h.paid.toString().equals("PP"), "regen shards only: " + h.paid);
        h = new FakeHost();
        run(h, n("4"), Rune.SPEED);
        check(h.paid.toString().equals("bb"), "speed may use health: " + h.paid);
    }

    static void version2() {
        expect("[(0, 64, 0)]", n("~"), n("~"), n("~"), Rune.VECTOR);
        expect("[(3, 69, -2)]", n("~3"), n("~5"), n("~-2"), Rune.VECTOR);
        // взгляд вдоль +X: вперёд 5 блоков от глаз
        expect("[(5, 65.60, 0)]", n("^"), n("^"), n("^5"), Rune.VECTOR);
        expect("error:type", n("^"), n("0"), n("0"), Rune.VECTOR);
        expect("error:target", Rune.NULL, Rune.HEAL);
        List<SpellText.Token> t = List.of(new SpellText.Token(n("~5"), 0), new SpellText.Token(n("^"), 0));
        check(t.equals(SpellText.read(SpellText.write(t), 8)), "offset text " + SpellText.write(t));
        FakeHost h = new FakeHost();
        run(h, n("2"), n("3"), Rune.MUL, Rune.RICOCHET, Rune.BOLT, Rune.BOLT);
        check(h.log.equals(List.of("bolt 1 r6", "bolt 1")), "ricochet " + h.log);

        // цель на прицеле или сам, если там никого
        expect("[существо]", Rune.EMPTY, Rune.SELF, Rune.EYES, Rune.SELF, Rune.LOOK, Rune.RAY_ENTITY, Rune.APPEND,
                Rune.PLAYERS, n("0"), Rune.INDEX, Rune.DUP, Rune.SELF, Rune.IF);
        h = new FakeHost();
        run(h, Rune.EMPTY, Rune.SELF, Rune.EYES, Rune.SELF, Rune.LOOK, Rune.RAY_ENTITY, Rune.APPEND, Rune.PLAYERS,
                n("0"), Rune.INDEX, Rune.DUP, Rune.SELF, Rune.IF, n("~"), n("~5"), n("~"), Rune.VECTOR, Rune.TELEPORT);
        check(h.log.equals(List.of("teleport (0, 69, 0)")), "teleport example " + h.log);
    }

    public static void main(String[] args) {
        healing();
        version2();
        workshop();
        writing();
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
            check(h.log.get(0).equals("NIGHT_VISION " + (p.contains(n("60")) ? "60" : "1")), "seconds " + h.log);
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
        newRunes();
        FakeHost area = new FakeHost();
        run(area, Rune.AIM, n("1"), Rune.BREAK);
        check(area.log.size() == 19 && area.mana == 1000 - 1 - 5 - 5, "area: " + area.log.size() + " " + area.mana);
        System.out.println(Rune.values().length + " runes, failures: " + failures);
        if (failures > 0) System.exit(1);
    }
}
