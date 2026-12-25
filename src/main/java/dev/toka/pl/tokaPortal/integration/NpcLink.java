package dev.toka.pl.tokaPortal.integration;

import cn.nukkit.Player;
import cn.nukkit.event.EventHandler;
import cn.nukkit.event.Listener;
import cn.nukkit.event.plugin.PluginEnableEvent;
import cn.nukkit.plugin.Plugin;
import dev.toka.pl.tokaPortal.Main;
import dev.toka.pl.tokaPortal.point.teleportPoint;
import dev.toka.pl.tokaPortal.utils.Portal;

import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CompletionStage;
import java.util.function.BiFunction;
import java.util.function.BiPredicate;
import java.util.function.Function;

/** Offers public points and regions to the roles of tokaNPC, reached by reflection; without tokaNPC nothing happens. */
public final class NpcLink implements Listener {
    private static final String NPC = "tokaNPC";
    private final Main plugin;

    public NpcLink(Main plugin) { this.plugin = plugin; }

    /** tokaNPC may start after this plugin; it drops the actions itself when this one stops. */
    @EventHandler public void onPluginEnable(PluginEnableEvent event) {
        if (event.getPlugin().getName().equals(NPC)) plugin.getServer().getScheduler().scheduleTask(plugin, this::register);
    }

    public void register() {
        Plugin npc = plugin.getServer().getPluginManager().getPlugin(NPC);
        if (npc == null || !npc.isEnabled()) return;
        try {
            register(Class.forName("dev.toka.npc.Main", true, npc.getClass().getClassLoader()));
        } catch (ReflectiveOperationException | LinkageError error) {
            Throwable cause = error.getCause() == null ? error : error.getCause();
            plugin.getLogger().warning(NPC + ": " + cause);
        }
    }

    void register(Class<?> api) throws ReflectiveOperationException {
        offer(api, "point", (player, args) -> result(toPoint(player, args.get("point"))));
        offer(api, "region", (player, args) -> result(toRegion(player, args.get("region"))));
        check(api, "point", args -> plugin.getPublicPoints() == null || teleportPoint.getPoint(args.get("point")) != null ? null
                : Main.text("npc.point.unknown", args.get("point")));
        check(api, "region", args -> {
            if (!Services.has(Services.Feature.REGIONS)) return null;
            var region = Services.Region.getRegion(args.get("region"));
            if (region == null) return Main.text("npc.region.unknown", args.get("region"));
            return region.hasTeleportPoint() ? null : Main.text("npc.region.noTeleport", args.get("region"));
        });
    }

    /** As {@link Portal#toPoint}, but telling whether the player was moved; the teleport event can still refuse it. */
    private String toPoint(Player player, String name) {
        if (plugin.getPublicPoints() == null) return "closed";
        teleportPoint point = teleportPoint.getPoint(name);
        if (point == null) return "closed";
        return Portal.portal(player, point.getLocation(), point.getInfo()) ? "done" : "failed";
    }

    private String toRegion(Player player, String name) {
        if (!Services.has(Services.Feature.REGIONS)) return "closed";
        var region = Services.Region.getRegion(name);
        if (region == null || !region.hasTeleportPoint()) return "closed";
        return Portal.portal(player, region.getTpr(), region.getInfo()) ? "done" : "failed";
    }

    private void offer(Class<?> api, String id, BiFunction<Player, Map<String, String>, CompletionStage<Map<String, String>>> run)
            throws ReflectiveOperationException {
        api.getMethod("registerAction", Plugin.class, String.class, String.class, String.class, String[].class, String[].class, BiPredicate.class, BiFunction.class)
                .invoke(null, plugin, "portal." + id, Main.text("npc." + id + ".name"), Main.text("npc." + id + ".text"),
                        new String[]{id}, new String[0], null, run);
    }

    private void check(Class<?> api, String id, Function<Map<String, String>, String> check) throws ReflectiveOperationException {
        api.getMethod("registerActionCheck", Plugin.class, String.class, Function.class).invoke(null, plugin, "portal." + id, check);
    }

    private static CompletionStage<Map<String, String>> result(String code) {
        return CompletableFuture.completedFuture(Map.of("result", code));
    }
}
