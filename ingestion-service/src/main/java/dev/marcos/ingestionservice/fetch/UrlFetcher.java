package dev.marcos.ingestionservice.fetch;

import dev.marcos.ingestionservice.ingestion.PermanentIngestionException;
import org.apache.hc.client5.http.classic.methods.HttpGet;
import org.apache.hc.client5.http.impl.DefaultSchemePortResolver;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.routing.DefaultRoutePlanner;
import org.apache.hc.core5.http.ClassicHttpResponse;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.http.client.FilteredHostException;
import org.springframework.boot.http.client.HttpClientSettings;
import org.springframework.boot.http.client.HttpComponentsHttpClientBuilder;
import org.springframework.boot.http.client.HttpRedirects;
import org.springframework.boot.http.client.InetAddressFilter;
import org.springframework.stereotype.Component;
import jakarta.annotation.PreDestroy;
import java.io.IOException;
import java.io.InputStream;
import java.io.ByteArrayOutputStream;
import java.net.URI;
import java.time.Duration;
import java.util.Set;

@Component
public class UrlFetcher {

    // Some sites, Wikipedia among them, answer 403 to the default agent of HTTP libraries.
    private static final String USER_AGENT = "LeAIrning/0.1";
    private static final int MAX_BYTES = 25 * 1024 * 1024;
    private static final int MAX_REDIRECTS = 5;
    private static final Duration CONNECT_TIMEOUT = Duration.ofSeconds(5);
    private static final Duration READ_TIMEOUT = Duration.ofSeconds(10);
    private static final Duration DOWNLOAD_LIMIT = Duration.ofSeconds(60);
    private static final Set<Integer> REDIRECTS = Set.of(301, 302, 303, 307, 308);
    private static final Set<Integer> TEMPORARY = Set.of(408, 425, 429);

    private final CloseableHttpClient client;
    private final int maxBytes;

    @Autowired
    public UrlFetcher() {
        this(InetAddressFilter.externalAddresses(), MAX_BYTES);
    }

    UrlFetcher(InetAddressFilter allowed, int maxBytes) {
        var settings = HttpClientSettings.defaults()
                .withInetAddressFilter(allowed)
                .withRedirects(HttpRedirects.DONT_FOLLOW)
                .withTimeouts(CONNECT_TIMEOUT, READ_TIMEOUT);
        this.client = new HttpComponentsHttpClientBuilder()
                // A proxy would resolve the host itself and skip the address filter.
                .withCustomizer(builder -> builder
                        .setRoutePlanner(new DefaultRoutePlanner(DefaultSchemePortResolver.INSTANCE))
                        .disableAutomaticRetries()
                        .disableCookieManagement()
                        .setUserAgent(USER_AGENT))
                .build(settings);
        this.maxBytes = maxBytes;
    }

    public SourceContent fetch(String url) {
        var uri = validated(url);

        for (var redirects = 0; redirects <= MAX_REDIRECTS; redirects++) {
            var request = new HttpGet(uri);

            try (var response = client.executeOpen(null, request, null)) {
                try {
                    var status = response.getCode();

                    if (!REDIRECTS.contains(status)) {
                        return content(uri, status, response);
                    }
                    uri = redirectTarget(uri, response);
                } finally {
                    request.cancel();
                }
            } catch (FilteredHostException e) {
                throw new PermanentIngestionException("The address is not allowed", e);
            } catch (IOException e) {
                throw new FetchException("The address could not be downloaded", e);
            }
        }
        throw new PermanentIngestionException("Too many redirects");
    }

    @PreDestroy
    void close() throws IOException {
        client.close();
    }

    private SourceContent content(URI uri, int status, ClassicHttpResponse response) throws IOException {
        if (status >= 500 || TEMPORARY.contains(status)) {
            throw new FetchException("The server answered " + status);
        }

        if (status != 200 || response.getEntity() == null) {
            throw new PermanentIngestionException("The server answered " + status);
        }
        var contentType = response.getEntity().getContentType();
        return new SourceContent(read(response.getEntity().getContent()), contentType, uri.toString());
    }

    private byte[] read(InputStream stream) throws IOException {
        var deadline = System.nanoTime() + DOWNLOAD_LIMIT.toNanos();
        var output = new ByteArrayOutputStream();
        var buffer = new byte[8192];

        for (var read = stream.read(buffer); read != -1; read = stream.read(buffer)) {
            output.write(buffer, 0, read);

            if (output.size() > maxBytes) {
                throw new PermanentIngestionException("The document is too large");
            }

            if (System.nanoTime() > deadline) {
                throw new PermanentIngestionException("The download takes too long");
            }
        }
        return output.toByteArray();
    }

    private static URI redirectTarget(URI uri, ClassicHttpResponse response) {
        var location = response.getFirstHeader("Location");

        if (location == null) {
            throw new PermanentIngestionException("Redirect without a location");
        }

        try {
            return validated(uri.resolve(location.getValue()).toString());
        } catch (IllegalArgumentException e) {
            throw new PermanentIngestionException("The address is not valid", e);
        }
    }

    private static URI validated(String url) {
        URI uri;

        try {
            uri = URI.create(url);
        } catch (IllegalArgumentException e) {
            throw new PermanentIngestionException("The address is not valid", e);
        }
        var web = "http".equalsIgnoreCase(uri.getScheme()) || "https".equalsIgnoreCase(uri.getScheme());

        if (!web || uri.getHost() == null || uri.getUserInfo() != null) {
            throw new PermanentIngestionException("Only public http and https addresses are allowed");
        }
        return uri;
    }
}
