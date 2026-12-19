package dev.toka.pl.tokaPortal.tpa;

import cn.nukkit.Player;
import cn.nukkit.Server;
import dev.toka.pl.tokaPortal.Main;
import dev.toka.pl.tokaPortal.integration.Services;
import org.junit.jupiter.api.Test;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ForcePermissionTest {
    @Test void losingForcePermissionCancelsBothDirectionsAndTheirTimers() throws Exception {
        var field = TpaFlow.class.getDeclaredField("requests"); field.setAccessible(true);
        var requests = (TpaRequests) field.get(null);
        var tick = TpaFlow.class.getDeclaredMethod("tick", TpaRequests.Request.class); tick.setAccessible(true);
        for (var kind : List.of(TpaRequests.Kind.FORCE, TpaRequests.Kind.PULL)) {
            Player from = mock(Player.class), to = mock(Player.class); UUID a = UUID.randomUUID(), b = UUID.randomUUID();
            when(from.isOnline()).thenReturn(true); when(to.isOnline()).thenReturn(true);
            Server server = mock(Server.class); when(server.getOnlinePlayers()).thenReturn(Map.of(a, from, b, to));
            var sender = mock(Services.PlayerInfo.class); var target = mock(Services.PlayerInfo.class);
            when(sender.tpaTier()).thenReturn(TpaRules.Tier.NORMAL);
            var request = new TpaRequests.Request(a, b, kind, 1); AtomicInteger ended = new AtomicInteger(); request.onEnd(ended::incrementAndGet);
            try (var servers = mockStatic(Server.class); var services = mockStatic(Services.class); var messages = mockStatic(Main.class)) {
                servers.when(Server::getInstance).thenReturn(server);
                services.when(() -> Services.getPlayerInfo(from)).thenReturn(sender); services.when(() -> Services.getPlayerInfo(to)).thenReturn(target);
                messages.when(() -> Main.text("err.tpaPermissionRevoked")).thenReturn("cancelled");
                requests.add(request); tick.invoke(null, request);
                assertNull(requests.forTarget(b)); assertEquals(1, ended.get());
                verify(sender).sendText("cancelled"); verify(target).sendText("cancelled");
                verify(from, never()).getLocation(); verify(to, never()).getLocation();
            } finally { requests.remove(request); }
        }
    }
}
