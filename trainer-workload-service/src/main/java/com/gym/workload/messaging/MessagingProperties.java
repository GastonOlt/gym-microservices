package com.gym.workload.messaging;

import org.springframework.boot.context.properties.ConfigurationProperties;

import java.time.Duration;

@ConfigurationProperties("workload.messaging")
public record MessagingProperties(String queue, String deadLetterQueue, int prefetch, int maxRetries,
                                  Duration retryDelay) {

    public MessagingProperties {
        if (queue == null || queue.isBlank() || deadLetterQueue == null || deadLetterQueue.isBlank()) {
            throw new IllegalStateException("workload.messaging.queue and dead-letter-queue are required");
        }
    }
}
