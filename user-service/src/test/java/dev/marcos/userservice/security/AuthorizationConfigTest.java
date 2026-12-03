package dev.marcos.userservice.security;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import java.util.List;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.assertTrue;

class AuthorizationConfigTest {

    @Test
    void mapsScopesAndRealmRoles() {
        var jwt = Jwt.withTokenValue("token")
                .header("alg", "none")
                .subject("user")
                .claim("scope", "chat")
                .claim("realm_access", Map.of("roles", List.of("admin")))
                .build();

        var authorities = new AuthorizationConfig().jwtAuthenticationConverter().convert(jwt)
                .getAuthorities().stream().map(GrantedAuthority::getAuthority).toList();

        assertTrue(authorities.containsAll(List.of("SCOPE_chat", "ROLE_admin")));
    }
}
