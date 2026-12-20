package dev.toka.pl.tokaPortal.form;

import cn.nukkit.Player;
import cn.nukkit.event.player.PlayerFormRespondedEvent;
import cn.nukkit.form.window.FormWindow;
import cn.nukkit.form.window.FormWindowSimple;
import dev.toka.pl.tokaPortal.Main;
import dev.toka.pl.tokaPortal.form.home.HomeWindows;
import dev.toka.pl.tokaPortal.point.HomePoint;
import dev.toka.pl.tokaPortal.provider.BaseDataProvider;
import dev.toka.pl.tokaPortal.utils.HomeRules;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import java.util.concurrent.atomic.AtomicInteger;
import org.mockito.ArgumentCaptor;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class HomeNavigationTest {
    @AfterEach void cleanup() { Registry.clear(); }

    @Test void emptyHomesOfferCreationAndFullHomesKeepManagement() {
        Player player = mock(Player.class);
        BaseDataProvider provider = mock(BaseDataProvider.class);
        try (var main = mockStatic(Main.class); var rules = mockStatic(HomeRules.class)) {
            main.when(Main::getProvider).thenReturn(provider);
            main.when(() -> Main.text(anyString(), any(Object[].class))).thenAnswer(call -> call.getArgument(0));
            rules.when(() -> HomeRules.require(player)).thenReturn(true);
            rules.when(() -> HomeRules.limit(player)).thenReturn(3);
            when(provider.getHomePointsByCreator(player)).thenReturn(new HomePoint[0], new HomePoint[3]);
            HomeWindows.open(player); HomeWindows.open(player);
            var forms = ArgumentCaptor.forClass(FormWindow.class);
            verify(player, times(2)).showFormWindow(forms.capture());
            var empty = (FormWindowSimple) forms.getAllValues().get(0);
            var full = (FormWindowSimple) forms.getAllValues().get(1);
            assertEquals(2, empty.getButtons().size());
            assertEquals("homeMenu.create", empty.getButtons().get(1).getText());
            assertEquals(3, full.getButtons().size());
            assertEquals("homeMenu.manage", full.getButtons().get(2).getText());
        }
    }

    @Test void closingPromptReturnsWithoutRunningSubmission() {
        Player player = mock(Player.class);
        var submitted = new AtomicInteger(); var cancelled = new AtomicInteger();
        Prompt.show(player, "title", "label", "input", "", (p, text) -> submitted.incrementAndGet(), p -> cancelled.incrementAndGet());
        var form = ArgumentCaptor.forClass(FormWindow.class); verify(player).showFormWindow(form.capture());
        form.getValue().setResponse("null");
        Registry.answer(new PlayerFormRespondedEvent(player, 0, form.getValue()));
        assertEquals(0, submitted.get()); assertEquals(1, cancelled.get());
    }
}
