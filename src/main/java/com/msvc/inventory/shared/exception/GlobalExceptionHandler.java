package com.msvc.inventory.shared.exception;

import com.msvc.inventory.shared.responses.ApiErrorResponse;
import com.msvc.inventory.shared.responses.ResponseFactory;
import jakarta.validation.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.util.List;

@RestControllerAdvice
public class GlobalExceptionHandler {
    private static final Logger LOGGER = LoggerFactory.getLogger(GlobalExceptionHandler.class);

    private final ResponseFactory responseFactory;

    public GlobalExceptionHandler(ResponseFactory responseFactory) {
        this.responseFactory = responseFactory;
    }

    @ExceptionHandler(MethodArgumentNotValidException.class)
    public ResponseEntity<ApiErrorResponse> handleValidationException(MethodArgumentNotValidException exception) {
        List<String> details = exception
                .getBindingResult()
                .getFieldErrors()
                .stream()
                .map(error -> error.getDefaultMessage() != null
                    ? error.getDefaultMessage()
                    : "Invalid field value."
                )
                .toList();

        return ResponseEntity
                .badRequest()
                .body(
                        responseFactory
                                .error(
                                        HttpStatus.BAD_REQUEST,
                                        "Request validation failed.",
                                        details
                                )
                );
    }

    @ExceptionHandler(HttpMessageNotReadableException.class)
    public ResponseEntity<ApiErrorResponse> handleNotReadableException(HttpMessageNotReadableException exception) {

        return ResponseEntity
                .badRequest()
                .body(
                        responseFactory
                                .error(
                                        HttpStatus.BAD_REQUEST,
                                        "Malformed JSON request or invalid data types.",
                                        List.of("Please check the request body format.")
                                )
                );
    }

    @ExceptionHandler(ResourceNotFoundException.class)
    public ResponseEntity<ApiErrorResponse> handleResourceNotFoundException(ResourceNotFoundException exception) {

        return ResponseEntity.status(HttpStatus.NOT_FOUND)
                .body(responseFactory.error(HttpStatus.NOT_FOUND, exception.getMessage()));
    }

    @ExceptionHandler(BusinessException.class)
    public ResponseEntity<ApiErrorResponse> handleBusinessException(BusinessException exception) {

        return ResponseEntity.badRequest()
                .body(responseFactory.error(HttpStatus.BAD_REQUEST, exception.getMessage()));
    }

    @ExceptionHandler(DuplicateResourceException.class)
    public ResponseEntity<ApiErrorResponse> handleDuplicateResourceException(DuplicateResourceException exception) {

        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(responseFactory.error(HttpStatus.CONFLICT, exception.getMessage()));
    }

    @ExceptionHandler(DataIntegrityViolationException.class)
    public ResponseEntity<ApiErrorResponse> handleDatabaseError(DataIntegrityViolationException exception) {
        LOGGER.warn(
                "Database constraint violation.",
                exception
        );

        return ResponseEntity
                .status(HttpStatus.CONFLICT)
                .body(
                        responseFactory
                                .error(
                                        HttpStatus.CONFLICT,
                                        "The request could not be completed due to a data conflict.",
                                        List.of("Duplicate entry or constraint violation.")
                                )
                );
    }

    @ExceptionHandler(Exception.class)
    public ResponseEntity<ApiErrorResponse> handleException(Exception exception) {
        LOGGER.error(
                "Unexpected error while processing request.",
                exception
        );

        return ResponseEntity
                .internalServerError()
                .body(
                        responseFactory
                                .error(
                                        HttpStatus.INTERNAL_SERVER_ERROR,
                                        "An unexpected error occurred. Please contact support.",
                                        List.of()
                                )
                );
    }

    @ExceptionHandler(ConstraintViolationException.class)
    public ResponseEntity<ApiErrorResponse> handleConstraintViolationException(ConstraintViolationException exception) {
        List<String> details = exception
                .getConstraintViolations()
                .stream()
                .map(violation -> violation.getMessage() != null
                        ? violation.getPropertyPath() + ": " + violation.getMessage()
                        : "Invalid field value."
                )
                .toList();

        return ResponseEntity
                .badRequest()
                .body(
                        responseFactory
                                .error(
                                        HttpStatus.BAD_REQUEST,
                                        "Request validation failed.",
                                        details
                                )
                );
    }
}
