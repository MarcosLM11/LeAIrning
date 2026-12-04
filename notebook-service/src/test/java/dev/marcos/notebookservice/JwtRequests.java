package dev.marcos.notebookservice;

import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.MockMvcBuilderCustomizer;
import org.springframework.context.annotation.Bean;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

@TestConfiguration(proxyBeanMethods = false)
public class JwtRequests {

    @Bean
    MockMvcBuilderCustomizer authenticatedByDefault() {
        return builder ->
                builder.defaultRequest(get("/").with(jwt().jwt(token -> token
                        .claim("scope", "notebooks:read notebooks:write"))));
    }
}
