package dev.runeweave.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import dev.runeweave.core.Hex;
import dev.runeweave.core.Rune;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;

import java.util.List;

final class Draw {
    private Draw() {}

    static final int GOLD = 0xFFFFD27F;

    static float x(Hex.Point p, float originX, float size) {
        return originX + size * (p.q() + p.r() / 2f);
    }

    static float y(Hex.Point p, float originY, float size) {
        return originY + size * p.r() * 0.866f;
    }

    static int alpha(int color, int a) {
        return (color & 0x00FFFFFF) | (a << 24);
    }

    static int color(Rune rune) {
        if (rune == null) return 0xFFFF6666;
        return switch (rune.category) {
            case "Связки" -> 0xFFFFD27F;
            case "Стек" -> 0xFFB8C4FF;
            case "Взор" -> 0xFF7FE3FF;
            case "Расчёт" -> 0xFF9CFF9C;
            case "Логика" -> 0xFFFFB07F;
            case "Списки" -> 0xFF7FFFD4;
            default -> 0xFFD79BFF;
        };
    }

    static int color(String token) {
        return Rune.number(token) != null ? 0xFF9CFF9C : color(Rune.find(token));
    }

    static void line(GuiGraphics g, float x1, float y1, float x2, float y2, float thickness, int color) {
        float dx = x2 - x1;
        float dy = y2 - y1;
        float length = (float) Math.sqrt(dx * dx + dy * dy);
        PoseStack pose = g.pose();
        pose.pushPose();
        pose.translate(x1, y1, 0);
        pose.mulPose(Axis.ZP.rotation((float) Math.atan2(dy, dx)));
        pose.translate(0, -thickness / 2, 0);
        pose.scale(length, thickness, 1);
        g.fill(0, 0, 1, 1, color);
        pose.popPose();
    }

    /** Кружок из двух перекрещенных прямоугольников. */
    static void dot(GuiGraphics g, float x, float y, int radius, int color) {
        int px = Math.round(x);
        int py = Math.round(y);
        g.fill(px - radius, py - radius + 1, px + radius, py + radius - 1, color);
        g.fill(px - radius + 1, py - radius, px + radius - 1, py + radius, color);
    }

    /** Светящийся узор: ореол, тело и белая сердцевина. */
    static void glow(GuiGraphics g, List<List<Hex.Point>> strokes, float ox, float oy, float size, int color) {
        for (int pass = 0; pass < 3; pass++) {
            float thickness = pass == 0 ? 7 : pass == 1 ? 3 : 1;
            int tint = pass == 0 ? alpha(color, 0x38) : pass == 1 ? alpha(color, 0xE0) : 0xD0FFFFFF;
            for (List<Hex.Point> path : strokes) {
                for (int i = 1; i < path.size(); i++) {
                    line(g, x(path.get(i - 1), ox, size), y(path.get(i - 1), oy, size),
                            x(path.get(i), ox, size), y(path.get(i), oy, size), thickness, tint);
                }
            }
        }
        for (List<Hex.Point> path : strokes) {
            for (Hex.Point p : path) dot(g, x(p, ox, size), y(p, oy, size), 2, color);
        }
    }

    /** Узор руны, вписанный в квадрат с центром (cx, cy). */
    static void icon(GuiGraphics g, String signature, float cx, float cy, float box, int color) {
        List<Hex.Point> path = Hex.path(new Hex.Point(0, 0), 0, signature);
        float minX = Float.MAX_VALUE, maxX = -Float.MAX_VALUE, minY = Float.MAX_VALUE, maxY = -Float.MAX_VALUE;
        for (Hex.Point p : path) {
            minX = Math.min(minX, x(p, 0, 1));
            maxX = Math.max(maxX, x(p, 0, 1));
            minY = Math.min(minY, y(p, 0, 1));
            maxY = Math.max(maxY, y(p, 0, 1));
        }
        float size = Math.min(24, box / Math.max(1, Math.max(maxX - minX, maxY - minY)));
        float ox = cx - size * (minX + maxX) / 2;
        float oy = cy - size * (minY + maxY) / 2;
        if (box > 20) {
            glow(g, List.of(path), ox, oy, size, color);
        } else {
            for (int i = 1; i < path.size(); i++) {
                line(g, x(path.get(i - 1), ox, size), y(path.get(i - 1), oy, size),
                        x(path.get(i), ox, size), y(path.get(i), oy, size), 1, color);
            }
        }
    }

    /** Значок любого элемента заклинания: узор, число или знак вопроса. */
    static void token(GuiGraphics g, Font font, String token, int cx, int cy) {
        Rune rune = Rune.find(token);
        if (rune != null) icon(g, rune.signature, cx, cy, 11, color(rune));
        else g.drawCenteredString(font, Rune.number(token) != null ? "#" : "?", cx, cy - 4, color(token));
    }

    static void frame(GuiGraphics g, int x1, int y1, int x2, int y2) {
        g.fillGradient(x1, y1, x2, y2, 0xE0191230, 0xE00C0A1A);
        g.renderOutline(x1, y1, x2 - x1, y2 - y1, 0xFF6B4FA8);
        g.renderOutline(x1 + 1, y1 + 1, x2 - x1 - 2, y2 - y1 - 2, 0x406B4FA8);
    }
}
