package dev.toka.pl.tokaPortal.integration;

import cn.nukkit.Player;
import cn.nukkit.level.Location;
import cn.nukkit.plugin.Plugin;
import dev.toka.pl.tokaPortal.Main;
import dev.toka.pl.tokaPortal.point.PublicPoints;
import dev.toka.pl.tokaPortal.point.teleportPoint;
import dev.toka.pl.tokaPortal.utils.Portal;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.CompletionStage;
import java.util.function.BiFunction;
import java.util.function.BiPredicate;
import java.util.function.Function;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.*;

class NpcLinkTest {
    private static final Map<String, BiFunction<Player, Map<String, String>, CompletionStage<Map<String, String>>>> RUN = new HashMap<>();

    public static final class Api {
        public static void registerAction(Plugin owner, String id, String name, String description, String[] required, String[] optional,
                BiPredicate<Player, Map<String, String>> available, BiFunction<Player, Map<String, String>, CompletionStage<Map<String, String>>> run) {
            RUN.put(id, run);
        }

        public static void registerActionCheck(Plugin owner, String id, Function<Map<String, String>, String> check) {}
    }

    private static String point(Player player) {
        return RUN.get("portal.point").apply(player, Map.of("point", "a")).toCompletableFuture().join().get("result");
    }

    @Test void resultFollowsTheTeleport() throws Exception {
        Main plugin = mock(Main.class);
        when(plugin.getPublicPoints()).thenReturn(mock(PublicPoints.class));
        new NpcLink(plugin).register(Api.class);
        Player player = mock(Player.class);
        teleportPoint found = mock(teleportPoint.class);
        Location there = mock(Location.class);
        when(found.getLocation()).thenReturn(there);
        when(found.getInfo()).thenReturn("A");
        try (var points = mockStatic(teleportPoint.class); var portal = mockStatic(Portal.class)) {
            assertEquals("closed", point(player));
            points.when(() -> teleportPoint.getPoint("a")).thenReturn(found);
            assertEquals("failed", point(player));
            portal.when(() -> Portal.portal(player, there, "A")).thenReturn(true);
            assertEquals("done", point(player));
        }
    }
}
