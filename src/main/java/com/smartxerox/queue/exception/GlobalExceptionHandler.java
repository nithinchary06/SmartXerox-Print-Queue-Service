package com.smartxerox.queue.exception;

import com.smartxerox.queue.client.QueueExternalServiceException;
import com.smartxerox.queue.service.PrintJobAccessException;
import com.smartxerox.queue.service.PrintJobConflictException;
import com.smartxerox.queue.service.PrintJobInvalidException;
import com.smartxerox.queue.service.PrintJobNotFoundException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import java.time.Instant;
import java.util.stream.Collectors;

@RestControllerAdvice
public class GlobalExceptionHandler {
    @ExceptionHandler(PrintJobNotFoundException.class)
    ResponseEntity<ApiError> notFound(Exception e) { return error(HttpStatus.NOT_FOUND, e.getMessage()); }
    @ExceptionHandler(PrintJobAccessException.class)
    ResponseEntity<ApiError> unauthorized(Exception e) { return error(HttpStatus.UNAUTHORIZED, e.getMessage()); }
    @ExceptionHandler(PrintJobConflictException.class)
    ResponseEntity<ApiError> conflict(Exception e) { return error(HttpStatus.CONFLICT, e.getMessage()); }
    @ExceptionHandler(PrintJobInvalidException.class)
    ResponseEntity<ApiError> invalid(Exception e) { return error(HttpStatus.UNPROCESSABLE_ENTITY, e.getMessage()); }
    @ExceptionHandler(QueueExternalServiceException.class)
    ResponseEntity<ApiError> external(Exception e) { return error(HttpStatus.BAD_GATEWAY, "A dependent service failed. Please retry."); }
    @ExceptionHandler(MethodArgumentNotValidException.class)
    ResponseEntity<ApiError> validation(MethodArgumentNotValidException e) {
        String message = e.getBindingResult().getFieldErrors().stream().map(x -> x.getField() + ": " + x.getDefaultMessage()).collect(Collectors.joining("; "));
        return error(HttpStatus.BAD_REQUEST, message);
    }
    @ExceptionHandler(Exception.class)
    ResponseEntity<ApiError> unexpected(Exception e) { return error(HttpStatus.INTERNAL_SERVER_ERROR, "Unexpected server error"); }
    private ResponseEntity<ApiError> error(HttpStatus status, String message) {
        return ResponseEntity.status(status).body(new ApiError(Instant.now(), status.value(), status.getReasonPhrase(), message));
    }
}
