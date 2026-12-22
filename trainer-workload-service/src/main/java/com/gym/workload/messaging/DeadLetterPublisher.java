package com.gym.workload.messaging;

import com.gym.workload.logging.TransactionContext;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.jms.core.JmsTemplate;
import org.springframework.stereotype.Component;

@Component
public class DeadLetterPublisher {

    private static final Logger log = LoggerFactory.getLogger(DeadLetterPublisher.class);

    private final JmsTemplate jmsTemplate;
    private final String deadLetterQueue;

    public DeadLetterPublisher(JmsTemplate jmsTemplate, MessagingProperties properties) {
        this.jmsTemplate = jmsTemplate;
        this.deadLetterQueue = properties.deadLetterQueue();
    }

    public void publish(TrainerWorkloadMessage workload, String reason) {
        jmsTemplate.convertAndSend(deadLetterQueue, workload, message -> {
            message.setStringProperty(MessageProperties.TRANSACTION_ID, TransactionContext.currentId());
            message.setStringProperty(MessageProperties.DEAD_LETTER_REASON, reason);
            return message;
        });
        log.warn("Invalid message sent to {}: {}", deadLetterQueue, reason);
    }
}
