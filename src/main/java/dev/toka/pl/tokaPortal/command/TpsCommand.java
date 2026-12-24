package dev.toka.pl.tokaPortal.command;

import cn.nukkit.Player;
import cn.nukkit.command.Command;
import cn.nukkit.command.CommandSender;
import cn.nukkit.command.data.CommandParamType;
import cn.nukkit.command.data.CommandParameter;
import cn.nukkit.command.data.CommandDataVersions;
import dev.toka.pl.tokaPortal.Main;
import dev.toka.pl.tokaPortal.utils.ServerTransfers;
import dev.toka.pl.tokaPortal.utils.PortalWindow;
import dev.toka.pl.tokaPortal.form.ListMenu;
import java.net.IDN;

/** Transfers the caller to a Bedrock server. */
public final class TpsCommand extends Command {
    public static final String PERMISSION = "tokaportal.server.use";
    public static final String DIRECT = "tokaportal.server.direct";

    public TpsCommand() {
        super("tps", Main.text("cmd.tps.desc"));
        setPermission(PERMISSION + ";" + DIRECT);
        setUsage(Main.text("cmd.tps.usage"));
        commandParameters.clear();
        commandParameters.put("default", new CommandParameter[]{
                CommandParameter.newType(Main.text("serverTransfer.host"), false, CommandParamType.STRING),
                CommandParameter.newType(Main.text("serverTransfer.port"), false, CommandParamType.INT)});
    }

    public static String host(String input) {
        String value = input.trim();
        if (value.isEmpty() || value.length() > 253 || value.contains("://") || value.contains("/") || value.contains("\\") || value.chars().anyMatch(Character::isWhitespace)) return null;
        // Accept IPv6 literals without resolving host names on the server thread.
        if (value.contains(":")) {
            if (value.startsWith("[") && value.endsWith("]")) value = value.substring(1, value.length() - 1);
            if (!value.matches("[0-9a-fA-F:.]+")) return null;
            try { java.net.InetAddress.getByName(value); return value; }
            catch (java.net.UnknownHostException bad) { return null; }
        }
        try {
            value = IDN.toASCII(value, IDN.USE_STD3_ASCII_RULES);
            if (value.endsWith(".")) value = value.substring(0, value.length() - 1);
            if (value.isEmpty() || value.length() > 253) return null;
            for (String label : value.split("\\.", -1)) if (label.isEmpty() || label.length() > 63) return null;
            if (value.matches("[0-9.]+")) {
                String[] parts = value.split("\\.");
                if (parts.length != 4) return null;
                for (String part : parts) if (part.length() > 3 || Integer.parseInt(part) > 255) return null;
            }
            return value;
        } catch (IllegalArgumentException bad) { return null; }
    }

    @Override public CommandDataVersions generateCustomCommandData(Player player) {
        boolean listed = player.hasPermission(PERMISSION), direct = player.hasPermission(DIRECT);
        if (!listed && !direct) return null;
        var alternatives = new java.util.ArrayList<CommandParameter[]>();
        if (listed) {
            var names = ServerTransfers.available(player).stream().flatMap(d -> java.util.stream.Stream.of(d.id(), d.name().toLowerCase(java.util.Locale.ROOT))).distinct().toList();
            alternatives.add(new CommandParameter[]{CommandParameter.newType(Main.text("serverTransfer.destination"), true, CommandParamType.STRING)});
            if (!names.isEmpty()) alternatives.add(new CommandParameter[]{CommandSuggestions.names(Main.text("serverTransfer.destination"), false, "TokaPortalServers", names)});
        }
        if (direct) alternatives.add(new CommandParameter[]{CommandParameter.newType(Main.text("serverTransfer.host"), false, CommandParamType.STRING), CommandParameter.newType(Main.text("serverTransfer.port"), false, CommandParamType.INT)});
        alternatives.add(CommandSuggestions.help());
        return CommandSuggestions.parameters(super.generateCustomCommandData(player), alternatives.toArray(CommandParameter[][]::new));
    }

    public static void openList(Player player) {
        if (!player.hasPermission(PERMISSION)) { player.sendMessage(Main.text("err.noPermission")); return; }
        var entries = ServerTransfers.available(player).stream().map(d -> ListMenu.Item.of(d.name() + " [" + d.id() + "]", p -> transfer(p, d))).toList();
        PortalWindow.list("serverTransfer.list", entries, PortalWindow::sendPortalMainWindow).show(player);
    }

    /** For the list and the signs: transfers only to a destination the player may use now. */
    public static void transfer(Player player, ServerTransfers.Destination destination) {
        if (!ServerTransfers.available(player).contains(destination)) { player.sendMessage(Main.text("serverTransfer.changed")); return; }
        player.sendMessage(Main.text("serverTransfer.connecting", destination.name(), destination.port()));
        player.transfer(destination.host(), destination.port());
    }

    @Override public boolean execute(CommandSender sender, String label, String[] args) {
        if (!(sender instanceof Player) && args.length == 1 && args[0].equalsIgnoreCase("help")) { Main.help(sender, "tps"); return true; }
        if (!(sender instanceof Player player)) { sender.sendMessage(Main.text("err.playerOnly")); return true; }
        if (args.length == 0) { openList(player); return true; }
        var found = ServerTransfers.matches(ServerTransfers.available(player), String.join(" ", args));
        if (found.size() == 1) { transfer(player, found.getFirst()); return true; }
        if (found.size() > 1) { player.sendMessage(Main.text("serverTransfer.ambiguous")); return true; }
        if (args.length == 1 && args[0].equalsIgnoreCase("help")) { Main.help(player, "tps"); return true; }
        if (args.length != 2) {
            player.sendMessage(Main.text(player.hasPermission(PERMISSION) ? "serverTransfer.notFound" : "err.noPermission"));
            return true;
        }
        if (!player.hasPermission(DIRECT)) { player.sendMessage(Main.text("err.noPermission")); return true; }
        String address = host(args[0]);
        int port;
        try { port = Integer.parseInt(args[1]); } catch (NumberFormatException bad) { port = 0; }
        if (address == null || port < 1 || port > 65535) { player.sendMessage(Main.text("serverTransfer.invalid")); return true; }
        player.sendMessage(Main.text("serverTransfer.connecting", address, port));
        player.transfer(address, port);
        return true;
    }
}
