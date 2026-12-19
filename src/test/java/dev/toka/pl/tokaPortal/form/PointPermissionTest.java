package dev.toka.pl.tokaPortal.form;

import cn.nukkit.Player;
import dev.toka.pl.tokaPortal.Main;
import dev.toka.pl.tokaPortal.command.PortalCommand;
import org.junit.jupiter.api.Test;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.Mockito.*;

class PointPermissionTest {
    @Test void revokedPermissionBlocksWritesBeforeAccessingStorage() {
        Player player = mock(Player.class);
        when(player.hasPermission("tokaPortal.points.manage")).thenReturn(false);
        try (var messages = mockStatic(Main.class)) {
            messages.when(() -> Main.text("err.noPermission")).thenReturn("denied");
            assertFalse(PortalCommand.addPoint(player, "new", "point"));
            assertFalse(PortalCommand.delPoint(player, "existing"));
            PointWindows.open(player);
            verify(player, times(3)).sendMessage("denied");
            verify(player, never()).getLocation();
        }
    }
}
