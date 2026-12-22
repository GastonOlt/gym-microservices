package com.gym.workload.logging;

import org.slf4j.MDC;

import java.util.UUID;
import java.util.regex.Pattern;

public final class TransactionContext {

    public static final String MDC_KEY = "transactionId";

    private static final Pattern VALID_ID = Pattern.compile("[A-Za-z0-9-]{1,64}");

    private TransactionContext() {
    }

    public static MDC.MDCCloseable open(String receivedId) {
        return MDC.putCloseable(MDC_KEY, resolve(receivedId));
    }

    public static String currentId() {
        return MDC.get(MDC_KEY);
    }

    private static String resolve(String receivedId) {
        return receivedId != null && VALID_ID.matcher(receivedId).matches()
                ? receivedId : UUID.randomUUID().toString();
    }
}
