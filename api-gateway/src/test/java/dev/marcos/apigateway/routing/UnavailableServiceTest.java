package dev.marcos.apigateway.routing;

import dev.marcos.apigateway.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.oidcLogin;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = {
        "leairning.session.encryption-key=test-key-test-key-test-key-test-key",
        // Nothing listens on port 1.
        "NOTEBOOK_SERVICE_URL=http://localhost:1"
})
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class UnavailableServiceTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private ClientRegistrationRepository registrations;

    @MockitoBean
    private OAuth2AuthorizedClientManager clientManager;

    @Test
    void answersBadGatewayWhenAServiceIsDown() throws Exception {
        mvc.perform(get("/api/v1/notebooks").with(oidcLogin()))
                .andExpect(status().isBadGateway())
                .andExpect(jsonPath("$.detail").value("A required service is unavailable"));
    }
}
