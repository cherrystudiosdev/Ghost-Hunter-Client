package dev.ghosthunter.client.util;

import java.util.List;
import java.util.Locale;

public record CommandLine(String name, List<String> args) {
    public static final int MAX_LENGTH = 256;

    public CommandLine { args = List.copyOf(args); }

    public static CommandLine parse(String text) {
        if (text == null || text.length() < 2 || text.length() > MAX_LENGTH
                || text.charAt(0) != '.' || text.codePoints().anyMatch(Character::isISOControl)) return null;
        String[] tokens = text.substring(1).strip().split(" +");
        if (!tokens[0].matches("[A-Za-z]{1,24}") || tokens.length > 5) return null;
        return new CommandLine(tokens[0].toLowerCase(Locale.ROOT), List.of(tokens).subList(1, tokens.length));
    }
}

