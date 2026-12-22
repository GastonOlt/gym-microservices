package com.gym.workload.messaging;

import com.gym.workload.logging.TransactionContext;
import com.gym.workload.model.ActionType;
import com.gym.workload.model.WorkloadUpdate;
import com.gym.workload.service.TrainerWorkloadService;
import jakarta.validation.Validation;
import jakarta.validation.ValidatorFactory;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;

@ExtendWith(MockitoExtension.class)
class TrainerWorkloadListenerTest {

    private static final LocalDate DATE = LocalDate.of(2026, 12, 15);
    private static final TrainerWorkloadMessage VALID = new TrainerWorkloadMessage("Maria.Lopez", "Maria", "Lopez",
            true, DATE, 60, ActionType.ADD);

    private static ValidatorFactory validatorFactory;

    @Mock
    private TrainerWorkloadService workloadService;

    @Mock
    private DeadLetterPublisher deadLetterPublisher;

    private TrainerWorkloadListener listener;

    @BeforeAll
    static void openValidator() {
        validatorFactory = Validation.buildDefaultValidatorFactory();
    }

    @AfterAll
    static void closeValidator() {
        validatorFactory.close();
    }

    @BeforeEach
    void setUp() {
        listener = new TrainerWorkloadListener(workloadService, deadLetterPublisher, validatorFactory.getValidator());
    }

    @Test
    void validMessageShouldUpdateTheWorkload() {
        listener.onWorkload(VALID, "tx-42");

        verify(workloadService).updateWorkload(new WorkloadUpdate("Maria.Lopez", "Maria", "Lopez", true, DATE, 60,
                ActionType.ADD));
        verifyNoInteractions(deadLetterPublisher);
    }

    @Test
    void messageWithMissingFieldsShouldBeSentToTheDeadLetterQueue() {
        TrainerWorkloadMessage invalid = new TrainerWorkloadMessage(" ", "Maria", "Lopez", null, null, 60, null);

        listener.onWorkload(invalid, "tx-42");

        verify(deadLetterPublisher).publish(invalid,
                "Missing or invalid fields: actionType, isActive, trainingDate, username");
        verifyNoInteractions(workloadService);
    }

    @Test
    void nonPositiveDurationShouldBeSentToTheDeadLetterQueue() {
        TrainerWorkloadMessage invalid = new TrainerWorkloadMessage("Maria.Lopez", "Maria", "Lopez", true, DATE, 0,
                ActionType.ADD);

        listener.onWorkload(invalid, null);

        verify(deadLetterPublisher).publish(invalid, "Missing or invalid fields: trainingDuration");
        verifyNoInteractions(workloadService);
    }

    @Test
    void transactionIdShouldBeAvailableOnlyWhileProcessing() {
        AtomicReference<String> transactionId = new AtomicReference<>();
        doAnswer(invocation -> {
            transactionId.set(TransactionContext.currentId());
            return null;
        }).when(workloadService).updateWorkload(any());

        listener.onWorkload(VALID, "tx-42");

        assertEquals("tx-42", transactionId.get());
        assertNull(TransactionContext.currentId());
    }

    @Test
    void processingFailureShouldBePropagatedToTriggerTheRedelivery() {
        doThrow(new IllegalStateException("storage failure")).when(workloadService).updateWorkload(any());

        assertThrows(IllegalStateException.class, () -> listener.onWorkload(VALID, "tx-42"));
        assertNull(TransactionContext.currentId());
    }
}
