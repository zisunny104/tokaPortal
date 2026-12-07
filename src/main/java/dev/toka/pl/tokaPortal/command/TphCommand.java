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

import static dev.toka.pl.tokaPortal.integration.Services.getPlayerInfo;

/** /tph: teleport to a home by name, or open the list of homes. */
public class TphCommand extends Command {
    public TphCommand() {
        super("tph", Main.text("cmd.tph.desc"));
        setUsage(Main.text("cmd.tph.usage"));
        commandParameters.clear();
        commandParameters.put("def", new CommandParameter[]{CommandParameter.newType(Main.text("param.homeName"), true, CommandParamType.STRING)});
    }

    @Override
    public CommandDataVersions generateCustomCommandData(Player player) {
        if (!Services.has(Services.Feature.PLAYERS)
                || !Services.has(Services.Feature.REGIONS)) return null;
        if (!player.isOp() && !getPlayerInfo(player).isTopQuanXian()) return null;
        var data = super.generateCustomCommandData(player);
        var names = CommandSuggestions.homeNames(player);
        var manual = new CommandParameter[]{CommandParameter.newType(Main.text("param.homeName"), true, CommandParamType.STRING)};
        if (names.isEmpty()) return CommandSuggestions.parameters(data, manual, CommandSuggestions.help());
        return CommandSuggestions.parameters(data,
                new CommandParameter[]{CommandSuggestions.names(Main.text("param.homeName"), true, "TokaPortalHomes", names)}, manual, CommandSuggestions.help());
    }

    @Override
    public boolean execute(CommandSender sender, String label, String[] args) {
        // a home that is really called "help" still wins over the help text
        if (args.length > 0 && args[0].equalsIgnoreCase("help") && Main.getProvider().getHomePoint(args[0]) == null) {
            Main.help(sender, "tph");
            return true;
        }
        if (!Services.require(sender, Services.Feature.PLAYERS, Services.Feature.REGIONS)) return false;
        if (!(sender instanceof Player player)) {
            sender.sendMessage(Main.text("err.playerOnly"));
            return false;
        }
        var info = getPlayerInfo(player);
        if (!player.isOp() && !info.isTopQuanXian()) {
            player.sendMessage(Main.text("err.homeAdminOnly"));
            return false;
        }
        if (args.length == 0) {
            HomeWindows.sendList(player);
            return false;
        }
        var home = Main.getProvider().getHomePoint(args[0]);
        if (home == null) {
            info.sendText(Main.text("err.home.notFound", args[0]));
            return false;
        }
        Portal.toPoint(home, player);
        return true;
    }
}
