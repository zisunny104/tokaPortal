package dev.toka.pl.tokaPortal.command;

import cn.nukkit.Player;
import dev.toka.pl.tokaPortal.Main;
import dev.toka.pl.tokaPortal.utils.ServerTransfers;
import dev.toka.pl.tokaPortal.utils.PortalWindow;
import dev.toka.pl.tokaPortal.form.ListMenu;
import java.util.*;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class TpsCommandTest {
    @Test void completionPacketHasOnlyPermittedRoutesAndEncodesNames() {
        Player player = mock(Player.class); cn.nukkit.Server server = mock(cn.nukkit.Server.class);
        var language = mock(cn.nukkit.lang.BaseLang.class);
        when(player.getServer()).thenReturn(server); when(server.getLanguage()).thenReturn(language);
        when(language.translateString(anyString())).thenAnswer(call -> call.getArgument(0));
        when(player.hasPermission(TpsCommand.PERMISSION)).thenReturn(true);
        try (var main = mockStatic(Main.class); var servers = mockStatic(ServerTransfers.class, CALLS_REAL_METHODS)) {
            main.when(() -> Main.text(anyString(), any(Object[].class))).thenAnswer(call -> call.getArgument(0));
            servers.when(() -> ServerTransfers.available(player)).thenReturn(List.of(new ServerTransfers.Destination("survival", "生存服", "play.example.net", 19132, "")));
            var command = new TpsCommand(); var data = command.generateCustomCommandData(player);
            assertEquals(3, data.versions.getFirst().overloads.size());
            assertTrue(data.versions.getFirst().overloads.values().stream().allMatch(o -> o.input.parameters.length == 1));
            var packet = new cn.nukkit.network.protocol.AvailableCommandsPacket();
            packet.commands = new LinkedHashMap<>(); packet.commands.put("tps", data);
            assertDoesNotThrow(packet::encode);
            when(player.hasPermission(TpsCommand.DIRECT)).thenReturn(true);
            assertEquals(4, command.generateCustomCommandData(player).versions.getFirst().overloads.size());
            when(player.hasPermission(TpsCommand.PERMISSION)).thenReturn(false);
            assertEquals(2, command.generateCustomCommandData(player).versions.getFirst().overloads.size());
            when(player.hasPermission(TpsCommand.DIRECT)).thenReturn(false);
            assertNull(command.generateCustomCommandData(player));
        }
    }

    @Test void aStaleListCannotTransferToAnOldAddress() {
        Player player = mock(Player.class); when(player.hasPermission(TpsCommand.PERMISSION)).thenReturn(true);
        var old = new ServerTransfers.Destination("one", "生存服", "old.example.net", 19132, "");
        var changed = new ServerTransfers.Destination("one", "生存服", "new.example.net", 19133, "");
        try (var main = mockStatic(Main.class); var servers = mockStatic(ServerTransfers.class, CALLS_REAL_METHODS); var windows = mockStatic(PortalWindow.class)) {
            servers.when(() -> ServerTransfers.available(player)).thenReturn(List.of(old));
            var list = mock(ListMenu.class);
            @SuppressWarnings("unchecked") var entries = (List<ListMenu.Item>[]) new List<?>[1];
            windows.when(() -> PortalWindow.list(eq("serverTransfer.list"), anyList(), any())).thenAnswer(call -> { entries[0] = call.getArgument(1); return list; });
            TpsCommand.openList(player);
            assertEquals("生存服 [one]", entries[0].getFirst().text());
            servers.when(() -> ServerTransfers.available(player)).thenReturn(List.of(changed));
            entries[0].getFirst().action().accept(player);
            verify(player, never()).transfer(anyString(), anyInt());
            var command = new TpsCommand(); command.execute(player, "tps", new String[]{"one"});
            verify(player).transfer("new.example.net", 19133);
            servers.when(() -> ServerTransfers.available(player)).thenReturn(List.of());
            entries[0].getFirst().action().accept(player);
            verify(player, times(1)).transfer(anyString(), anyInt());
        }
    }

    @Test void acceptsHostsAndRejectsUrlsAndMalformedNames() {
        assertEquals("play.example.net", TpsCommand.host("play.example.net"));
        assertEquals("127.0.0.1", TpsCommand.host("127.0.0.1"));
        assertEquals("::1", TpsCommand.host("[::1]"));
        assertEquals("::ffff:192.0.2.1", TpsCommand.host("::ffff:192.0.2.1"));
        assertEquals("play.example.net", TpsCommand.host("play.example.net."));
        for (String bad : new String[]{"", "https://example.net", "host:19132", "bad host", "a..net", "-bad.net", "host/path", "256.1.2.3", "127.1", "fe80::1%eth0"}) assertNull(TpsCommand.host(bad), bad);
    }

    @Test void onlyValidAuthorizedRequestsTransferTheCaller() {
        Player player = mock(Player.class);
        try (var main = mockStatic(Main.class)) {
            var command = new TpsCommand();
            command.execute(player, "tps", new String[]{"127.0.0.1", "19132"});
            verify(player, never()).transfer(anyString(), anyInt());
            when(player.hasPermission(TpsCommand.DIRECT)).thenReturn(true);
            for (String port : new String[]{"0", "65536", "abc", "-1"}) command.execute(player, "tps", new String[]{"127.0.0.1", port});
            command.execute(player, "tps", new String[]{"https://example.net", "19132"});
            verify(player, never()).transfer(anyString(), anyInt());
            command.execute(player, "tps", new String[]{"play.example.net", "19132"});
            verify(player).transfer("play.example.net", 19132);
        }
    }
}
