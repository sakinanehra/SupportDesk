package com.supportdesk.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.supportdesk.common.api.ApiResponse;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

/**
 * Security filters run BEFORE Spring MVC, so @RestControllerAdvice cannot format their errors.
 * This helper writes the same ApiResponse envelope by hand, keeping every error response consistent.
 */
@Component
public class SecurityErrorWriter {

    private final ObjectMapper objectMapper;

    public SecurityErrorWriter(ObjectMapper objectMapper) {
        this.objectMapper = objectMapper;
    }

    public void writeError(HttpServletResponse response, HttpStatus status, String message) throws IOException {
        write(response, status, ApiResponse.error(message));
    }

    public void writeSuccess(HttpServletResponse response, String message) throws IOException {
        write(response, HttpStatus.OK, ApiResponse.ok(message, null));
    }

    private void write(HttpServletResponse response, HttpStatus status, ApiResponse<?> body) throws IOException {
        response.setStatus(status.value());
        response.setContentType(MediaType.APPLICATION_JSON_VALUE);
        response.setCharacterEncoding(StandardCharsets.UTF_8.name());
        objectMapper.writeValue(response.getWriter(), body);
    }
}
