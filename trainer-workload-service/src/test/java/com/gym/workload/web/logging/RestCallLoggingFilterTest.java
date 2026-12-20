package com.gym.workload.web.logging;

import jakarta.servlet.FilterChain;
import jakarta.servlet.http.HttpServletResponse;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RestCallLoggingFilterTest {

    private final RestCallLoggingFilter filter = new RestCallLoggingFilter();

    @ParameterizedTest
    @ValueSource(ints = {200, 404, 500})
    void filterShouldPassRequestBodyToHandlerAndCopyResponseBodyToClient(int status) throws Exception {
        MockHttpServletRequest request = apiRequest();
        request.setContent("{\"username\":\"Maria.Lopez\"}".getBytes(StandardCharsets.UTF_8));
        MockHttpServletResponse response = new MockHttpServletResponse();
        FilterChain chain = (req, res) -> {
            req.getInputStream().readAllBytes();
            ((HttpServletResponse) res).setStatus(status);
            res.getWriter().write("{\"message\":\"done\"}");
        };

        filter.doFilter(request, response, chain);

        assertEquals(status, response.getStatus());
        assertEquals("{\"message\":\"done\"}", response.getContentAsString());
    }

    @Test
    void filterShouldHandleLargeAndEmptyBodies() throws Exception {
        MockHttpServletRequest request = apiRequest();
        MockHttpServletResponse response = new MockHttpServletResponse();
        String largeBody = "x".repeat(20_000);

        filter.doFilter(request, response, (req, res) -> res.getWriter().write(largeBody));

        assertEquals(largeBody, response.getContentAsString());
    }

    @Test
    void filterShouldOnlyLogApiCalls() {
        MockHttpServletRequest swagger = new MockHttpServletRequest("GET", "/swagger-ui/index.html");

        assertTrue(filter.shouldNotFilter(swagger));
        assertFalse(filter.shouldNotFilter(apiRequest()));
    }

    private static MockHttpServletRequest apiRequest() {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/v1/trainer-workloads");
        request.setQueryString("debug=true");
        return request;
    }
}
