package dev.marcos.ingestionservice.fetch;

import dev.marcos.ingestionservice.ingestion.PermanentIngestionException;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.boot.http.client.InetAddressFilter;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class UrlFetcherTest {

    private final UrlFetcher local = new UrlFetcher(InetAddressFilter.of("127.0.0.1"), 100);

    private HttpServer server;
    private String base;

    @BeforeEach
    void startServer() throws IOException {
        server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        answer("/page", 200, "hello", null);
        answer("/moved", 302, "", "/page");
        answer("/inside", 302, "", "http://169.254.169.254/latest/meta-data");
        answer("/loop", 302, "", "/loop");
        answer("/huge", 200, "x".repeat(101), null);
        answer("/missing", 404, "", null);
        answer("/broken", 503, "", null);
        server.start();
        base = "http://127.0.0.1:" + server.getAddress().getPort();
    }

    @AfterEach
    void stopServer() {
        server.stop(0);
    }

    @Test
    void followsRedirects() {
        var content = local.fetch(base + "/moved");

        assertEquals("hello", new String(content.bytes(), StandardCharsets.UTF_8));
        assertEquals("text/plain", content.contentType());
        assertEquals(base + "/page", content.baseUrl());
    }

    @Test
    void identifiesItself() {
        server.createContext("/agent", exchange -> {
            var bytes = exchange.getRequestHeaders().getFirst("User-Agent").getBytes(StandardCharsets.UTF_8);
            exchange.sendResponseHeaders(200, bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        });

        var content = local.fetch(base + "/agent");

        assertEquals("LeAIrning/0.1", new String(content.bytes(), StandardCharsets.UTF_8));
    }

    @ParameterizedTest
    @ValueSource(strings = {"/inside", "/loop", "/huge", "/missing"})
    void failsPermanently(String path) {
        assertThrows(PermanentIngestionException.class, () -> local.fetch(base + path));
    }

    @Test
    void retriesWhenTheServerFails() {
        assertThrows(FetchException.class, () -> local.fetch(base + "/broken"));
    }

    @ParameterizedTest
    @ValueSource(strings = {
            "http://127.0.0.1/", "http://localhost/", "http://[::1]/", "http://10.0.0.1/", "http://192.168.1.1/",
            "http://169.254.169.254/", "http://[::ffff:127.0.0.1]/", "http://2130706433/", "http://0.0.0.0/",
            "file:///etc/passwd", "http://user@example.org/"
    })
    void blocksInternalAddresses(String url) {
        assertThrows(PermanentIngestionException.class, () -> new UrlFetcher().fetch(url));
    }

    private void answer(String path, int status, String body, String location) {
        server.createContext(path, exchange -> {
            var bytes = body.getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", "text/plain");

            if (location != null) {
                exchange.getResponseHeaders().add("Location", location);
            }
            exchange.sendResponseHeaders(status, bytes.length == 0 ? -1 : bytes.length);
            exchange.getResponseBody().write(bytes);
            exchange.close();
        });
    }
}
