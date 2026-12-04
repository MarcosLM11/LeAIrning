package dev.marcos.chatservice.chat;

import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.retry.NonTransientAiException;
import org.springframework.ai.retry.TransientAiException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.client.RestClientException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

@Slf4j
@RestControllerAdvice
public class ChatControllerAdvice extends ResponseEntityExceptionHandler {

    @ExceptionHandler({RestClientException.class, TransientAiException.class, NonTransientAiException.class})
    public ProblemDetail handleUnavailableModel(RuntimeException e) {
        log.error("The chat model failed", e);
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_GATEWAY, "A required service is unavailable");
    }
}
