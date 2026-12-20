package com.gym.workload.web.exception;

import com.gym.workload.web.dto.response.ErrorResponse;
import com.gym.workload.web.logging.TransactionIdFilter;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.mock.web.MockHttpServletRequest;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;

class GlobalExceptionHandlerTest {

    private final GlobalExceptionHandler handler = new GlobalExceptionHandler();
    private final MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/trainer-workloads/x");

    @AfterEach
    void clearMdc() {
        MDC.clear();
    }

    @Test
    void authenticationErrorShouldReturnUnauthorizedWithBearerChallenge() {
        ResponseEntity<ErrorResponse> response = handler.handleAuthentication(request);

        assertEquals(HttpStatus.UNAUTHORIZED, response.getStatusCode());
        assertNotNull(response.getHeaders().getFirst(HttpHeaders.WWW_AUTHENTICATE));
        assertEquals("Missing, invalid or expired token", response.getBody().message());
    }

    @Test
    void accessDeniedShouldReturnForbidden() {
        ResponseEntity<ErrorResponse> response = handler.handleAccessDenied(request);

        assertEquals(HttpStatus.FORBIDDEN, response.getStatusCode());
    }

    @Test
    void errorBodyShouldCarryTheTransactionId() {
        MDC.put(TransactionIdFilter.MDC_KEY, "tx-123");

        ResponseEntity<ErrorResponse> response = handler.handleUnexpected(new IllegalStateException("boom"), request);

        assertEquals(HttpStatus.INTERNAL_SERVER_ERROR, response.getStatusCode());
        assertEquals("tx-123", response.getBody().transactionId());
        assertEquals("/api/v1/trainer-workloads/x", response.getBody().path());
    }
}
