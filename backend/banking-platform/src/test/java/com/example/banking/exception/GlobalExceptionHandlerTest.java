
package com.example.banking.exception;

import jakarta.servlet.http.HttpServletRequest;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.validation.BindingResult;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class GlobalExceptionHandlerTest {

    private GlobalExceptionHandler handler;
    private HttpServletRequest request;

    @BeforeEach
    void setUp() {
        handler = new GlobalExceptionHandler();
        request = mock(HttpServletRequest.class);

        when(request.getRequestURI())
                .thenReturn("/api/customers");
    }

    @Test
    void shouldHandleValidationErrors() {

        MethodArgumentNotValidException exception =
                mock(MethodArgumentNotValidException.class);

        BindingResult bindingResult = mock(BindingResult.class);

        when(exception.getBindingResult())
                .thenReturn(bindingResult);

        when(bindingResult.getFieldErrors())
                .thenReturn(List.of(
                        new FieldError(
                                "customerRequest",
                                "email",
                                "must be a valid email"
                        )
                ));

        ResponseEntity<ApiErrorResponse> response =
                handler.handleValidation(exception, request);

        assertEquals(400, response.getStatusCode().value());
        assertEquals("Validation failed",
                response.getBody().message());
        assertEquals(
                "must be a valid email",
                response.getBody().validationErrors().get("email")
        );
    }

    @Test
    void shouldHandleResponseStatusExceptionWithReason() {

        ResponseStatusException exception =
                new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Customer not found"
                );

        ResponseEntity<ApiErrorResponse> response =
                handler.handleStatusException(exception, request);

        assertEquals(404, response.getStatusCode().value());
        assertEquals(
                "Customer not found",
                response.getBody().message()
        );
    }

    @Test
    void shouldUseHttpReasonPhraseWhenExceptionReasonIsNull() {

        ResponseStatusException exception =
                new ResponseStatusException(HttpStatus.NOT_FOUND);

        ResponseEntity<ApiErrorResponse> response =
                handler.handleStatusException(exception, request);

        assertEquals(404, response.getStatusCode().value());
        assertEquals(
                HttpStatus.NOT_FOUND.getReasonPhrase(),
                response.getBody().message()
        );
    }

    @Test
    void shouldHandleDatabaseConstraintViolation() {

        DataIntegrityViolationException exception =
                new DataIntegrityViolationException(
                        "Database constraint violation"
                );

        ResponseEntity<ApiErrorResponse> response =
                handler.handleDatabaseConflict(exception, request);

        assertEquals(409, response.getStatusCode().value());
        assertEquals(
                "Database constraint violation",
                response.getBody().message()
        );
    }

    @Test
    void shouldHandleMalformedJson() {

        ResponseEntity<ApiErrorResponse> response =
                handler.handleInvalidJson(
                        mock(org.springframework.http.converter
                                .HttpMessageNotReadableException.class),
                        request
                );

        assertEquals(400, response.getStatusCode().value());
        assertEquals(
                "Invalid or malformed JSON request",
                response.getBody().message()
        );
    }

    @Test
    void shouldHandleUnexpectedExceptionWithoutExposingDetails() {

        Exception exception =
                new RuntimeException("Sensitive internal database details");

        ResponseEntity<ApiErrorResponse> response =
                handler.handleGeneralException(exception, request);

        assertEquals(500, response.getStatusCode().value());
        assertEquals(
                "An unexpected error occurred",
                response.getBody().message()
        );

        assertFalse(
                response.getBody().message()
                        .contains("Sensitive internal database details")
        );
    }
}
