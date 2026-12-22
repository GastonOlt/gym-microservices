package com.gym.workload.web.logging;

import com.gym.workload.logging.TransactionContext;
import org.junit.jupiter.api.Test;
import org.slf4j.MDC;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

class TransactionIdFilterTest {

    private final TransactionIdFilter filter = new TransactionIdFilter();

    @Test
    void filterShouldReuseTheTransactionIdOfTheUpstreamService() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("POST", "/api/v1/trainer-workloads");
        request.addHeader(TransactionIdFilter.HEADER, "upstream-tx-1");
        MockHttpServletResponse response = new MockHttpServletResponse();
        AtomicReference<String> idDuringRequest = new AtomicReference<>();

        filter.doFilter(request, response, (req, res) -> idDuringRequest.set(MDC.get(TransactionContext.MDC_KEY)));

        assertEquals("upstream-tx-1", idDuringRequest.get());
        assertEquals("upstream-tx-1", response.getHeader(TransactionIdFilter.HEADER));
        assertNull(MDC.get(TransactionContext.MDC_KEY));
    }

    @Test
    void filterShouldGenerateATransactionIdWhenTheReceivedOneIsInvalid() throws Exception {
        MockHttpServletRequest request = new MockHttpServletRequest("GET", "/api/v1/trainer-workloads/x");
        request.addHeader(TransactionIdFilter.HEADER, "bad id\nwith injected line");
        MockHttpServletResponse response = new MockHttpServletResponse();

        filter.doFilter(request, response, (req, res) -> { });

        String generated = response.getHeader(TransactionIdFilter.HEADER);
        assertNotNull(generated);
        assertNotEquals("bad id\nwith injected line", generated);
    }
}
