package org.eventrelay.api;

import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.util.Comparator;
import java.util.List;

@RestControllerAdvice
public class EventExceptionHandler {
    private static final Logger log = LoggerFactory.getLogger(EventExceptionHandler.class);

    @ExceptionHandler(InvalidEventRequestException.class)
    ProblemDetail handle(InvalidEventRequestException e) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, e.getMessage());
        problem.setProperty("errors", e.getInvalidFieldList());
        return problem;
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    ProblemDetail handle(MethodArgumentNotValidException e) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Request validation failed");
        List<InvalidField> errors = e.getFieldErrors().stream()
                        .map(f -> new InvalidField(f.getField(), f.getDefaultMessage()))
                        .sorted(Comparator.comparing(InvalidField::field).thenComparing(InvalidField::message))
                        .toList();
        problem.setProperty("errors", errors);
        return problem;
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    ProblemDetail handle(HttpMessageNotReadableException e) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Request body is missing or malformed");
        problem.setProperty("errors", List.of());
        return problem;
    }

    @ExceptionHandler(RuntimeException.class)
    ProblemDetail handle(RuntimeException e, HttpServletRequest request) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR, "Internal application error");
        log.error("{} request failed for {}", request.getMethod(), request.getRequestURI(), e);
        return problem;
    }

    @ExceptionHandler(EventNotFoundException.class)
    ProblemDetail handle(EventNotFoundException e) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, e.getMessage());
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    ProblemDetail handle(MethodArgumentTypeMismatchException e) {
        ProblemDetail problem = ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "Invalid request parameter");
        problem.setProperty("errors", List.of(new InvalidField(e.getName(), "must be a valid UUID")));
        return problem;
    }
}
