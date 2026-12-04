package dev.marcos.apigateway.security;

import dev.marcos.apigateway.TestcontainersConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.security.core.authority.AuthorityUtils;
import org.springframework.security.oauth2.client.authentication.OAuth2AuthenticationToken;
import org.springframework.security.oauth2.core.user.DefaultOAuth2User;
import org.springframework.security.core.context.SecurityContextImpl;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.session.Session;
import org.springframework.session.SessionRepository;
import org.springframework.session.data.redis.RedisSessionRepository;
import jakarta.servlet.http.Cookie;
import java.util.Base64;
import org.springframework.security.oauth2.client.ClientAuthorizationException;
import org.springframework.security.oauth2.client.OAuth2AuthorizedClientManager;
import org.springframework.security.oauth2.core.OAuth2Error;
import org.springframework.security.oauth2.core.OAuth2ErrorCodes;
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
import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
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

    @Autowired
    private RedisSessionRepository sessions;

    @MockitoBean
    private ClientRegistrationRepository registrations;

    @MockitoBean
    private OAuth2AuthorizedClientManager clientManager;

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

    @ParameterizedTest
    @ValueSource(strings = {OAuth2ErrorCodes.INVALID_GRANT, "client_authorization_required"})
    void asksToLogInAgainWhenTheTokenCannotBeRefreshed(String errorCode) throws Exception {
        when(clientManager.authorize(any()))
                .thenThrow(new ClientAuthorizationException(new OAuth2Error(errorCode), "leairning"));
        var sessionId = storeLoggedInSession(sessions);
        var cookie = new Cookie("SESSION", Base64.getEncoder().encodeToString(sessionId.getBytes()));

        mvc.perform(get("/api/v1/users").cookie(cookie))
                .andExpect(status().isUnauthorized());

        assertThat(sessions.findById(sessionId)).isNull();
    }

    private static <S extends Session> String storeLoggedInSession(SessionRepository<S> repository) {
        var session = repository.createSession();
        var authorities = AuthorityUtils.createAuthorityList("ROLE_USER");
        var user = new DefaultOAuth2User(authorities, Map.of("sub", "user"), "sub");
        var authentication = new OAuth2AuthenticationToken(user, authorities, "leairning");
        session.setAttribute(HttpSessionSecurityContextRepository.SPRING_SECURITY_CONTEXT_KEY,
                new SecurityContextImpl(authentication));
        repository.save(session);
        return session.getId();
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
