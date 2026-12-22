package com.gym.workload.messaging;

import com.gym.workload.logging.TransactionContext;
import com.gym.workload.service.TrainerWorkloadService;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validator;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.jms.annotation.JmsListener;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.messaging.handler.annotation.Payload;
import org.springframework.stereotype.Component;

import java.util.Set;
import java.util.stream.Collectors;

@Component
public class TrainerWorkloadListener {

    private static final Logger log = LoggerFactory.getLogger(TrainerWorkloadListener.class);

    private final TrainerWorkloadService workloadService;
    private final DeadLetterPublisher deadLetterPublisher;
    private final Validator validator;

    public TrainerWorkloadListener(TrainerWorkloadService workloadService, DeadLetterPublisher deadLetterPublisher,
                                   Validator validator) {
        this.workloadService = workloadService;
        this.deadLetterPublisher = deadLetterPublisher;
        this.validator = validator;
    }

    @JmsListener(destination = "${workload.messaging.queue}")
    public void onWorkload(@Payload TrainerWorkloadMessage message,
                           @Header(name = MessageProperties.TRANSACTION_ID, required = false) String transactionId) {
        try (MDC.MDCCloseable context = TransactionContext.open(transactionId)) {
            log.debug("Workload message received: action={}, date={}", message.actionType(), message.trainingDate());
            Set<ConstraintViolation<TrainerWorkloadMessage>> violations = validator.validate(message);
            if (violations.isEmpty()) {
                workloadService.updateWorkload(message.toUpdate());
            } else {
                deadLetterPublisher.publish(message, describe(violations));
            }
        }
    }

    private static String describe(Set<ConstraintViolation<TrainerWorkloadMessage>> violations) {
        return violations.stream()
                .map(violation -> violation.getPropertyPath().toString())
                .distinct()
                .sorted()
                .collect(Collectors.joining(", ", "Missing or invalid fields: ", ""));
    }
}
