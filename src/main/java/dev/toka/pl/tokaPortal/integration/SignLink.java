package dev.toka.pl.tokaPortal.integration;

import cn.nukkit.Player;
import cn.nukkit.event.Listener;
import cn.nukkit.event.plugin.PluginEnableEvent;
import cn.nukkit.plugin.Plugin;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import dev.toka.pl.tokaPortal.Main;
import dev.toka.pl.tokaPortal.command.TpsCommand;
import dev.toka.pl.tokaPortal.utils.Portal;
import dev.toka.pl.tokaPortal.utils.ServerAddress;
import dev.toka.pl.tokaPortal.utils.ServerPing;
import dev.toka.pl.tokaPortal.utils.ServerTransfers;

import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.function.BiPredicate;
import java.util.function.Function;

/**
 * The teleport signs of tokaSigns, reached by reflection: region (tpr), public point (tpp), another server (tps) and,
 * with tokaLand, land claim (tpl). The sign holds the name, the server address or destination ID, or the claim ID; tokaSigns creates,
 * protects and repairs the signs.
 */
public final class SignLink {
    private static final String REGION = "tpr", POINT = "tpp", SERVER = "tps", LAND = "tpl";
    private final Main plugin;
    private final java.util.Set<String> linked = new java.util.HashSet<>();
    private Class<?> api;

    public SignLink(Main plugin) {
        this.plugin = plugin;
    }

    /** Adds what can be added now; safe to call again, and gives the types the texts of the language set now. */
    public void register() {
        Plugin signs = enabled("tokaSigns");
        if (signs == null) return;
        try {
            Class<?> main = Class.forName("dev.toka.signs.Main", true, signs.getClass().getClassLoader());
            if (main != api) linked.clear();
            api = main;
            offer(REGION, this::regionDisplay, (player, code) -> {
                if (region(code) == null) return false;
                Portal.toRegion(code, player);
                return true;
            });
            offer(POINT, this::pointDisplay, (player, code) -> {
                if (point(code) == null) return false;
                Portal.toPoint(code, player);
                return true;
            });
            offer(SERVER, this::serverDisplay, this::transfer);
            // The port is on line 3; players and latency change, so the face is drawn again and again.
            api.getMethod("registerCodeLines", String.class, int.class).invoke(null, SERVER, 2);
            api.getMethod("registerLive", String.class).invoke(null, SERVER);
            if (enabled("tokaLand") != null) offer(LAND, this::landDisplay, Portal::toLandClaim);
        } catch (ReflectiveOperationException | LinkageError | RuntimeException error) {
            plugin.getLogger().warning("tokaSigns: " + error);
        }
    }

    public void unregister() {
        Class<?> main = api;
        api = null;
        linked.clear();
        if (main == null || enabled("tokaSigns") == null) return;
        try {
            for (String word : new String[]{REGION, POINT, SERVER, LAND})
                main.getMethod("unregisterType", Plugin.class, String.class).invoke(null, plugin, word);
        } catch (ReflectiveOperationException | LinkageError | RuntimeException ignored) {
            // tokaSigns drops the types of a disabled plugin itself.
        }
    }

    /** Listens for the plugins that may start after this one. */
    public Listener listener() {
        return new Listener() {
            @cn.nukkit.event.EventHandler
            public void onEnabled(PluginEnableEvent event) {
                String name = event.getPlugin().getName();
                if (name.equals("tokaSigns") || name.equals("tokaLand"))
                    plugin.getServer().getScheduler().scheduleTask(plugin, SignLink.this::register);
            }
        };
    }

    private void offer(String type, Function<String, String[]> display, BiPredicate<Player, String> click)
            throws ReflectiveOperationException {
        api.getMethod("registerType", Plugin.class, String.class, String.class, String.class, String[].class)
                .invoke(null, plugin, type, Main.text("signType." + type + ".name"), Main.text("signType." + type + ".guide"), new String[0]);
        if (linked.contains(type)) return;
        ClassLoader loader = api.getClassLoader();
        Class<?> action = Class.forName("dev.toka.signs.Main$Action", true, loader);
        Class<?> definition = Class.forName("dev.toka.signs.Main$Definition", true, loader);
        Object face = Proxy.newProxyInstance(loader, new Class[]{definition}, (p, m, a) ->
                m.getDeclaringClass() == Object.class ? plain(p, m, a) : display.apply(code(a[1])));
        Object execute = Proxy.newProxyInstance(loader, new Class[]{action}, (p, m, a) ->
                m.getDeclaringClass() == Object.class ? plain(p, m, a) : click.test((Player) a[0], code(a[1])));
        api.getMethod("registerDefinition", String.class, definition).invoke(null, type, face);
        api.getMethod("registerAction", String.class, action).invoke(null, type, execute);
        linked.add(type);
    }

    private static String code(Object record) throws ReflectiveOperationException {
        return (String) record.getClass().getMethod("code").invoke(record);
    }

    /** The region of tokaRegions with this name, looked up when a sign is used: tokaRegions may start after this plugin. */
    private Object region(String name) {
        Plugin regions = enabled("tokaRegions");
        if (regions == null || name == null) return null;
        try {
            Object index = regions.getClass().getMethod("regions").invoke(regions);
            Object found = index.getClass().getMethod("byName", String.class).invoke(index, name);
            return found instanceof java.util.Optional<?> value && value.isPresent() ? value.get() : null;
        } catch (ReflectiveOperationException | LinkageError | RuntimeException error) { return null; }
    }

    /** The four lines of a teleport sign. */
    private String[] face(String second, String third) {
        return new String[]{Main.text("signFace.title"), second, third, Main.text("signFace.click")};
    }

    /** The name written for the server's language, with its colour, else the plain name. */
    private String[] regionDisplay(String name) {
        Object region = region(name);
        if (region == null) return null;
        String shown = name;
        try {
            Object names = region.getClass().getMethod("localizedNames").invoke(region);
            if (names instanceof java.util.Map<?, ?> map && !map.isEmpty()) {
                Object text = map.get("zh-TW");
                if (text == null) text = map.values().iterator().next();
                Object color = region.getClass().getMethod("color").invoke(region);
                shown = (color == null ? "" : color.toString()) + text;
            }
        } catch (ReflectiveOperationException | LinkageError | RuntimeException keepPlain) { /* the plain name stays */ }
        return face("§f" + shown, "§e-");
    }

    private JsonObject point(String name) {
        var points = plugin.getPublicPoints();
        String json = points == null || name == null ? null : points.findJson(name);
        return json == null ? null : JsonParser.parseString(json).getAsJsonObject();
    }

    /** A public point repeats its text on both middle lines. */
    private String[] pointDisplay(String name) {
        JsonObject point = point(name);
        if (point == null) return null;
        String info = "§f" + (point.has("info") && !point.get("info").isJsonNull() ? point.get("info").getAsString() : "");
        return face(info, info);
    }

    /**
     * A configured destination under its own name, or an address under the name the server gives itself; then how many
     * play there and how long it takes to answer. Who may use it is checked at the click.
     */
    private String[] serverDisplay(String code) {
        var found = ServerTransfers.configured(code);
        ServerAddress address = found == null ? ServerAddress.parse(code) : new ServerAddress(found.host(), found.port());
        if (address == null) return null;
        var status = ServerPing.get(address.host(), address.port());
        String name = found != null ? found.name() : status != null && status.up() && !status.name().isEmpty() ? status.name() : address.host();
        String state = status == null ? "§7..." : !status.up() ? Main.text("signFace.offline")
                : "§e" + status.online() + "/" + status.max() + " §7" + status.millis() + "ms";
        return face("§b" + name, state);
    }

    private boolean transfer(Player player, String code) {
        if (ServerTransfers.configured(code) != null) {
            var found = ServerTransfers.matches(ServerTransfers.available(player), code);
            if (found.size() != 1) return false;
            TpsCommand.transfer(player, found.getFirst());
            return true;
        }
        ServerAddress address = ServerAddress.parse(code);
        if (address == null || !player.hasPermission(TpsCommand.PERMISSION)) return false;
        player.sendMessage(Main.text("serverTransfer.connecting", address.host(), address.port()));
        player.transfer(address.host(), address.port());
        return true;
    }

    private String[] landDisplay(String claimId) {
        Plugin land = enabled("tokaLand");
        if (land == null) return null;
        try {
            Method lookup = land.getClass().getMethod("queryTeleportDisplayJson", String.class);
            JsonObject reply = JsonParser.parseString(String.valueOf(lookup.invoke(null, claimId))).getAsJsonObject();
            if (!"OK".equals(reply.get("status").getAsString())) return null;
            return face("§b" + reply.getAsJsonArray("targets").get(0).getAsJsonObject().get("name").getAsString(), "§e-");
        } catch (ReflectiveOperationException | LinkageError | RuntimeException error) { return null; }
    }

    private static Object plain(Object proxy, Method method, Object[] args) {
        return switch (method.getName()) {
            case "toString" -> "tokaPortal sign provider";
            case "hashCode" -> System.identityHashCode(proxy);
            case "equals" -> proxy == args[0];
            default -> null;
        };
    }

    private Plugin enabled(String name) {
        Plugin other = plugin.getServer().getPluginManager().getPlugin(name);
        return other != null && other.isEnabled() ? other : null;
    }
}
