package dev.marcos.notebookservice.security;

import org.junit.jupiter.api.Test;
import org.springframework.security.oauth2.jwt.Jwt;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class EmailVerificationConfigTest {

    @Test
    void acceptsOnlyVerifiedEmails() {
        assertFalse(isRejected(true));
        assertTrue(isRejected(false));
    }

    private boolean isRejected(boolean verified) {
        var jwt = Jwt.withTokenValue("token")
                .header("alg", "none")
                .claim("email_verified", verified)
                .build();
        return new EmailVerificationConfig()
                .verifiedEmailValidator()
                .validate(jwt)
                .hasErrors();
    }
}
