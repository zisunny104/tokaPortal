package dev.toka.pl.tokaPortal.command;
import cn.nukkit.Player;
import cn.nukkit.command.CommandSender;
import dev.toka.pl.tokaPortal.Main;
import dev.toka.pl.tokaPortal.utils.PortalWindow;
import org.junit.jupiter.api.Test;
import static org.mockito.Mockito.*;
class RootEntryTest {
 @Test void rootOnlyShowsGuidanceAndConsoleMenuDoesNotOpenAForm() {
  try(var main=mockStatic(Main.class);var windows=mockStatic(PortalWindow.class)) {
   main.when(()->Main.text(anyString())).thenAnswer(c->c.getArgument(0));
   Main plugin=mock(Main.class);main.when(Main::getInstance).thenReturn(plugin);
   var command=new PortalCommand();CommandSender console=mock(CommandSender.class);
   command.execute(console,"portal",new String[0]);
   verify(console).sendMessage("entry.description");verify(console).sendMessage("entry.help");
   command.execute(console,"portal",new String[]{"menu"});verify(console).sendMessage("err.playerOnly");
   windows.verifyNoInteractions();
   Player player=mock(Player.class);command.execute(player,"portal",new String[]{"menu"});
   windows.verify(()->PortalWindow.sendPortalMainWindow(player));
  }
 }
}