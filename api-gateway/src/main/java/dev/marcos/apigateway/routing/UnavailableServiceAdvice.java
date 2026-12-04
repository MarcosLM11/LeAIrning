package dev.marcos.apigateway.routing;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.client.ResourceAccessException;

@RestControllerAdvice
class UnavailableServiceAdvice {

    private static final Logger log = LoggerFactory.getLogger(UnavailableServiceAdvice.class);

    @ExceptionHandler
    ProblemDetail handle(ResourceAccessException e) {
        log.error("A service did not answer", e);
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_GATEWAY, "A required service is unavailable");
    }
}
