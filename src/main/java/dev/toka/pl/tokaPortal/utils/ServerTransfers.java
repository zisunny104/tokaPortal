package dev.toka.pl.tokaPortal.utils;

import cn.nukkit.Player;
import dev.toka.pl.tokaPortal.Main;
import dev.toka.pl.tokaPortal.command.TpsCommand;
import java.util.*;
import java.util.function.Consumer;

public final class ServerTransfers {
    public record Destination(String id, String name, String host, int port, String permission) {}
    private static List<Destination> destinations = List.of();
    private ServerTransfers() {}

    public static List<Destination> parse(Object raw, Consumer<String> invalid) {
        if (!(raw instanceof List<?> rows)) { invalid.accept("destinations"); return List.of(); }
        List<Destination> parsed = new ArrayList<>();
        Map<String, Integer> counts = new HashMap<>();
        for (Object row : rows) {
            if (!(row instanceof Map<?, ?> values)) { invalid.accept("destination"); continue; }
            String id = Objects.toString(values.get("id"), "").trim();
            String name = Objects.toString(values.get("name"), id).trim();
            String host = TpsCommand.host(Objects.toString(values.get("host"), ""));
            String permission = Objects.toString(values.get("permission"), "").trim();
            int port;
            try { port = Integer.parseInt(Objects.toString(values.get("port"), "")); } catch (NumberFormatException bad) { port = 0; }
            if (!id.matches("[a-z0-9][a-z0-9_-]{0,47}") || name.isBlank() || name.length() > 64
                    || name.chars().anyMatch(Character::isISOControl) || host == null || port < 1 || port > 65535
                    || (!permission.isEmpty() && !permission.matches("[A-Za-z0-9_.-]+"))) { invalid.accept(id); continue; }
            counts.merge(id, 1, Integer::sum);
            parsed.add(new Destination(id, name, host, port, permission));
        }
        counts.forEach((id, count) -> { if (count > 1) invalid.accept(id); });
        return parsed.stream().filter(d -> counts.get(d.id()) == 1).toList();
    }

    public static void reload() {
        destinations = parse(Main.getInstance().getConfig().get("server-transfers.destinations", List.of()),
                id -> Main.getInstance().getLogger().warning(Main.text("serverTransfer.badEntry", id)));
    }

    /** The destination with this ID, whoever may use it; null when there is none. */
    public static Destination configured(String id) {
        return destinations.stream().filter(d -> d.id().equalsIgnoreCase(id)).findFirst().orElse(null);
    }

    public static List<Destination> available(Player player) {
        if (!player.hasPermission(TpsCommand.PERMISSION)) return List.of();
        return destinations.stream().filter(d -> d.permission().isEmpty() || player.hasPermission(d.permission())).toList();
    }

    public static List<Destination> matches(List<Destination> visible, String query) {
        // IDs take precedence over display names.
        var ids = visible.stream().filter(d -> d.id().equalsIgnoreCase(query)).toList();
        return ids.isEmpty() ? visible.stream().filter(d -> d.name().equalsIgnoreCase(query)).toList() : ids;
    }
}
