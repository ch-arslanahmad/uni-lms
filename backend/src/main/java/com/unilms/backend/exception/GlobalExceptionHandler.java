package com.unilms.backend.exception;

import com.unilms.backend.model.generated.ErrorResponse;
import jakarta.validation.ConstraintViolationException;
import java.time.OffsetDateTime;
import org.jspecify.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.context.request.ServletWebRequest;
import org.springframework.web.context.request.WebRequest;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.method.annotation.ResponseEntityExceptionHandler;
import org.springframework.web.servlet.resource.NoResourceFoundException;

@RestControllerAdvice
public class GlobalExceptionHandler extends ResponseEntityExceptionHandler {

    private static final Logger log = LoggerFactory.getLogger(
        GlobalExceptionHandler.class
    );

    // Service layer signals 404 with ResponseStatusException. Without this
    // override the generic Exception handler below would turn it into a 500.
    @ExceptionHandler(ResponseStatusException.class)
    public ResponseEntity<Object> handleStatus(
        ResponseStatusException ex,
        WebRequest request
    ) {
        HttpStatus status = HttpStatus.resolve(ex.getStatusCode().value());
        if (status == null) {
            status = HttpStatus.INTERNAL_SERVER_ERROR;
        }
        return build(status, ex.getReason(), request);
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Object> handleUnexpected(
        Exception ex,
        WebRequest request
    ) {
        log.error("Unhandled exception", ex);
        return build(
            HttpStatus.INTERNAL_SERVER_ERROR,
            "Unexpected server error",
            request
        );
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<Object> handleConstraint(
        ConstraintViolationException ex,
        WebRequest request
    ) {
        return build(HttpStatus.BAD_REQUEST, ex.getMessage(), request);
    }

    @ExceptionHandler(DuplicateKeyException.class)
    public ResponseEntity<Object> handleDuplicate(
        DuplicateKeyException ex,
        WebRequest request
    ) {
        return build(HttpStatus.CONFLICT, "Resource already exists", request);
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<Object> handleIntegrity(
        DataIntegrityViolationException ex,
        WebRequest request
    ) {
        return build(HttpStatus.CONFLICT, "Data integrity violation", request);
    }

    @ExceptionHandler(AccessDeniedException.class)
    public ResponseEntity<Object> handleAccess(
        AccessDeniedException ex,
        WebRequest request
    ) {
        return build(
            HttpStatus.FORBIDDEN,
            "Access Denied, Unauthorized",
            request
        );
    }

    // Boot 4's ResponseEntityExceptionHandler already maps
    // NoResourceFoundException; declaring a second @ExceptionHandler for it
    // makes startup fail with an ambiguous-handler error. Override the base
    // method instead so the project ErrorResponse shape is kept.
    @Override
    protected ResponseEntity<Object> handleNoResourceFoundException(
        NoResourceFoundException ex,
        HttpHeaders headers,
        HttpStatusCode status,
        WebRequest request
    ) {
        return build(HttpStatus.NOT_FOUND, "Resource not found", request);
    }

    @Override
    protected ResponseEntity<Object> handleExceptionInternal(
        Exception ex,
        @Nullable Object body,
        HttpHeaders headers,
        HttpStatusCode statusCode,
        WebRequest request
    ) {
        String message;
        if (ex instanceof MethodArgumentNotValidException validationEx) {
            message = validationEx
                .getBindingResult()
                .getFieldErrors()
                .stream()
                .map(e -> e.getField() + ": " + e.getDefaultMessage())
                .reduce((a, b) -> a + "; " + b)
                .orElse("Validation failed");
        } else if (
            ex instanceof org.springframework.web.ErrorResponseException errorEx
        ) {
            message = errorEx.getBody().getDetail();
        } else {
            message = ex.getMessage();
        }

        HttpStatus status = HttpStatus.resolve(statusCode.value());
        String reason = status != null ? status.getReasonPhrase() : "Error";
        if (message == null || message.isBlank()) {
            message = reason;
        }

        ErrorResponse errorResponse = new ErrorResponse()
            .timestamp(OffsetDateTime.now())
            .status(statusCode.value())
            .error(reason)
            .message(message)
            .path(extractPath(request));

        return ResponseEntity.status(statusCode)
            .headers(headers)
            .body(errorResponse);
    }

    private ResponseEntity<Object> build(
        HttpStatus status,
        String message,
        WebRequest request
    ) {
        ErrorResponse body = new ErrorResponse()
            .timestamp(OffsetDateTime.now())
            .status(status.value())
            .error(status.getReasonPhrase())
            .message(
                message == null || message.isBlank()
                    ? status.getReasonPhrase()
                    : message
            )
            .path(extractPath(request));
        return ResponseEntity.status(status).body(body);
    }

    private String extractPath(WebRequest request) {
        if (request instanceof ServletWebRequest servletWebRequest) {
            return servletWebRequest.getRequest().getRequestURI();
        }
        String description = request.getDescription(false);
        return description.startsWith("uri=")
            ? description.substring(4)
            : description;
    }
}
