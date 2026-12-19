package dev.toka.pl.tokaPortal.command;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.*;

class CommandActionTest {
    @Test void advertisedSpellingsExcludeAliases() {
        var choices = CommandSuggestions.fixed("action", false, "test", CommandAction.POINT.word,
                CommandAction.SET.word, CommandAction.DELETE.word);
        assertEquals(List.of("point", "set", "delete"), choices.enumData.getValues());
    }

    @Test void oldAndFullSpellingsResolveToTheSameAction() {
        assertEquals("point", CommandAction.POINT.normalize("tpp"));
        assertEquals("point", CommandAction.POINT.normalize("point"));
        for (String word : List.of("set", "add", "SET", "ADD"))
            assertEquals("set", CommandAction.pointOperation(word));
        for (String word : List.of("delete", "del", "DELETE", "DEL")) {
            assertEquals("delete", CommandAction.pointOperation(word));
            assertEquals("delete", CommandAction.DELETE.normalize(word));
        }
        assertEquals("status", CommandAction.pointOperation("status"));
        assertEquals("add", CommandAction.DELETE.normalize("add"));
    }

    @Test void aliasesWorkRegardlessOfServerLocale() {
        Locale before = Locale.getDefault();
        try {
            Locale.setDefault(Locale.forLanguageTag("tr-TR"));
            assertEquals("point", CommandAction.POINT.normalize("POINT"));
        } finally { Locale.setDefault(before); }
    }
}
