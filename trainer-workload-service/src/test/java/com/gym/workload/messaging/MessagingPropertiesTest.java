package com.gym.workload.messaging;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import java.time.Duration;

import static org.junit.jupiter.api.Assertions.assertThrows;

class MessagingPropertiesTest {

    @ParameterizedTest
    @CsvSource({",workload.dlq", "' ',workload.dlq", "workload.queue,", "workload.queue,' '"})
    void queuesShouldBeRequired(String queue, String deadLetterQueue) {
        assertThrows(IllegalStateException.class,
                () -> new MessagingProperties(queue, deadLetterQueue, 1, 3, Duration.ofSeconds(1)));
    }
}
