package com.gym.workload.messaging;

import com.gym.workload.exception.TrainerWorkloadNotFoundException;
import com.gym.workload.model.ActionType;
import com.gym.workload.model.WorkloadUpdate;
import com.gym.workload.service.TrainerWorkloadService;
import jakarta.jms.JMSException;
import jakarta.jms.TextMessage;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jms.core.JmsTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoSpyBean;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

@SpringBootTest
@ActiveProfiles("test")
class WorkloadMessagingTest {

    private static final String QUEUE = "trainer.workload.queue";
    private static final String INVALID_MESSAGES = "trainer.workload.dlq";
    private static final String FAILED_MESSAGES = "ActiveMQ.DLQ";
    private static final YearMonth PERIOD = YearMonth.of(2026, 12);
    private static final int WAIT_MS = 10_000;

    @Autowired
    private JmsTemplate jmsTemplate;

    @MockitoSpyBean
    private TrainerWorkloadService workloadService;

    private String trainer;

    @BeforeEach
    void setUp() {
        trainer = "Trainer-" + UUID.randomUUID();
        jmsTemplate.setReceiveTimeout(WAIT_MS);
    }

    @Test
    void addAndDeleteMessagesShouldUpdateTheWorkloadInOrder() {
        send(json(60, "ADD"));
        send(json(30, "ADD"));
        send(json(60, "DELETE"));

        verify(workloadService, timeout(WAIT_MS)).updateWorkload(update(60, ActionType.DELETE));
        awaitDuration(30);
    }

    @Test
    void messageWithoutRequiredInformationShouldGoToTheDeadLetterQueueAndNotBlockTheNextOne() throws JMSException {
        send(json(60, "ADD").replace("\"trainingDate\":\"2026-12-15\",", ""));
        send(json(45, "ADD"));

        TextMessage deadLetter = receive(INVALID_MESSAGES);
        assertEquals("Missing or invalid fields: trainingDate", deadLetter.getStringProperty("deadLetterReason"));
        assertEquals("tx-42", deadLetter.getStringProperty("transactionId"));
        assertTrue(deadLetter.getText().contains(trainer));
        awaitDuration(45);
        verify(workloadService, never()).updateWorkload(update(60, ActionType.ADD));
    }

    @Test
    void malformedJsonShouldEndInTheBrokerDeadLetterQueue() throws JMSException {
        send("{not-json " + trainer);

        assertEquals("{not-json " + trainer, receive(FAILED_MESSAGES).getText());
    }

    @Test
    void failedMessageShouldBeRetriedAndThenSentToTheBrokerDeadLetterQueue() throws JMSException {
        doThrow(new IllegalStateException("storage failure")).when(workloadService).updateWorkload(any());

        send(json(60, "ADD"));

        assertTrue(receive(FAILED_MESSAGES).getText().contains(trainer));
        verify(workloadService, times(3)).updateWorkload(update(60, ActionType.ADD));
    }

    @Test
    void temporaryFailureShouldBeRecoveredByARetry() {
        doThrow(new IllegalStateException("temporary failure")).doCallRealMethod()
                .when(workloadService).updateWorkload(any());

        send(json(60, "ADD"));

        awaitDuration(60);
        verify(workloadService, times(2)).updateWorkload(update(60, ActionType.ADD));
    }

    private void awaitDuration(int expected) {
        long deadline = System.currentTimeMillis() + WAIT_MS;
        while (duration() != expected && System.currentTimeMillis() < deadline) {
            Thread.onSpinWait();
        }
        assertEquals(expected, duration());
    }

    private int duration() {
        try {
            return workloadService.getMonthlyDuration(trainer, PERIOD);
        } catch (TrainerWorkloadNotFoundException notFound) {
            return 0;
        }
    }

    private TextMessage receive(String queue) {
        return assertInstanceOf(TextMessage.class, jmsTemplate.receive(queue));
    }

    private void send(String body) {
        jmsTemplate.send(QUEUE, session -> {
            TextMessage message = session.createTextMessage(body);
            message.setStringProperty("messageType", "trainer-workload");
            message.setStringProperty("JMSXGroupID", trainer);
            message.setStringProperty("transactionId", "tx-42");
            return message;
        });
    }

    private WorkloadUpdate update(int duration, ActionType action) {
        return new WorkloadUpdate(trainer, "Maria", "Lopez", true, LocalDate.of(2026, 12, 15), duration, action);
    }

    private String json(int duration, String action) {
        return """
                {"username":"%s","firstName":"Maria","lastName":"Lopez","isActive":true,\
                "trainingDate":"2026-12-15","trainingDuration":%d,"actionType":"%s"}"""
                .formatted(trainer, duration, action);
    }
}
