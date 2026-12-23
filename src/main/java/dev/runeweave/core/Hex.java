package dev.runeweave.core;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/** Геометрия гексагональной сетки в осевых координатах (q, r). */
public final class Hex {
    private Hex() {}

    /** Направления по часовой стрелке, начиная с востока (ось Y экрана смотрит вниз). */
    public static final int[][] DIRS = {{1, 0}, {0, 1}, {-1, 1}, {-1, 0}, {0, -1}, {1, -1}};

    public record Point(int q, int r) {
        public Point step(int dir) {
            return new Point(q + DIRS[dir][0], r + DIRS[dir][1]);
        }

        /** Направление к соседней точке или -1, если точки не соседние. */
        public int directionTo(Point other) {
            for (int d = 0; d < 6; d++) {
                if (step(d).equals(other)) return d;
            }
            return -1;
        }
    }

    private static final String TURNS = "wedsaq";

    /** Превращает путь по точкам в подпись из поворотов. Подпись не зависит от начального направления. */
    public static String signature(List<Point> path) {
        StringBuilder out = new StringBuilder();
        for (int i = 2; i < path.size(); i++) {
            int before = path.get(i - 2).directionTo(path.get(i - 1));
            int after = path.get(i - 1).directionTo(path.get(i));
            out.append(TURNS.charAt(Math.floorMod(after - before, 6)));
        }
        return out.toString();
    }

    public static List<Point> path(Point start, int startDir, String signature) {
        List<Point> points = new ArrayList<>();
        points.add(start);
        int dir = startDir;
        Point p = start.step(dir);
        points.add(p);
        for (char c : signature.toCharArray()) {
            dir = (dir + TURNS.indexOf(c)) % 6;
            p = p.step(dir);
            points.add(p);
        }
        return points;
    }

    public record Edge(Point a, Point b) {
        public static Edge of(Point a, Point b) {
            boolean ordered = a.q() < b.q() || (a.q() == b.q() && a.r() < b.r());
            return ordered ? new Edge(a, b) : new Edge(b, a);
        }
    }

    public static boolean usesEdge(List<Point> path, Point a, Point b) {
        Edge edge = Edge.of(a, b);
        for (int i = 1; i < path.size(); i++) {
            if (Edge.of(path.get(i - 1), path.get(i)).equals(edge)) return true;
        }
        return false;
    }

    /** Рёбра всех штрихов без повторов: порядок и направление рисования не важны. */
    public static Set<Edge> edges(Collection<List<Point>> strokes) {
        Set<Edge> out = new HashSet<>();
        for (List<Point> stroke : strokes) {
            for (int i = 1; i < stroke.size(); i++) out.add(Edge.of(stroke.get(i - 1), stroke.get(i)));
        }
        return out;
    }

    /** Ключ формы: одинаков при любом сдвиге и повороте на 60 градусов, но не при отражении. */
    public static String shapeKey(Set<Edge> edges) {
        String best = null;
        List<Edge> turned = new ArrayList<>(edges);
        for (int turn = 0; turn < 6; turn++) {
            int minQ = Integer.MAX_VALUE, minR = Integer.MAX_VALUE;
            for (Edge e : turned) {
                for (Point p : new Point[]{e.a(), e.b()}) {
                    if (p.q() < minQ || (p.q() == minQ && p.r() < minR)) {
                        minQ = p.q();
                        minR = p.r();
                    }
                }
            }
            List<String> parts = new ArrayList<>(turned.size());
            for (Edge e : turned) {
                Edge moved = Edge.of(new Point(e.a().q() - minQ, e.a().r() - minR),
                        new Point(e.b().q() - minQ, e.b().r() - minR));
                parts.add(moved.a().q() + "," + moved.a().r() + "," + moved.b().q() + "," + moved.b().r());
            }
            Collections.sort(parts);
            String key = String.join(";", parts);
            if (best == null || key.compareTo(best) < 0) best = key;
            turned.replaceAll(e -> Edge.of(rotate(e.a()), rotate(e.b())));
        }
        return best;
    }

    private static Point rotate(Point p) {
        return new Point(-p.r(), p.q() + p.r());
    }

    public static String shapeKey(String signature) {
        return shapeKey(edges(List.of(path(new Point(0, 0), 0, signature))));
    }

    /** Можно ли начертить подпись, не проводя ни одно ребро дважды. */
    public static boolean drawable(String signature) {
        for (char c : signature.toCharArray()) {
            if (c == 's' || TURNS.indexOf(c) < 0) return false;
        }
        List<Point> points = path(new Point(0, 0), 0, signature);
        Set<Edge> seen = new HashSet<>();
        for (int i = 1; i < points.size(); i++) {
            if (!seen.add(Edge.of(points.get(i - 1), points.get(i)))) return false;
        }
        return true;
    }
}
