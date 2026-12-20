package com.gym.workload.web.exception;

import com.gym.workload.exception.TrainerWorkloadNotFoundException;
import com.gym.workload.web.dto.response.ErrorResponse;
import com.gym.workload.web.logging.TransactionIdFilter;
import jakarta.servlet.http.HttpServletRequest;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.AuthenticationException;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.validation.ObjectError;
import org.springframework.web.HttpMediaTypeNotSupportedException;
import org.springframework.web.HttpRequestMethodNotSupportedException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.servlet.resource.NoResourceFoundException;

import java.time.Instant;
import java.util.List;

@RestControllerAdvice
public class GlobalExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);
    private static final String BEARER_CHALLENGE = "Bearer realm=\"trainer-workload-service\"";

    @ExceptionHandler(BindException.class)
    public ResponseEntity<ErrorResponse> handleBindingErrors(BindException exception, HttpServletRequest request) {
        List<String> details = exception.getBindingResult().getAllErrors().stream()
                .map(GlobalExceptionHandler::describe)
                .toList();
        return respond(HttpStatus.BAD_REQUEST, "Validation failed", details, request);
    }

    @ExceptionHandler(HandlerMethodValidationException.class)
    public ResponseEntity<ErrorResponse> handleMethodValidation(HandlerMethodValidationException exception,
                                                                HttpServletRequest request) {
        List<String> details = exception.getParameterValidationResults().stream()
                .flatMap(result -> result.getResolvableErrors().stream()
                        .map(error -> result.getMethodParameter().getParameterName() + ": "
                                + error.getDefaultMessage()))
                .toList();
        return respond(HttpStatus.BAD_REQUEST, "Validation failed", details, request);
    }

    @ExceptionHandler(MethodArgumentTypeMismatchException.class)
    public ResponseEntity<ErrorResponse> handleTypeMismatch(MethodArgumentTypeMismatchException exception,
                                                            HttpServletRequest request) {
        return respond(HttpStatus.BAD_REQUEST, "Invalid value for '" + exception.getName() + "'", null, request);
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ErrorResponse> handleUnreadableBody(HttpServletRequest request) {
        return respond(HttpStatus.BAD_REQUEST, "Malformed or missing request body", null, request);
    }

    @ExceptionHandler(AuthenticationException.class)
    public ResponseEntity<ErrorResponse> handleAuthentication(HttpServletRequest request) {
        ResponseEntity<ErrorResponse> response = respond(HttpStatus.UNAUTHORIZED, "Missing, invalid or expired token",
                null, request);
        return ResponseEntity.status(response.getStatusCode())
                .header(HttpHeaders.WWW_AUTHENTICATE, BEARER_CHALLENGE)
                .body(response.getBody());
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<ErrorResponse> handleAccessDenied(HttpServletRequest request) {
        return respond(HttpStatus.FORBIDDEN, "The token does not have the required scope", null, request);
    }

    @ExceptionHandler({TrainerWorkloadNotFoundException.class, NoResourceFoundException.class})
    public ResponseEntity<ErrorResponse> handleNotFound(Exception exception, HttpServletRequest request) {
        String message = exception instanceof TrainerWorkloadNotFoundException
                ? exception.getMessage() : "Resource not found";
        return respond(HttpStatus.NOT_FOUND, message, null, request);
    }

    @ExceptionHandler(HttpRequestMethodNotSupportedException.class)
    public ResponseEntity<ErrorResponse> handleMethodNotSupported(HttpRequestMethodNotSupportedException exception,
                                                                  HttpServletRequest request) {
        return respond(HttpStatus.METHOD_NOT_ALLOWED,
                "Method " + exception.getMethod() + " is not supported for this resource", null, request);
    }

    @ExceptionHandler(HttpMediaTypeNotSupportedException.class)
    public ResponseEntity<ErrorResponse> handleMediaTypeNotSupported(HttpServletRequest request) {
        return respond(HttpStatus.UNSUPPORTED_MEDIA_TYPE, "Content type must be application/json", null, request);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ErrorResponse> handleUnexpected(Exception exception, HttpServletRequest request) {
        log.error("Unexpected error processing {} {}", request.getMethod(), request.getRequestURI(), exception);
        return respond(HttpStatus.INTERNAL_SERVER_ERROR, "Unexpected error, please contact support", null, request);
    }

    private static ResponseEntity<ErrorResponse> respond(HttpStatus status, String message, List<String> details,
                                                         HttpServletRequest request) {
        if (status.is4xxClientError()) {
            log.warn("Request {} {} rejected with {}: {}{}", request.getMethod(), request.getRequestURI(),
                    status.value(), message, details == null ? "" : " " + details);
        }
        ErrorResponse body = new ErrorResponse(Instant.now(), status.value(), status.getReasonPhrase(), message,
                request.getRequestURI(), MDC.get(TransactionIdFilter.MDC_KEY), details);
        return ResponseEntity.status(status).body(body);
    }

    private static String describe(ObjectError error) {
        if (error instanceof FieldError fieldError) {
            String message = fieldError.isBindingFailure() ? "invalid value" : fieldError.getDefaultMessage();
            return fieldError.getField() + ": " + message;
        }
        return error.getObjectName() + ": " + error.getDefaultMessage();
    }
}
