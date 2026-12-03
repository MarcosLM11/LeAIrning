package dev.marcos.userservice;

import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;

// The base class already answers Spring MVC exceptions, validation included, with ProblemDetail.
@RestControllerAdvice
public class UserControllerAdvice extends ResponseEntityExceptionHandler {

    // Raised by the unique constraint on subject: one profile per account.
    @ExceptionHandler(DataIntegrityViolationException.class)
    public ProblemDetail handleDuplicate() {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, "This account already has a profile");
    }
}
