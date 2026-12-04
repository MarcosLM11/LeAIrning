package dev.marcos.apigateway.security;

import jakarta.servlet.http.HttpServletRequest;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.client.ClientAuthorizationException;
import org.springframework.security.oauth2.core.OAuth2ErrorCodes;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import java.util.Set;

@RestControllerAdvice
class ExpiredAuthorizationAdvice {

    private static final Set<String> LOGIN_AGAIN = Set.of(OAuth2ErrorCodes.INVALID_GRANT, "client_authorization_required");

    @ExceptionHandler
    ResponseEntity<Void> handle(ClientAuthorizationException e, HttpServletRequest request) {
        if (!LOGIN_AGAIN.contains(e.getError().getErrorCode())) {
            throw e;
        }
        var session = request.getSession(false);

        if (session != null) {
            session.invalidate();
        }
        SecurityContextHolder.clearContext();
        return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
    }
}