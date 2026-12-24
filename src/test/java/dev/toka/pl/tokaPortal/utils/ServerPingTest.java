package dev.toka.pl.tokaPortal.utils;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.Test;

class ServerPingTest {
    @Test void readsTheAddressOfASign() {
        assertEquals(new ServerAddress("play.example.net", 19132), ServerAddress.parse("play.example.net"));
        assertEquals(new ServerAddress("10.0.0.2", 19133), ServerAddress.parse("10.0.0.2,19133"));
        assertEquals(new ServerAddress("10.0.0.2", 19133), ServerAddress.parse("10.0.0.2:19133"));
        for (String bad : new String[]{"survival", "10.0.0.2,0", "10.0.0.2,abc", "300.1.1.1", ""})
            assertNull(ServerAddress.parse(bad), bad);
    }

    @Test void readsAWebAnswer() {
        assertEquals(new ServerPing.Status(true, "§aServer", 3, 30, 7),
                ServerPing.parse("{\"name\":\"§aServer\",\"players\":3,\"maxPlayers\":30}", 7));
        assertFalse(ServerPing.parse("<html>", 7).up());
    }

    @Test void readsAPong() {
        byte[] text = "MCPE;My Server;800;1.21;3;20;1;sub;".getBytes(StandardCharsets.UTF_8);
        byte[] data = ByteBuffer.allocate(35 + text.length).put((byte) 0x1c).putLong(0).putLong(0).put(new byte[16])
                .putShort((short) text.length).put(text).array();
        assertEquals(new ServerPing.Status(true, "My Server", 3, 20, 7), ServerPing.parse(data, data.length, 7));
        assertFalse(ServerPing.parse(data, 20, 7).up());
    }
}
