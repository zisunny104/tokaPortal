package dev.toka.pl.tokaPortal.utils;

import cn.nukkit.Player;
import dev.toka.pl.tokaPortal.Main;
import dev.toka.pl.tokaPortal.integration.Services;

public final class HomeRules {
    private HomeRules() {}

    public static boolean availableTo(Player player) {
        return Main.getProvider() != null && Main.getInstance().getConfig().getBoolean("homes.enabled", true)
                && player.hasPermission("tokaportal.home.use");
    }

    public static boolean require(Player player) {
        if (availableTo(player)) return true;
        String key = Main.getProvider() == null || !Main.getInstance().getConfig().getBoolean("homes.enabled", true)
                ? "err.home.disabled" : "err.noPermission";
        player.sendMessage(Main.text(key));
        return false;
    }

    public static int limit(Player player) {
        var config = Main.getInstance().getConfig();
        int base = Math.max(1, config.getInt("homes.default-limit", 3));
        return player.hasPermission("tokaportal.home.expanded")
                ? Math.max(base, config.getInt("homes.expanded-limit", 6)) : base;
    }

    /** A restriction applies when setting a home. Existing destinations use the usual teleport rules. */
    static String creationRegionProblem(Player player) {
        var config = Main.getInstance().getConfig();
        String mode = config.getString("homes.creation-region-mode", "unrestricted");
        if ("unrestricted".equalsIgnoreCase(mode)) return null;
        if (!"allow-list".equalsIgnoreCase(mode) || config.getStringList("homes.allowed-regions").isEmpty()
                || !Services.has(Services.Feature.REGIONS)) return "err.home.regionUnavailable";
        var region = Services.getPlayerInfo(player).getRegion();
        return region != null && config.getStringList("homes.allowed-regions").contains(region.getName())
                ? null : "err.home.regionDenied";
    }
}
