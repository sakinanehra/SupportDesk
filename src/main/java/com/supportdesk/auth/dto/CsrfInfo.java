package com.supportdesk.auth.dto;

/** Tells API clients which header must carry the CSRF token, and what its current value is. */
public record CsrfInfo(String headerName, String parameterName, String token) {
}
