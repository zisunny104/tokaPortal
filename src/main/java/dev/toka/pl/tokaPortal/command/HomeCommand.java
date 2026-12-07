package dev.toka.pl.tokaPortal.command;

import cn.nukkit.Player;
import cn.nukkit.command.Command;
import cn.nukkit.command.CommandSender;
import cn.nukkit.command.data.CommandDataVersions;
import cn.nukkit.command.data.CommandParamType;
import cn.nukkit.command.data.CommandParameter;
import dev.toka.pl.tokaPortal.Main;
import dev.toka.pl.tokaPortal.form.home.HomeWindows;
import dev.toka.pl.tokaPortal.integration.Services;
import dev.toka.pl.tokaPortal.utils.Portal;

import java.util.Locale;

import static dev.toka.pl.tokaPortal.integration.Services.getPlayerInfo;

/** /home: list, set, edit and delete homes. */
public class HomeCommand extends Command {
    public HomeCommand() {
        super("home", Main.text("cmd.home.desc"));
        setUsage(Main.text("cmd.home.usage"));
        commandParameters.clear();
    }

    @Override
    public CommandDataVersions generateCustomCommandData(Player player) {
        if (!Services.has(Services.Feature.PLAYERS)
                || !Services.has(Services.Feature.REGIONS)) return null;
        if (!player.isOp() && !getPlayerInfo(player).isTopQuanXian()) return null;
        var data = super.generateCustomCommandData(player);
        var names = CommandSuggestions.homeNames(player);
        var basic = new CommandParameter[]{CommandSuggestions.names(Main.text("param.action"), true, "TokaPortalHomeView", java.util.List.of("list", "edit"))};
        var set = new CommandParameter[]{CommandSuggestions.names(Main.text("param.action"), false, "TokaPortalHomeSet", java.util.List.of("set")),
                CommandParameter.newType(Main.text("param.newHomeName"), true, CommandParamType.STRING)};
        var del = new CommandParameter[]{CommandSuggestions.names(Main.text("param.action"), false, "TokaPortalHomeDelete", java.util.List.of("del")),
                CommandParameter.newType(Main.text("param.homeName"), true, CommandParamType.STRING)};
        var help = CommandSuggestions.help();
        if (names.isEmpty()) return CommandSuggestions.parameters(data, basic, set, del, help);
        return CommandSuggestions.parameters(data, basic, set, del, help,
                new CommandParameter[]{CommandSuggestions.names(Main.text("param.action"), false, "TokaPortalHomeDelete", java.util.List.of("del")),
                        CommandSuggestions.names(Main.text("param.homeName"), true, "TokaPortalHomes", names)});
    }

    @Override
    public boolean execute(CommandSender sender, String label, String[] args) {
        String action = args.length == 0 ? "list" : args[0].toLowerCase(Locale.ROOT);
        if (action.equals("help")) {
            Main.help(sender, "home");
            return true;
        }
        if (!Services.require(sender, Services.Feature.PLAYERS, Services.Feature.REGIONS)) return false;
        if (!(sender instanceof Player player)) {
            sender.sendMessage(Main.text("err.playerOnly"));
            return false;
        }
        if (!player.isOp() && !getPlayerInfo(player).isTopQuanXian()) {
            player.sendMessage(Main.text("err.homeAdminOnly"));
            return false;
        }
        String name = args.length == 2 ? args[1] : null;
        switch (action) {
            case "set" -> {
                if (name == null) HomeWindows.sendSet(player);
                else Portal.setHome(player, name);
            }
            case "del" -> {
                if (name == null) HomeWindows.sendEditList(player);
                else HomeWindows.sendDelete(player, name);
            }
            case "edit" -> HomeWindows.sendEditList(player);
            default -> HomeWindows.sendList(player);
        }
        return true;
    }
}
