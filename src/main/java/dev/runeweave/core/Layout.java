package dev.runeweave.core;

import java.util.ArrayList;
import java.util.List;

/** Где руна лежит на холсте: страница и штрихи. Строка "2|0,0,015;3,1,2": начало штриха и направления. */
public record Layout(int page, List<List<Hex.Point>> strokes) {
    public static final int MAX_PAGES = 64;
    public static final int MAX_LENGTH = 1500;

    public String encode() {
        StringBuilder out = new StringBuilder().append(page);
        if (strokes != null) {
            char separator = '|';
            for (List<Hex.Point> stroke : strokes) {
                out.append(separator);
                separator = ';';
                out.append(stroke.get(0).q()).append(',').append(stroke.get(0).r()).append(',');
                for (int i = 1; i < stroke.size(); i++) out.append(stroke.get(i - 1).directionTo(stroke.get(i)));
            }
        }
        // слишком сложный рисунок не сохраняется: руна разложится заново
        return out.length() > MAX_LENGTH ? Integer.toString(page) : out.toString();
    }

    /** Разбор с защитой от мусора: при ошибке страница -1 и без штрихов. */
    public static Layout decode(String text) {
        try {
            int bar = text.indexOf('|');
            int page = Integer.parseInt(bar < 0 ? text : text.substring(0, bar));
            if (page < 0 || page >= MAX_PAGES) return new Layout(-1, null);
            if (bar < 0) return new Layout(page, null);
            List<List<Hex.Point>> strokes = new ArrayList<>();
            for (String part : text.substring(bar + 1).split(";")) {
                List<Hex.Point> stroke = new ArrayList<>();
                String[] xyd = part.split(",");
                Hex.Point point = new Hex.Point(Integer.parseInt(xyd[0]), Integer.parseInt(xyd[1]));
                stroke.add(point);
                for (char c : xyd[2].toCharArray()) {
                    point = point.step(Integer.parseInt(String.valueOf(c)));
                    stroke.add(point);
                }
                strokes.add(List.copyOf(stroke));
            }
            return new Layout(page, List.copyOf(strokes));
        } catch (RuntimeException e) {
            return new Layout(-1, null);
        }
    }
}
