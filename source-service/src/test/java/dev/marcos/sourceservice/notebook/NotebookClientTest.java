package dev.marcos.sourceservice.notebook;

import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.HttpServerErrorException;
import org.springframework.web.client.RestClient;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.test.web.client.ExpectedCount.once;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;

class NotebookClientTest {

    private final UUID id = UUID.randomUUID();

    @Test
    void forwardsTheTokenAndTellsWhetherTheNotebookExists() {
        assertTrue(exists(HttpStatus.OK));
        assertFalse(exists(HttpStatus.NOT_FOUND));
        assertThrows(HttpServerErrorException.class, () -> exists(HttpStatus.SERVICE_UNAVAILABLE));
    }

    private boolean exists(HttpStatus answer) {
        var builder = RestClient.builder();
        var server = MockRestServiceServer.bindTo(builder).build();
        server.expect(once(), requestTo("http://notebooks/api/v1/notebooks/" + id))
                .andExpect(header("Authorization", "Bearer token"))
                .andRespond(withStatus(answer));
        return new NotebookClient(builder, "http://notebooks").exists(id, "token");
    }
}
