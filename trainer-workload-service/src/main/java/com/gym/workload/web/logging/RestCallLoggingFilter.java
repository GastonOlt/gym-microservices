package com.gym.workload.web.logging;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.Ordered;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;
import org.springframework.web.util.ContentCachingRequestWrapper;
import org.springframework.web.util.ContentCachingResponseWrapper;

import java.io.IOException;
import java.nio.charset.StandardCharsets;

@Component
@Order(Ordered.HIGHEST_PRECEDENCE + 1)
public class RestCallLoggingFilter extends OncePerRequestFilter {

    private static final Logger log = LoggerFactory.getLogger(RestCallLoggingFilter.class);
    private static final String API_PATH = "/api/";
    private static final int MAX_LOGGED_PAYLOAD = 10_000;
    private static final String EMPTY_PAYLOAD = "<empty>";

    @Override
    protected boolean shouldNotFilter(HttpServletRequest request) {
        return !request.getRequestURI().startsWith(API_PATH);
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response, FilterChain chain)
            throws ServletException, IOException {
        ContentCachingRequestWrapper cachingRequest = new ContentCachingRequestWrapper(request, MAX_LOGGED_PAYLOAD);
        ContentCachingResponseWrapper cachingResponse = new ContentCachingResponseWrapper(response);
        String endpoint = endpointOf(request);
        long start = System.nanoTime();
        log.info("REST call started: {}", endpoint);
        try {
            chain.doFilter(cachingRequest, cachingResponse);
        } finally {
            long elapsedMillis = (System.nanoTime() - start) / 1_000_000;
            logCall(endpoint, cachingRequest, cachingResponse, elapsedMillis);
            cachingResponse.copyBodyToResponse();
        }
    }

    private static void logCall(String endpoint, ContentCachingRequestWrapper request,
                                ContentCachingResponseWrapper response, long elapsedMillis) {
        log.info("REST call request: {} body={}", endpoint, payloadOf(request.getContentAsByteArray()));
        int status = response.getStatus();
        String responseBody = payloadOf(response.getContentAsByteArray());
        if (status >= 500) {
            log.error("REST call failed: {} status={} time={}ms response={}", endpoint, status, elapsedMillis,
                    responseBody);
        } else if (status >= 400) {
            log.warn("REST call rejected: {} status={} time={}ms response={}", endpoint, status, elapsedMillis,
                    responseBody);
        } else {
            log.info("REST call completed: {} status={} time={}ms", endpoint, status, elapsedMillis);
            log.debug("REST call response: {} body={}", endpoint, responseBody);
        }
    }

    private static String endpointOf(HttpServletRequest request) {
        String query = request.getQueryString();
        return request.getMethod() + " " + request.getRequestURI() + (query == null ? "" : "?" + query);
    }

    private static String payloadOf(byte[] content) {
        if (content.length == 0) {
            return EMPTY_PAYLOAD;
        }
        String payload = new String(content, StandardCharsets.UTF_8);
        return payload.length() > MAX_LOGGED_PAYLOAD ? payload.substring(0, MAX_LOGGED_PAYLOAD) + "...(truncated)"
                : payload;
    }
}
