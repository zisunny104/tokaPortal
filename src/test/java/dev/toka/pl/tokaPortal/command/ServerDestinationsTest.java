package dev.toka.pl.tokaPortal.command;

import dev.toka.pl.tokaPortal.utils.ServerTransfers;
import org.junit.jupiter.api.Test;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class ServerDestinationsTest {
    private Map<String, Object> row(String id, String name, Object port) {
        return Map.of("id", id, "name", name, "host", "play.example.net", "port", port);
    }
    @Test void duplicateIdsAndInvalidEntriesAreExcludedWithoutLosingValidDestinations() {
        List<String> warnings = new ArrayList<>();
        var entries = ServerTransfers.parse(List.of(row("one", "一", 19132), row("two", "二", 19133), row("two", "另一個", 19134), row("bad", "錯誤", 65536), row("UPPER", "錯誤", 19132)), warnings::add);
        assertEquals(List.of("one"), entries.stream().map(ServerTransfers.Destination::id).toList());
        assertEquals(3, warnings.size());
    }
    @Test void duplicateNamesRequireAnIdAndIdsWinOverNames() {
        var entries = ServerTransfers.parse(List.of(row("one", "生存服", 19132), row("two", "生存服", 19133), row("three", "one", 19134)), ignored -> {});
        assertEquals(2, ServerTransfers.matches(entries, "生存服").size());
        assertEquals("one", ServerTransfers.matches(entries, "ONE").getFirst().id());
        assertTrue(ServerTransfers.matches(entries, "unknown").isEmpty());
    }
}
