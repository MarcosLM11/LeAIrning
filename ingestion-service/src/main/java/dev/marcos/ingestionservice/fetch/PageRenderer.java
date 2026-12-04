package dev.marcos.ingestionservice.fetch;

import dev.marcos.ingestionservice.ingestion.PermanentIngestionException;
import com.microsoft.playwright.Browser;
import com.microsoft.playwright.BrowserContext;
import com.microsoft.playwright.BrowserType;
import com.microsoft.playwright.Page;
import com.microsoft.playwright.Playwright;
import com.microsoft.playwright.PlaywrightException;
import com.microsoft.playwright.Route;
import com.microsoft.playwright.TimeoutError;
import com.microsoft.playwright.options.LoadState;
import com.microsoft.playwright.options.Proxy;
import com.microsoft.playwright.options.ServiceWorkerPolicy;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Map;
import java.util.Objects;
import java.util.Set;

@Slf4j
@Component
public class PageRenderer {

    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(10);
    private static final Duration LOAD_TIMEOUT = Duration.ofSeconds(30);
    private static final Duration SETTLE_TIMEOUT = Duration.ofSeconds(5);
    private static final int MAX_REQUESTS = 100;
    private static final long MAX_BYTES = 25L * 1024 * 1024;
    private static final Set<String> SKIPPED = Set.of("image", "media", "font", "stylesheet");
    // Nothing listens here: whatever escapes the interception below cannot reach the network.
    private static final String DEAD_PROXY = "http://127.0.0.1:9";

    private final UrlFetcher fetcher;
    private final String browserUrl;

    public PageRenderer(UrlFetcher fetcher, @Value("${leairning.browser.url}") String browserUrl) {
        this.fetcher = fetcher;
        this.browserUrl = browserUrl;
    }

    public synchronized SourceContent render(String url) {
        var environment = new Playwright.CreateOptions().setEnv(Map.of("PLAYWRIGHT_SKIP_BROWSER_DOWNLOAD", "1"));
        var connection = new BrowserType.ConnectOptions().setTimeout(CONNECT_TIMEOUT.toMillis());

        try (var playwright = Playwright.create(environment);
             var browser = playwright.chromium().connect(browserUrl, connection);
             var context = isolatedContext(browser)) {
            var budget = new Budget();
            context.route("**/*", route -> serve(route, budget));
            var page = context.newPage();
            page.navigate(url, new Page.NavigateOptions().setTimeout(LOAD_TIMEOUT.toMillis()));
            settle(page);
            return new SourceContent(page.content().getBytes(StandardCharsets.UTF_8), "text/html; charset=utf-8", url);
        } catch (PlaywrightException e) {
            throw new FetchException("The page could not be rendered", e);
        }
    }

    private static BrowserContext isolatedContext(Browser browser) {
        var context = browser.newContext(new Browser.NewContextOptions()
                .setServiceWorkers(ServiceWorkerPolicy.BLOCK)
                .setAcceptDownloads(false)
                .setProxy(new Proxy(DEAD_PROXY).setBypass("<-loopback>")));
        context.addInitScript("delete window.RTCPeerConnection; delete window.webkitRTCPeerConnection;");
        context.routeWebSocket("**", socket -> socket.close());
        return context;
    }

    // The browser never connects by itself: every request is downloaded here, behind the address filter.
    private void serve(Route route, Budget budget) {
        var request = route.request();

        if (!"GET".equals(request.method()) || SKIPPED.contains(request.resourceType()) || !budget.allowsAnother()) {
            route.abort();
            return;
        }

        try {
            var content = fetcher.fetch(request.url());
            budget.spend(content.bytes().length);
            route.fulfill(new Route.FulfillOptions()
                    .setStatus(200)
                    .setHeaders(Map.of("Access-Control-Allow-Origin", "*"))
                    .setContentType(Objects.requireNonNullElse(content.contentType(), "application/octet-stream"))
                    .setBodyBytes(content.bytes()));
        } catch (PermanentIngestionException | FetchException e) {
            route.abort();
        }
    }

    private static void settle(Page page) {
        var options = new Page.WaitForLoadStateOptions().setTimeout(SETTLE_TIMEOUT.toMillis());

        try {
            page.waitForLoadState(LoadState.NETWORKIDLE, options);
        } catch (TimeoutError e) {
            log.debug("The page keeps loading, taking it as it is");
        }
    }

    private static class Budget {

        private final long deadline = System.nanoTime() + LOAD_TIMEOUT.toNanos();
        private int requests;
        private long bytes;

        boolean allowsAnother() {
            return ++requests <= MAX_REQUESTS && bytes < MAX_BYTES && System.nanoTime() < deadline;
        }

        void spend(int size) {
            bytes += size;
        }
    }
}
