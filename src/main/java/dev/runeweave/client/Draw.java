package dev.runeweave.client;

import dev.runeweave.core.Hex;
import net.minecraft.client.gui.GuiGraphics;

import java.util.List;

final class Draw {
    private Draw() {}

    static float x(Hex.Point p, float originX, float size) {
        return originX + size * (p.q() + p.r() / 2f);
    }

    static float y(Hex.Point p, float originY, float size) {
        return originY + size * p.r() * 0.866f;
    }

    static void line(GuiGraphics g, float x1, float y1, float x2, float y2, int thickness, int color) {
        int steps = (int) Math.max(Math.abs(x2 - x1), Math.abs(y2 - y1)) + 1;
        for (int i = 0; i <= steps; i++) {
            float t = i / (float) steps;
            int px = Math.round(x1 + (x2 - x1) * t) - thickness / 2;
            int py = Math.round(y1 + (y2 - y1) * t) - thickness / 2;
            g.fill(px, py, px + thickness, py + thickness, color);
        }
    }

    /** Узор руны; белая точка отмечает начало. */
    static void path(GuiGraphics g, List<Hex.Point> path, float ox, float oy, float size, int color) {
        for (int i = 1; i < path.size(); i++) {
            line(g, x(path.get(i - 1), ox, size), y(path.get(i - 1), oy, size),
                    x(path.get(i), ox, size), y(path.get(i), oy, size), 2, color);
        }
        int sx = Math.round(x(path.get(0), ox, size));
        int sy = Math.round(y(path.get(0), oy, size));
        g.fill(sx - 2, sy - 2, sx + 2, sy + 2, 0xFFFFFFFF);
    }

    /** Рисует подпись, вписанную в квадрат с центром (cx, cy). */
    static void icon(GuiGraphics g, String signature, float cx, float cy, float box, int color) {
        List<Hex.Point> path = Hex.path(new Hex.Point(0, 0), 0, signature);
        float minX = Float.MAX_VALUE, maxX = -Float.MAX_VALUE, minY = Float.MAX_VALUE, maxY = -Float.MAX_VALUE;
        for (Hex.Point p : path) {
            minX = Math.min(minX, x(p, 0, 1));
            maxX = Math.max(maxX, x(p, 0, 1));
            minY = Math.min(minY, y(p, 0, 1));
            maxY = Math.max(maxY, y(p, 0, 1));
        }
        float size = Math.min(12, box / Math.max(1, Math.max(maxX - minX, maxY - minY)));
        path(g, path, cx - size * (minX + maxX) / 2, cy - size * (minY + maxY) / 2, size, color);
    }
}
