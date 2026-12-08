package com.fullstack3.threads.exception;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

import java.util.Map;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.client.ResourceAccessException;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();

    @Test
    void handleGeneralException_returnsInternalServerError() {
        ResponseEntity<Object> response = handler.handleGeneralException(new Exception("Error inesperado"));

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        assertNotNull(response.getBody());
        @SuppressWarnings("unchecked")
        Map<String, Object> body = (Map<String, Object>) response.getBody();
        assertEquals("Error interno en el Sistema de Gestión del Foro", body.get("message"));
    }

    @Test
    void handleServiceUnavailable_returnsServiceUnavailable() {
        ResponseEntity<Object> response = handler.handleServiceUnavailable(new ResourceAccessException("Timeout"));

        assertEquals(HttpStatus.SERVICE_UNAVAILABLE, response.getStatusCode());
    }

    @Test
    void handleRuntimeException_returnsBadRequest() {
        ResponseEntity<Object> response = handler.handleRuntimeException(new RuntimeException("Dato inválido"));

        assertEquals(HttpStatus.BAD_REQUEST, response.getStatusCode());
    }
}