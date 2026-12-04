package dev.marcos.apigateway.security;

import dev.marcos.apigateway.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.security.oauth2.client.registration.ClientRegistration;
import org.springframework.security.oauth2.client.registration.ClientRegistrationRepository;
import org.springframework.security.oauth2.core.AuthorizationGrantType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import java.util.Map;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.oidcLogin;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.request;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(properties = "leairning.session.encryption-key=test-key-test-key-test-key-test-key")
@AutoConfigureMockMvc
@Import(TestcontainersConfiguration.class)
class GatewaySecurityTest {

    @Autowired
    private MockMvc mvc;

    @MockitoBean
    private ClientRegistrationRepository registrations;

    @Test
    void sendsAnonymousRequestsToLogin() throws Exception {
        mvc.perform(get("/api/v1/users"))
                .andExpect(status().isUnauthorized())
                .andExpect(request().sessionAttributeDoesNotExist("SPRING_SECURITY_SAVED_REQUEST"));
        mvc.perform(get("/"))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("/oauth2/authorization/leairning"));
        mvc.perform(get("/actuator/health")).andExpect(status().isOk());
    }

    @Test
    void logsOutOfTheProviderToo() throws Exception {
        var registration = ClientRegistration.withRegistrationId("leairning")
                .clientId("leairning-bff")
                .authorizationGrantType(AuthorizationGrantType.AUTHORIZATION_CODE)
                .redirectUri("{baseUrl}/login/oauth2/code/{registrationId}")
                .authorizationUri("http://idp/auth")
                .tokenUri("http://idp/token")
                .providerConfigurationMetadata(Map.of("end_session_endpoint", "http://idp/logout"))
                .build();
        when(registrations.findByRegistrationId("leairning")).thenReturn(registration);

        mvc.perform(post("/logout").with(oidcLogin().clientRegistration(registration)).with(csrf()))
                .andExpect(status().is3xxRedirection())
                .andExpect(redirectedUrl("http://idp/logout?id_token_hint=id-token&post_logout_redirect_uri=http://localhost/"));
    }
}
