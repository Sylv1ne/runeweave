package dev.runeweave.core;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.HashMap;
import java.util.List;
import java.util.Objects;
import java.util.Map;
import java.util.Random;
import java.util.function.IntConsumer;

/** Стековая машина, исполняющая цепочку рун. Без рекурсии, с лимитами. */
public final class Spell {
    public static final int MAX_STEPS = 8000;
    public static final int MAX_STACK = 256;
    public static final int MAX_LIST = 256;
    /** Список рун может быть длиной с целое заклинание. */
    public static final int MAX_CODE = 512;
    public static final int MAX_FRAMES = 256;
    public static final int MAX_DEPTH = 8;
    public static final int SLOTS = 16;
    public static final int MAX_POTENCY = 2;
    /** Сколько простых значений может быть внутри одного значения. */
    public static final int MAX_WEIGHT = 1024;

    /** Руна как значение на стеке. */
    public record Glyph(String signature) {}

    public enum Nothing { NULL }

    /** Координата от заклинателя: превращается в обычную при сборке вектора. */
    public record Offset(char mode, double value) {}

    public enum Status { DONE, WAITING, FAILED }

    public record Result(Status status, int waitTicks, String error, String failedRune) {}

    private static final class Frame {
        final List<String> code;
        int next;
        Frame(List<String> code) { this.code = code; }
    }

    private static final class Loop {
        final List<String> code;
        final List<Object> items;
        final int times;
        int done;
        Loop(List<String> code, List<Object> items, int times) {
            this.code = code;
            this.items = items;
            this.times = times;
        }
    }

    private final List<Object> stack = new ArrayList<>();
    private final Deque<Object> frames = new ArrayDeque<>();
    private final Random random = new Random();
    private Object memory = Nothing.NULL;
    private List<String> quoting;
    private int quoteDepth;
    private boolean quoteNext;
    private int steps;
    private int waitTicks;
    private int potency;
    private int ricochets;
    private Map<Integer, Object> slots = new HashMap<>();
    private final Frame root;
    private IntConsumer observer;

    public Spell(List<String> program) {
        root = new Frame(List.copyOf(program));
        frames.push(root);
    }

    /** Нумерованные ячейки разума, общие для всех заклинаний игрока. */
    public void slots(Map<Integer, Object> shared) {
        slots = shared;
    }

    /** Вызывается после каждого элемента самой цепочки (вместе со всем, что он запустил). */
    void observe(IntConsumer after) {
        observer = after;
    }

    /** Номер элемента цепочки, который исполняется сейчас, или -1. */
    int position() {
        return root.next - 1;
    }

    /** Значение в ячейке разума: живёт между заклинаниями одного игрока. */
    public Object memory() {
        return memory;
    }

    public void memory(Object value) {
        memory = value;
    }

    public List<Object> stack() {
        return Collections.unmodifiableList(stack);
    }

    /** Исполняет до конца, до руны ожидания или до ошибки. */
    public Result run(SpellHost host) {
        String current = "";
        try {
            while (!frames.isEmpty()) {
                Object top = frames.peek();
                if (top instanceof Loop loop) {
                    advance(loop);
                    continue;
                }
                Frame frame = (Frame) top;
                if (frame == root && observer != null && root.next > 0) observer.accept(root.next - 1);
                if (frame.next >= frame.code.size()) {
                    frames.pop();
                    continue;
                }
                current = frame.code.get(frame.next++);
                if (++steps > MAX_STEPS) throw new SpellError("too_long");
                step(current, host);
                if (waitTicks > 0) {
                    int ticks = waitTicks;
                    waitTicks = 0;
                    steps = 0; // предел действует на один отрезок между паузами
                    return new Result(Status.WAITING, ticks, null, null);
                }
            }
            if (quoting != null) throw new SpellError("unclosed");
            return new Result(Status.DONE, 0, null, null);
        } catch (SpellError e) {
            frames.clear();
            return new Result(Status.FAILED, 0, e.key, Rune.describe(current));
        }
    }

    private void advance(Loop loop) {
        if (loop.done >= loop.times) {
            frames.pop();
            return;
        }
        if (++steps > MAX_STEPS) throw new SpellError("too_long");
        if (loop.items != null) push(loop.items.get(loop.done));
        loop.done++;
        frames.push(new Frame(loop.code));
    }

    private void step(String signature, SpellHost host) {
        Rune rune = Rune.find(signature);
        if (quoteNext) {
            quoteNext = false;
            record(signature);
            return;
        }
        if (quoting != null) {
            if (rune == Rune.QUOTE) {
                quoting.add(signature);
                quoteNext = true;
                return;
            }
            if (rune == Rune.OPEN) quoteDepth++;
            if (rune == Rune.CLOSE && --quoteDepth == 0) {
                List<Object> list = new ArrayList<>();
                for (String s : quoting) list.add(new Glyph(s));
                quoting = null;
                push(list);
                return;
            }
            record(signature);
            return;
        }
        Double number = Rune.number(signature);
        if (number != null) {
            push(number);
            return;
        }
        Offset offset = Rune.offset(signature);
        if (offset != null) {
            push(offset);
            return;
        }
        if (rune == null) throw new SpellError("unknown");
        // лечение за здоровье давало бы больше жизней, чем забирает
        host.shardsOnly(rune == Rune.HEAL || rune == Rune.REGEN);
        if (rune.cost > 0) host.spend(rune.cost);
        apply(rune, host);
    }

    private void record(String signature) {
        if (quoting == null) {
            push(new Glyph(signature));
            return;
        }
        if (quoting.size() >= MAX_CODE) throw new SpellError("overflow");
        quoting.add(signature);
    }

    private void apply(Rune rune, SpellHost host) {
        switch (rune) {
            case OPEN -> { quoting = new ArrayList<>(); quoteDepth = 1; }
            case CLOSE -> throw new SpellError("unopened");
            case QUOTE -> quoteNext = true;
            case EXEC -> {
                // последняя руна цепочки без списка - это сам запуск заклинания
                if (atEnd() && !runnable()) return;
                call(code(pop()));
            }
            case IF -> {
                Object b = pop();
                Object a = pop();
                push(truthy(pop()) ? a : b);
            }
            case FOREACH -> {
                List<Object> items = list();
                enter(new Loop(code(pop()), List.copyOf(items), items.size()));
            }
            case REPEAT -> {
                int times = integer(0, MAX_LIST);
                enter(new Loop(code(pop()), null, times));
            }
            case HALT -> frames.clear();
            case WAIT -> waitTicks = integer(1, 1200);
            case WHEN -> {
                List<String> code = code(pop());
                if (truthy(pop())) call(code);
            }
            case STORE_AT -> {
                int slot = integer(0, SLOTS - 1);
                slots.put(slot, pop());
            }
            case LOAD_AT -> push(slots.getOrDefault(integer(0, SLOTS - 1), Nothing.NULL));
            case STORE -> memory = pop();
            case LOAD -> push(memory);

            case DUP -> push(peek(0));
            case DROP -> pop();
            case SWAP -> { Object b = pop(); Object a = pop(); push(b); push(a); }
            case OVER -> push(peek(1));
            case ROTATE -> { Object c = pop(); Object b = pop(); Object a = pop(); push(b); push(c); push(a); }
            case DEPTH -> push((double) stack.size());

            case SELF -> push(host.caster());
            case POSITION -> push(host.position(entity()));
            case EYES -> push(host.eyes(entity()));
            case LOOK -> push(host.look(entity()));
            case VELOCITY -> push(host.velocity(entity()));
            case HEALTH -> push(host.health(entity()));
            case RAY_BLOCK -> { Vec d = vec(); push(orNull(host.raycastBlock(vec(), d))); }
            case RAY_FACE -> { Vec d = vec(); push(orNull(host.raycastFace(vec(), d))); }
            case RAY_ENTITY -> { Vec d = vec(); push(orNull(host.raycastEntity(vec(), d))); }
            case AROUND -> {
                double radius = clamp(num(), 0, 16);
                List<Object> found = host.entitiesAround(vec(), radius);
                push(new ArrayList<>(found.subList(0, Math.min(found.size(), MAX_LIST))));
            }
            case IS_AIR -> push(host.isAir(vec()));
            case MANA -> push(host.mana() / 100);

            case ADD, SUB -> {
                Object b = pop();
                Object a = pop();
                double sign = rune == Rune.ADD ? 1 : -1;
                if (a instanceof Double x && b instanceof Double y) push(finite(x + sign * y));
                else if (a instanceof Vec u && b instanceof Vec v) push(finite(u.add(v.scale(sign))));
                else throw new SpellError("type");
            }
            case MUL -> {
                Object b = pop();
                Object a = pop();
                if (a instanceof Double x && b instanceof Double y) push(finite(x * y));
                else if (a instanceof Vec v && b instanceof Double k) push(finite(v.scale(k)));
                else if (a instanceof Double k && b instanceof Vec v) push(finite(v.scale(k)));
                else throw new SpellError("type");
            }
            case DIV -> {
                double k = num();
                if (k == 0) throw new SpellError("zero");
                Object a = pop();
                if (a instanceof Double x) push(finite(x / k));
                else if (a instanceof Vec v) push(finite(v.scale(1 / k)));
                else throw new SpellError("type");
            }
            case MOD -> {
                double b = num();
                if (b == 0) throw new SpellError("zero");
                push(num() % b);
            }
            case ABS -> {
                Object a = pop();
                if (a instanceof Double x) push(Math.abs(x));
                else if (a instanceof Vec v) push(finite(v.length()));
                else throw new SpellError("type");
            }
            case FLOOR -> {
                Object a = pop();
                if (a instanceof Double x) push(Math.floor(x));
                else if (a instanceof Vec v) push(new Vec(Math.floor(v.x()), Math.floor(v.y()), Math.floor(v.z())));
                else throw new SpellError("type");
            }
            case RANDOM -> push(random.nextDouble());
            case NORMALIZE -> push(vec().normalize());
            case VECTOR -> {
                Object z = pop();
                Object y = pop();
                push(finite(vector(pop(), y, z, host)));
            }
            case SPLIT -> { Vec v = vec(); push(v.x()); push(v.y()); push(v.z()); }
            case DOT -> { Vec v = vec(); push(finite(vec().dot(v))); }
            case CROSS -> { Vec v = vec(); push(finite(vec().cross(v))); }

            case TRUE -> push(Boolean.TRUE);
            case FALSE -> push(Boolean.FALSE);
            case NULL -> push(Nothing.NULL);
            case EQUALS -> push(Objects.equals(pop(), pop()));
            case GREATER -> { double b = num(); push(num() > b); }
            case LESS -> { double b = num(); push(num() < b); }
            case NOT -> push(!truthy(pop()));
            case AND -> { boolean b = truthy(pop()); push(truthy(pop()) && b); }
            case OR -> { boolean b = truthy(pop()); push(truthy(pop()) || b); }

            case EMPTY -> push(new ArrayList<>());
            case APPEND -> {
                Object x = pop();
                List<Object> out = new ArrayList<>(list());
                out.add(x);
                push(out);
            }
            case CONCAT -> {
                List<Object> b = list();
                List<Object> out = new ArrayList<>(list());
                out.addAll(b);
                push(out);
            }
            case INDEX -> {
                int i = integer(0, MAX_LIST);
                List<Object> from = list();
                push(i < from.size() ? from.get(i) : Nothing.NULL);
            }
            case SIZE -> push((double) list().size());

            case PUSH -> {
                Vec impulse = vec();
                Object target = entity();
                int p = boost(rune, host);
                double force = Math.min(impulse.length() * (1 + 0.5 * p), 4 + 2 * p);
                host.spend(force * force * 2);
                host.push(target, impulse.normalize().scale(force));
            }
            case AIM, AIM_NEAR -> {
                Object me = host.caster();
                Vec from = host.eyes(me);
                Vec dir = host.look(me);
                Vec block = host.raycastBlock(from, dir);
                if (block == null) throw new SpellError("no_aim");
                push(rune == Rune.AIM ? block : block.add(host.raycastFace(from, dir)));
            }
            case BLINK -> {
                double distance = clamp(numOr(1), -16, 16);
                Object target = entityOrSelf(host);
                host.spend(Math.abs(distance));
                host.blink(target, distance);
            }
            case BREAK -> area(rune, host, host::breakBlock);
            case PLACE -> area(rune, host, host::placeBlock);
            case LIGHT -> host.light(vec());
            case IGNITE -> area(rune, host, host::ignite);
            case EXTINGUISH -> area(rune, host, host::extinguish);
            case WATER -> host.water(vec());
            case FREEZE -> area(rune, host, host::freeze);
            case GROW -> area(rune, host, host::grow);
            case EXPLODE -> {
                double power = clamp(numOr(1), 0, 4);
                Vec at = vec();
                power += boost(rune, host);
                host.spend(power * 30);
                host.explode(at, power);
            }
            case LIGHTNING -> host.lightning(vec());
            case HEAL -> {
                double amount = clamp(numOr(1), 0, 20);
                Object target = entityOrSelf(host);
                int p = boost(rune, host);
                host.spend(amount * 4 * (1 + p));
                host.heal(target, amount * (1 + 0.5 * p));
            }
            case HARM -> {
                double amount = clamp(numOr(1), 0, 20);
                Object target = entity();
                int p = boost(rune, host);
                host.spend(amount * 3 * (1 + p));
                host.harm(target, amount * (1 + 0.5 * p));
            }
            case SPEED, JUMP, SLOW_FALL, LEVITATE, GLOW, NIGHT_VISION, SLOWNESS, REGEN, STRENGTH, RESISTANCE,
                    FIRE_WARD, BREATHING, INVISIBILITY, HASTE, POISON, WEAKNESS -> {
                double seconds = clamp(numOr(1), 0, 180);
                Object target = entityOrSelf(host);
                int p = boost(rune, host);
                host.spend(seconds * 0.5 * (1 + p));
                host.effect(target, SpellHost.Effect.valueOf(rune.name()), seconds, p);
            }
            case AMPLIFY -> potency = Math.min(MAX_POTENCY, potency + 1);
            case TELEPORT -> {
                Vec to = vec();
                Object target = entity();
                host.spend(host.travel(target, to) * 0.5);
                host.teleport(target, to);
            }
            case EXCHANGE -> {
                Object b = entity();
                host.exchange(entity(), b);
            }
            case BOLT -> {
                double damage = clamp(numOr(1), 0, 12);
                int p = boost(rune, host);
                host.spend(damage * 2 * (1 + p));
                int bounces = ricochets;
                ricochets = 0;
                host.bolt(damage * (1 + 0.5 * p), bounces);
            }
            case RICOCHET -> {
                int extra = (int) Math.floor(clamp(numOr(1), 0, 16));
                host.spend(extra * 20.0);
                ricochets = Math.min(16, ricochets + extra);
            }
            case CLEANSE -> host.cleanse(entityOrSelf(host));
            case COLLECT -> {
                double radius = clamp(numOr(1), 0, 12);
                host.collect(vec(), radius);
            }
            case HARVEST -> area(rune, host, host::harvest);
            case SMELT -> area(rune, host, host::smelt);
            case CHIME -> host.chime(vec());

            case HURT -> push(host.recentDamage(entity()));
            case FALL -> push(host.fallDistance(entity()));
            case SNEAK -> push(host.sneaking(entity()));
            case FOREVER -> enter(new Loop(code(pop()), null, Integer.MAX_VALUE));
            case DISPEL -> host.dispel();
            case UNFOLD -> host.unfold(code(pop()));
            case CRAFT -> push(orNull(host.craft(pop())));
            case PUT -> {
                Vec to = vec();
                Vec from = vectorOnTop() ? vec() : to;
                host.store(pop(), from, to);
            }
            case TAKE -> {
                int count = (int) clamp(numOr(1), 1, 576);
                Vec to = vec();
                Vec from = vectorOnTop() ? vec() : to;
                Object sample = pop();
                push(orNull(host.take(sample == Nothing.NULL ? null : sample, count, from, to)));
            }
            case ITEM_AIM -> push(orNull(host.lookedItem()));
            case WRITE -> {
                List<String> code = code(pop());
                host.write(entity(), code);
            }
            case READ -> {
                List<Object> out = new ArrayList<>();
                for (String s : host.read(entity())) out.add(new Glyph(s));
                push(out);
            }

            case UP -> push(new Vec(0, 1, 0));
            case MONSTERS, ANIMALS, PLAYERS, ITEMS -> {
                SpellHost.Kind kind = SpellHost.Kind.valueOf(rune.name());
                List<Object> out = new ArrayList<>();
                for (Object o : list()) if (host.is(o, kind)) out.add(o);
                push(out);
            }
            case MIN -> { double b = num(); push(Math.min(num(), b)); }
            case MAX -> { double b = num(); push(Math.max(num(), b)); }
            case ROUND -> push((double) Math.round(num()));
            case SQRT -> {
                double a = num();
                if (a < 0) throw new SpellError("math");
                push(Math.sqrt(a));
            }
            case DISTANCE -> { Vec v = vec(); push(finite(vec().sub(v).length())); }
            case RANGE_LIST -> {
                int n = integer(0, MAX_LIST);
                List<Object> out = new ArrayList<>(n);
                for (int i = 0; i < n; i++) out.add((double) i);
                push(out);
            }
            case REVERSE -> {
                List<Object> out = new ArrayList<>(list());
                Collections.reverse(out);
                push(out);
            }
            case CONTAINS -> { Object x = pop(); push(list().contains(x)); }
            case REMOVE -> {
                int i = integer(0, MAX_LIST);
                List<Object> out = new ArrayList<>(list());
                if (i < out.size()) out.remove(i);
                push(out);
            }
            case SPARK -> host.spark(vec());
            case PRINT -> host.say(format(peek(0)));
        }
    }

    private Vec vector(Object x, Object y, Object z, SpellHost host) {
        if (x instanceof Offset a && a.mode() == '^' || y instanceof Offset b && b.mode() == '^'
                || z instanceof Offset c && c.mode() == '^') {
            // координаты по взгляду имеют смысл только все вместе
            if (!(x instanceof Offset l && l.mode() == '^' && y instanceof Offset u && u.mode() == '^'
                    && z instanceof Offset f && f.mode() == '^')) throw new SpellError("type");
            Object me = host.caster();
            Vec forward = host.look(me).normalize();
            Vec left = new Vec(forward.z(), 0, -forward.x());
            left = left.length() < 1.0e-6 ? new Vec(1, 0, 0) : left.normalize();
            Vec up = forward.cross(left);
            return host.eyes(me).add(left.scale(l.value())).add(up.scale(u.value())).add(forward.scale(f.value()));
        }
        return new Vec(axis(x, 0, host), axis(y, 1, host), axis(z, 2, host));
    }

    private double axis(Object value, int axis, SpellHost host) {
        if (value instanceof Double d) return d;
        if (value instanceof Offset o) {
            Vec at = host.position(host.caster());
            return o.value() + (axis == 0 ? at.x() : axis == 1 ? at.y() : at.z());
        }
        throw new SpellError(value == Nothing.NULL ? "target" : "type");
    }

    private boolean vectorOnTop() {
        return !stack.isEmpty() && stack.get(stack.size() - 1) instanceof Vec;
    }

    private boolean atEnd() {
        return frames.peek() == root && root.next >= root.code.size();
    }

    /** Лежит ли наверху то, что можно исполнить. */
    private boolean runnable() {
        if (stack.isEmpty()) return false;
        Object top = stack.get(stack.size() - 1);
        return top instanceof Glyph || top instanceof List<?> l && l.stream().allMatch(o -> o instanceof Glyph);
    }

    /** Следующая руна попадёт в цитату или в скобки, а не исполнится. */
    boolean capturing() {
        return quoteNext || quoting != null;
    }

    /** Забирает накопленное усиление и доплачивает за него. */
    private int boost(Rune rune, SpellHost host) {
        int p = potency;
        potency = 0;
        if (p > 0 && rune.cost > 0) host.spend((double) rune.cost * p);
        return p;
    }

    private void call(List<String> code) {
        enter(new Frame(code));
    }

    private void enter(Object frame) {
        if (frames.size() >= MAX_FRAMES) throw new SpellError("recursion");
        frames.push(frame);
    }

    private List<String> code(Object value) {
        if (value instanceof Glyph g) return List.of(g.signature());
        if (value instanceof List<?> list) {
            List<String> out = new ArrayList<>(list.size());
            for (Object o : list) {
                if (!(o instanceof Glyph g)) throw new SpellError("type");
                out.add(g.signature());
            }
            return out;
        }
        throw new SpellError("type");
    }

    private void push(Object value) {
        if (stack.size() >= MAX_STACK) throw new SpellError("overflow");
        if (value instanceof List<?> && weight(value, 0) > MAX_WEIGHT) throw new SpellError("overflow");
        stack.add(value);
    }

    /** Ограничивает вложенные списки, чтобы заклинание не раздуло память сервера. */
    private static int weight(Object value, int depth) {
        if (!(value instanceof List<?> list)) return 1;
        if (depth >= MAX_DEPTH || list.size() > MAX_CODE) throw new SpellError("overflow");
        int total = 1;
        for (Object o : list) {
            total += weight(o, depth + 1);
            if (total > MAX_WEIGHT) return total;
        }
        return total;
    }

    private Object pop() {
        if (stack.isEmpty()) throw new SpellError("underflow");
        return stack.remove(stack.size() - 1);
    }

    private Object peek(int below) {
        if (stack.size() <= below) throw new SpellError("underflow");
        return stack.get(stack.size() - 1 - below);
    }

    private double num() {
        if (pop() instanceof Double d) return d;
        throw new SpellError("type");
    }

    /** Необязательное число: берётся, только если лежит наверху. */
    private double numOr(double fallback) {
        return !stack.isEmpty() && stack.get(stack.size() - 1) instanceof Double ? num() : fallback;
    }

    private Object entityOrSelf(SpellHost host) {
        return stack.isEmpty() ? host.caster() : entity();
    }

    private int integer(int min, int max) {
        return (int) clamp(Math.floor(num()), min, max);
    }

    /** Необязательное число сверху - радиус шара (0..3), под ним центр. */
    private void area(Rune rune, SpellHost host, java.util.function.Consumer<Vec> action) {
        int r = (int) Math.floor(clamp(numOr(0), 0, 3));
        Vec at = vec();
        if (r == 0) {
            action.accept(at);
            return;
        }
        host.spend((double) rune.cost * r * r);
        SpellError last = null;
        boolean any = false;
        for (int x = -r; x <= r; x++) {
            for (int y = -r; y <= r; y++) {
                for (int z = -r; z <= r; z++) {
                    if (x * x + y * y + z * z > r * (r + 1)) continue;
                    try {
                        action.accept(new Vec(at.x() + x, at.y() + y, at.z() + z));
                        any = true;
                    } catch (SpellError e) {
                        last = e; // неподходящие блоки пропускаются
                    }
                }
            }
        }
        if (!any && last != null) throw last;
    }

    private Vec vec() {
        Object value = pop();
        if (value instanceof Vec v) return v;
        throw new SpellError(value == Nothing.NULL ? "target" : "type");
    }

    @SuppressWarnings("unchecked")
    private List<Object> list() {
        if (pop() instanceof List<?> l) return (List<Object>) l;
        throw new SpellError("type");
    }

    private Object entity() {
        Object value = pop();
        if (value == Nothing.NULL) throw new SpellError("target");
        if (value instanceof Offset || value instanceof Double || value instanceof Vec || value instanceof Boolean
                || value instanceof List<?> || value instanceof Glyph) {
            throw new SpellError("type");
        }
        return value;
    }

    private static Object orNull(Object value) {
        return value == null ? Nothing.NULL : value;
    }

    private static boolean truthy(Object value) {
        if (value instanceof Boolean b) return b;
        if (value instanceof Double d) return d != 0;
        if (value instanceof List<?> l) return !l.isEmpty();
        return value != Nothing.NULL;
    }

    private static double clamp(double v, double min, double max) {
        return Math.max(min, Math.min(max, v));
    }

    private static double finite(double v) {
        if (!Double.isFinite(v)) throw new SpellError("math");
        return v;
    }

    private static Vec finite(Vec v) {
        finite(v.x());
        finite(v.y());
        finite(v.z());
        return v;
    }

    public static String format(Object value) {
        if (value instanceof Offset o) return o.mode() + (o.value() == 0 ? "" : format((Double) o.value()));
        if (value instanceof Double d) {
            if (d == Math.rint(d) && Math.abs(d) < 1.0e12) return Long.toString(d.longValue());
            return String.format(java.util.Locale.ROOT, "%.2f", d);
        }
        if (value instanceof Vec v) return "(" + format(v.x()) + ", " + format(v.y()) + ", " + format(v.z()) + ")";
        if (value instanceof Boolean b) return b ? "да" : "нет";
        if (value == Nothing.NULL) return "ничто";
        if (value instanceof Glyph g) return Rune.describe(g.signature());
        if (value instanceof List<?> l) {
            StringBuilder out = new StringBuilder("[");
            for (Object o : l) {
                if (out.length() > 1) out.append(", ");
                out.append(format(o));
                if (out.length() > 200) return out.append("…]").toString();
            }
            return out.append(']').toString();
        }
        return "существо";
    }
}
