package dev.toka.pl.tokaPortal.utils;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.io.IOException;
import java.net.DatagramPacket;
import java.net.DatagramSocket;
import java.net.InetSocketAddress;
import java.net.URI;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.RejectedExecutionException;

/** What a Bedrock server says about itself in the server list, asked off the server thread and kept for a while. */
public final class ServerPing {
    /** @param up false when the server did not answer; then the other values are empty */
    public record Status(boolean up, String name, int online, int max, long millis) {}
    private record Entry(Status status, long at) {}

    private static final Status DOWN = new Status(false, "", 0, 0, 0);
    private static final long KEEP_MILLIS = 15_000;
    private static final int WAIT_MILLIS = 2_000;
    private static final byte[] MAGIC = {0, (byte) 0xff, (byte) 0xff, 0, (byte) 0xfe, (byte) 0xfe, (byte) 0xfe, (byte) 0xfe,
            (byte) 0xfd, (byte) 0xfd, (byte) 0xfd, (byte) 0xfd, 0x12, 0x34, 0x56, 0x78};

    private static final Map<String, Entry> CACHE = new ConcurrentHashMap<>();
    private static final java.util.Set<String> ASKING = ConcurrentHashMap.newKeySet();
    private static ExecutorService worker;

    private ServerPing() {}

    /** The last answer, or null before the first one; an old answer is asked for again in the background. */
    public static synchronized Status get(String host, int port) {
        String key = host + " " + port;
        Entry entry = CACHE.get(key);
        if ((entry == null || System.currentTimeMillis() - entry.at() > KEEP_MILLIS) && ASKING.add(key)) {
            if (worker == null) worker = Executors.newFixedThreadPool(2, task -> {
                var thread = new Thread(task, "tokaPortal-ping");
                thread.setDaemon(true);
                return thread;
            });
            try {
                worker.execute(() -> {
                    try { CACHE.put(key, new Entry(ask(host, port), System.currentTimeMillis())); }
                    finally { ASKING.remove(key); }
                });
            } catch (RejectedExecutionException stopping) { ASKING.remove(key); }
        }
        return entry == null ? null : entry.status();
    }

    public static synchronized void stop() {
        if (worker != null) worker.shutdownNow();
        worker = null;
        ASKING.clear();
        CACHE.clear();
    }

    /**
     * Servers reached over NetherNet tell about themselves at /v1/join on their port, others answer the RakNet ping.
     */
    static Status ask(String host, int port) {
        Status status = web("http", host, port);
        if (!status.up()) status = web("https", host, port);
        return status.up() ? status : raknet(host, port);
    }

    private static Status web(String scheme, String host, int port) {
        try {
            var link = (java.net.HttpURLConnection) new URI(scheme, null, host, port, "/v1/join", null, null).toURL().openConnection();
            link.setConnectTimeout(WAIT_MILLIS);
            link.setReadTimeout(WAIT_MILLIS);
            link.setInstanceFollowRedirects(false);
            link.setRequestProperty("Accept", "application/json");
            long sent = System.nanoTime();
            if (link.getResponseCode() != 200) return DOWN;
            long millis = (System.nanoTime() - sent) / 1_000_000;
            try (var in = link.getInputStream()) {
                return parse(new String(in.readNBytes(4096), StandardCharsets.UTF_8), millis);
            }
        } catch (IOException | java.net.URISyntaxException | RuntimeException error) {
            return DOWN;
        }
    }

    static Status parse(String json, long millis) {
        try {
            JsonObject answer = JsonParser.parseString(json).getAsJsonObject();
            return status(answer.get("name").getAsString(), answer.get("players").getAsInt(), answer.get("maxPlayers").getAsInt(), millis);
        } catch (RuntimeException error) {
            return DOWN;
        }
    }

    private static Status status(String name, int online, int max, long millis) {
        String shown = name.replaceAll("\\p{Cntrl}", " ").strip();
        return new Status(true, shown.length() > 64 ? shown.substring(0, 64) : shown, online, max, millis);
    }

    private static Status raknet(String host, int port) {
        try (var socket = new DatagramSocket()) {
            socket.setSoTimeout(WAIT_MILLIS);
            socket.connect(new InetSocketAddress(host, port));
            byte[] question = ByteBuffer.allocate(33).put((byte) 0x01).putLong(System.currentTimeMillis()).put(MAGIC).putLong(1).array();
            long sent = System.nanoTime();
            socket.send(new DatagramPacket(question, question.length));
            var answer = new DatagramPacket(new byte[2048], 2048);
            socket.receive(answer);
            return parse(answer.getData(), answer.getLength(), (System.nanoTime() - sent) / 1_000_000);
        } catch (IOException | RuntimeException error) {
            return DOWN;
        }
    }

    /** An unconnected pong: id 0x1c, time, server id, magic, length, "MCPE;name;protocol;version;online;max;...". */
    static Status parse(byte[] data, int length, long millis) {
        if (length < 35 || data[0] != 0x1c) return DOWN;
        var buffer = ByteBuffer.wrap(data, 33, length - 33);
        int size = buffer.getShort() & 0xffff;
        if (size > buffer.remaining()) return DOWN;
        String[] parts = new String(data, 35, size, StandardCharsets.UTF_8).split(";");
        if (parts.length < 6) return DOWN;
        try {
            return status(parts[1], Integer.parseInt(parts[4].strip()), Integer.parseInt(parts[5].strip()), millis);
        } catch (NumberFormatException error) {
            return DOWN;
        }
    }
}
