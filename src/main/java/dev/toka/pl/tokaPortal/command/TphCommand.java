package dev.toka.pl.tokaPortal.command;

import cn.nukkit.Player;
import cn.nukkit.command.Command;
import cn.nukkit.command.CommandSender;
import cn.nukkit.command.data.CommandDataVersions;
import cn.nukkit.command.data.CommandParamType;
import cn.nukkit.command.data.CommandParameter;
import dev.toka.pl.tokaPortal.Main;
import dev.toka.pl.tokaPortal.form.home.HomeWindows;
import dev.toka.pl.tokaPortal.utils.HomeRules;
import dev.toka.pl.tokaPortal.utils.Portal;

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
        if (!HomeRules.availableTo(player)) return null;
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
        if (args.length > 0 && args[0].equalsIgnoreCase("help")
                && (!(sender instanceof Player player) || !HomeRules.availableTo(player)
                || Main.getProvider().getHomePoint(player.getUniqueId(), args[0]) == null)) {
            Main.help(sender, "tph");
            return true;
        }
        if (!(sender instanceof Player player)) {
            sender.sendMessage(Main.text("err.playerOnly"));
            return false;
        }
        if (!HomeRules.require(player)) return false;
        if (args.length == 0) {
            HomeWindows.sendList(player);
            return false;
        }
        var home = Main.getProvider().getHomePoint(player.getUniqueId(), args[0]);
        if (home == null) {
            player.sendMessage(Main.text("err.home.notFound", args[0]));
            return false;
        }
        Portal.toPoint(home, player);
        return true;
    }
}
