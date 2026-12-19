package dev.toka.pl.tokaPortal.command;

import java.util.Locale;

/** Public spellings are advertised; aliases are accepted only when executing a command. */
enum CommandAction {
    POINT("point", "tpp"), SET("set", "add"), DELETE("delete", "del");

    final String word;
    private final String alias;

    CommandAction(String word, String alias) {
        this.word = word;
        this.alias = alias;
    }

    String normalize(String input) {
        String value = input.toLowerCase(Locale.ROOT);
        return alias.equals(value) ? word : value;
    }

    static String pointOperation(String input) {
        return DELETE.normalize(SET.normalize(input));
    }
}
