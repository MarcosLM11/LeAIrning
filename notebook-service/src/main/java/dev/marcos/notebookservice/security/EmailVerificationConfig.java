package dev.marcos.notebookservice.security;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.oauth2.core.OAuth2TokenValidator;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.jwt.JwtClaimValidator;

@Configuration
public class EmailVerificationConfig {

    @Bean
    OAuth2TokenValidator<Jwt> verifiedEmailValidator() {
        return new JwtClaimValidator<>("email_verified", Boolean.TRUE::equals);
    }
}
