package dev.marcos.sourceservice.notebook;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import java.util.UUID;

@Component
public class NotebookClient {

    private final RestClient client;

    public NotebookClient(RestClient.Builder builder, @Value("${leairning.notebook-service.url}") String url) {
        this.client = builder.baseUrl(url).build();
    }

    public boolean exists(UUID notebookId, String token) {
        try {
            client.get()
                    .uri("/api/v1/notebooks/{id}", notebookId)
                    .headers(headers -> headers.setBearerAuth(token))
                    .retrieve()
                    .toBodilessEntity();
            return true;
        } catch (HttpClientErrorException.NotFound e) {
            return false;
        }
    }
}
