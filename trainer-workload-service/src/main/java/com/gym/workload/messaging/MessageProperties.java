package com.gym.workload.messaging;

final class MessageProperties {

    static final String TYPE = "messageType";
    static final String WORKLOAD_TYPE = "trainer-workload";
    static final String TRANSACTION_ID = "transactionId";
    static final String DEAD_LETTER_REASON = "deadLetterReason";

    private MessageProperties() {
    }
}
