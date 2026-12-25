package dev.runeweave.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/** Заклинание одной строкой, чтобы копировать и пересылать: "SELF 60 NIGHT_VISION", "|" - новая страница. */
public final class SpellText {
    private SpellText() {}

    public record Token(String signature, int page) {}

    public static String write(List<Token> tokens) {
        StringBuilder out = new StringBuilder();
        int page = 0;
        for (Token token : tokens) {
            while (page < token.page()) {
                out.append(" |");
                page++;
            }
            Rune rune = Rune.find(token.signature());
            Double number = Rune.number(token.signature());
            Spell.Offset offset = Rune.offset(token.signature());
            if (rune == null && number == null && offset == null) continue;
            out.append(' ').append(rune != null ? rune.name()
                    : number != null ? Spell.format(number) : Spell.format(offset));
        }
        return out.toString().trim();
    }

    /** null, если в строке есть незнакомое слово или она слишком длинная. */
    public static List<Token> read(String text, int max) {
        List<Token> out = new ArrayList<>();
        int page = 0;
        for (String word : text.trim().split("\\s+")) {
            if (word.isEmpty()) continue;
            if (word.equals("|")) {
                page = Math.min(Layout.MAX_PAGES - 1, page + 1);
                continue;
            }
            String signature = null;
            for (Rune rune : Rune.values()) {
                if (rune.name().equals(word.toUpperCase(Locale.ROOT))) signature = rune.signature;
            }
            if (signature == null && Rune.isValue(Rune.NUMBER_PREFIX + word)) {
                signature = Rune.NUMBER_PREFIX + word;
            }
            if (signature == null || out.size() >= max) return null;
            out.add(new Token(signature, page));
        }
        return out;
    }
}
