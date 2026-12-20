package dev.toka.pl.tokaPortal.form.home;

import cn.nukkit.Player;
import dev.toka.pl.tokaPortal.form.Confirm;
import dev.toka.pl.tokaPortal.form.ListMenu;
import dev.toka.pl.tokaPortal.form.Menu;
import dev.toka.pl.tokaPortal.form.Prompt;
import dev.toka.pl.tokaPortal.Main;
import dev.toka.pl.tokaPortal.point.HomePoint;
import dev.toka.pl.tokaPortal.utils.PortalWindow;
import dev.toka.pl.tokaPortal.utils.HomeRules;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;

import static dev.toka.pl.tokaPortal.Main.getProvider;
import static dev.toka.pl.tokaPortal.utils.Portal.delHome;
import static dev.toka.pl.tokaPortal.utils.Portal.setHome;
import static dev.toka.pl.tokaPortal.utils.Portal.toPoint;

/** Home navigation, teleport destinations and management. */
public final class HomeWindows {
    private HomeWindows() {
    }

    public static void open(Player player) {
        if (!HomeRules.require(player)) return;
        int held = getProvider().getHomePointsByCreator(player).length;
        Menu menu = new Menu(Main.text("homeMenu.title"), Main.text("homeMenu.usage", held, HomeRules.limit(player)))
                .button(Main.text("ui.button.back"), PortalWindow::sendPortalMainWindow);
        if (held > 0) menu.button(Main.text("homeMenu.teleport"), HomeWindows::sendList);
        if (held < HomeRules.limit(player)) menu.button(Main.text("homeMenu.create"), HomeWindows::sendSet);
        if (held > 0) menu.button(Main.text("homeMenu.manage"), HomeWindows::sendEditList);
        menu.show(player);
    }

    private static List<ListMenu.Item> items(Player player, String icon, Function<HomePoint, java.util.function.Consumer<Player>> action) {
        List<ListMenu.Item> items = new ArrayList<>();
        for (HomePoint home : getProvider().getHomePointsByCreator(player)) {
            items.add(new ListMenu.Item(home.getName(), icon, action.apply(home)));
        }
        return items;
    }

    private static void teleport(Player player, String name) {
        if (HomeRules.require(player)) toPoint(getProvider().getHomePoint(player.getUniqueId(), name), player);
    }

    /** The homes of the player to teleport to. */
    public static void sendList(Player player) {
        if (!HomeRules.require(player)) return;
        PortalWindow.list("ui.home.list", items(player, PortalWindow.icon(PortalWindow.ICON_HOME),
                home -> p -> teleport(p, home.getName())), HomeWindows::open).show(player);
    }

    /** The homes of the player to edit. */
    public static void sendEditList(Player player) {
        if (!HomeRules.require(player)) return;
        PortalWindow.list("ui.home.editList", items(player, PortalWindow.icon(PortalWindow.ICON_EDIT), home -> p -> sendEdit(p, home.getName())), HomeWindows::open).show(player);
    }

    /** Asks for a home name and shows the player's current usage and limit. */
    public static void sendSet(Player player) {
        if (!HomeRules.require(player)) return;
        var at = player.getLocation();
        int held = getProvider() == null ? 0 : getProvider().getHomePointsByCreator(player).length;
        String here = Main.text("ui.home.set.here", at.getLevel().getName(), grouped(at.getFloorX()), grouped(at.getFloorY()), grouped(at.getFloorZ()), grouped(held), grouped(HomeRules.limit(player)));
        Prompt.show(player, Main.text("ui.home.set.title"), here, Main.text("ui.home.set.input"), Main.text("ui.home.set.placeholder"), (p, name) -> {
            setHome(p, name);
            open(p);
        }, HomeWindows::open);
    }

    private static String grouped(int number) {
        return String.format("%,d", number);
    }

    /** The actions for one home: back to the list, or delete. */
    public static void sendEdit(Player player, String name) {
        if (!HomeRules.require(player)) return;
        new Menu(Main.text("ui.home.edit.title", name), "")
                .button(Main.text("ui.home.edit.back"), HomeWindows::sendEditList)
                .button(Main.text("ui.home.edit.go"), PortalWindow.icon(PortalWindow.ICON_HOME), p -> teleport(p, name))
                .button(Main.text("ui.home.edit.delete"), PortalWindow.icon("textures/ui/cancel"), p -> sendDelete(p, name))
                .show(player);
    }

    /** Asks before deleting; cancel or closing the window goes back to the actions of the home. */
    public static void sendDelete(Player player, String name) {
        if (!HomeRules.require(player)) return;
        var home = getProvider().getHomePoint(player.getUniqueId(), name);
        if (home == null) {
            player.sendMessage(Main.text("err.home.delNotFound"));
            return;
        }
        new Confirm(Main.text("ui.home.del.title"), Main.text("ui.home.del.confirm", name),
                Main.text("ui.home.del.button"), Main.text("ui.common.cancel"))
                .onConfirm(p -> {
                    delHome(p, home);
                    sendEditList(p);
                })
                .onCancel(p -> sendEdit(p, name))
                .show(player);
    }
}
