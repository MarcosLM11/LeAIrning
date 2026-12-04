package dev.marcos.ingestionservice.fetch;

import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.Test;
import org.springframework.boot.http.client.InetAddressFilter;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.wait.strategy.Wait;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Testcontainers
class PageRendererTest {

    @Container
    private static final GenericContainer<?> BROWSER = new GenericContainer<>("mcr.microsoft.com/playwright:v1.65.2-noble")
            .withCommand("/bin/sh", "-c", "cd /home/pwuser && npx -y playwright@1.65.2 run-server --port 3000 --host 0.0.0.0")
            .withExposedPorts(3000)
            .waitingFor(Wait.forLogMessage(".*Listening on.*", 1).withStartupTimeout(Duration.ofMinutes(3)));

    private static final String PAGE = """
            <div id="app"></div>
            <script src="/app.js"></script>
            """;

    private static final String SCRIPT = """
            const app = document.getElementById('app');
            app.textContent = 'Drawn by a script';
            fetch('http://127.0.0.2:%d/secret')
                .then(response => response.text())
                .then(text => app.textContent = text)
                .catch(() => app.textContent += ' and the internal address is blocked');
            """;

    @Test
    void runsJavaScriptButOnlyReachesAllowedAddresses() throws IOException {
        var server = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        var port = server.getAddress().getPort();
        var requested = Collections.synchronizedList(new ArrayList<String>());
        server.createContext("/", exchange -> {
            var path = exchange.getRequestURI().getPath();
            requested.add(path);
            var script = path.endsWith(".js");
            var body = (script ? SCRIPT.formatted(port) : PAGE).getBytes(StandardCharsets.UTF_8);
            exchange.getResponseHeaders().add("Content-Type", script ? "text/javascript" : "text/html");
            exchange.sendResponseHeaders(200, body.length);
            exchange.getResponseBody().write(body);
            exchange.close();
        });
        server.start();

        try {
            var fetcher = new UrlFetcher(InetAddressFilter.of("127.0.0.1"), 10_000);
            var renderer = new PageRenderer(fetcher, "ws://" + BROWSER.getHost() + ":" + BROWSER.getMappedPort(3000) + "/");

            var content = renderer.render("http://127.0.0.1:" + port + "/");

            var html = new String(content.bytes(), StandardCharsets.UTF_8);
            assertTrue(html.contains("Drawn by a script and the internal address is blocked"), html);
            assertEquals(List.of("/", "/app.js"), requested);
        } finally {
            server.stop(0);
        }
    }
}
