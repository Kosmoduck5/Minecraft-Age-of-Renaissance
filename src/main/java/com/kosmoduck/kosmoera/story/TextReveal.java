package com.kosmoduck.kosmoera.story;

import java.util.ArrayList;
import java.util.List;

/** Эффект печатной машинки по заранее разбитым строкам (слова не прыгают между строками). */
public final class TextReveal {
    private TextReveal() {}

    public static int length(List<String> lines) {
        int n = 0;
        for (String s : lines) n += s.length();
        return n;
    }

    public static List<String> reveal(List<String> lines, int chars) {
        List<String> out = new ArrayList<>(lines.size());
        for (String line : lines) {
            int take = Math.max(0, Math.min(line.length(), chars));
            out.add(line.substring(0, take));
            chars -= line.length();
        }
        return out;
    }

    /** Нужен ли «щелчок» голоса: среди новых символов есть буква на каждой третьей позиции. */
    public static boolean click(String text, int from, int to) {
        for (int i = Math.max(0, from); i < Math.min(to, text.length()); i++) {
            if (i % 3 == 0 && Character.isLetterOrDigit(text.charAt(i))) return true;
        }
        return false;
    }
}
