package com.kosmoduck.kosmoera.story;

import java.util.List;

/** Деревья диалогов. У каждого узла ровно три ответа. */
public final class Dialogues {
    public static final String START = "greet";
    public static final List<String> NODES = List.of("greet", "about", "news", "where", "memory", "thanks");

    /** next == null и cutscene == null — конец разговора. */
    public record Option(String textKey, String next, String cutscene) {}
    public record Node(String id, String textKey, List<Option> options) {}

    private Dialogues() {}

    private static Option to(String key, String next) { return new Option("dialogue.kosmoera.option." + key, next, null); }
    private static Option bye() { return to("bye", null); }

    public static Node node(HeroType hero, String id) {
        List<Option> options = switch (id) {
            case "greet" -> List.of(to("about", "about"), to("news", "news"), bye());
            case "about" -> List.of(to("memory", "memory"), to("news", "news"), bye());
            case "news" -> List.of(to("where", "where"), to("about", "about"), bye());
            case "where" -> List.of(to("take", "thanks"), to("back", START), bye());
            case "memory" -> List.of(new Option("dialogue.kosmoera.option.demo", null, Cutscenes.TEST),
                    to("back", START), bye());
            case "thanks" -> List.of(to("back", START), to("news", "news"), bye());
            default -> null;
        };
        if (options == null) return null;
        String owner = id.equals("greet") || id.equals("about") ? hero.id() : "common";
        return new Node(id, "dialogue.kosmoera." + owner + "." + id, options);
    }
}
