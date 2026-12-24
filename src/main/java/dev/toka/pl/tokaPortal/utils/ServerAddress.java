package dev.toka.pl.tokaPortal.utils;

import dev.toka.pl.tokaPortal.command.TpsCommand;

/** The address written on a tps sign. */
public record ServerAddress(String host, int port) {
    /**
     * Reads "host", "host,port" (lines 2 and 3 of the sign) or "host:port"; the port is 19132 when left out. A word
     * without a dot or colon is not an address, so that a mistyped destination ID is not taken for a host.
     */
    public static ServerAddress parse(String code) {
        if (code == null) return null;
        String host = code.strip(), port = "19132";
        int comma = host.indexOf(','), colon = host.lastIndexOf(':');
        if (comma >= 0) {
            port = host.substring(comma + 1).strip();
            host = host.substring(0, comma);
        } else if (colon > 0 && (host.indexOf(':') == colon || host.charAt(colon - 1) == ']')) {
            port = host.substring(colon + 1);
            host = host.substring(0, colon);
        }
        if (host.indexOf('.') < 0 && host.indexOf(':') < 0) return null;
        host = TpsCommand.host(host);
        if (host == null || !port.matches("[0-9]{1,5}")) return null;
        int number = Integer.parseInt(port);
        return number < 1 || number > 65535 ? null : new ServerAddress(host, number);
    }
}
