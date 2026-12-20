package com.gym.workload.service;

import com.gym.workload.exception.TrainerWorkloadNotFoundException;
import com.gym.workload.model.ActionType;
import com.gym.workload.model.TrainerStatus;
import com.gym.workload.model.TrainerWorkload;
import com.gym.workload.model.WorkloadUpdate;
import com.gym.workload.repository.InMemoryTrainerWorkloadRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.time.YearMonth;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TrainerWorkloadServiceImplTest {

    private static final String TRAINER = "Maria.Lopez";
    private static final LocalDate DATE = LocalDate.of(2026, 12, 15);
    private static final YearMonth PERIOD = YearMonth.from(DATE);

    private TrainerWorkloadServiceImpl service;

    @BeforeEach
    void setUp() {
        service = new TrainerWorkloadServiceImpl(new InMemoryTrainerWorkloadRepository());
    }

    @Test
    void addShouldCreateTheWorkloadOfANewTrainer() {
        service.updateWorkload(update(ActionType.ADD, DATE, 60));

        TrainerWorkload workload = service.getWorkload(TRAINER);
        assertEquals("Maria", workload.firstName());
        assertEquals("Lopez", workload.lastName());
        assertEquals(TrainerStatus.ACTIVE, workload.status());
        assertEquals(60, workload.durationOf(PERIOD));
    }

    @Test
    void addShouldSumTheTrainingsOfTheSameMonth() {
        service.updateWorkload(update(ActionType.ADD, DATE, 60));
        service.updateWorkload(update(ActionType.ADD, DATE.plusDays(1), 45));

        assertEquals(105, service.getMonthlyDuration(TRAINER, PERIOD));
    }

    @Test
    void addShouldKeepEachMonthApart() {
        service.updateWorkload(update(ActionType.ADD, DATE, 60));
        service.updateWorkload(update(ActionType.ADD, DATE.plusMonths(1), 30));

        assertEquals(60, service.getMonthlyDuration(TRAINER, PERIOD));
        assertEquals(30, service.getMonthlyDuration(TRAINER, PERIOD.plusMonths(1)));
    }

    @Test
    void addShouldUpdateTheTrainerProfile() {
        service.updateWorkload(update(ActionType.ADD, DATE, 60));
        service.updateWorkload(new WorkloadUpdate(TRAINER, "Maria", "Gomez", false, DATE, 30, ActionType.ADD));

        TrainerWorkload workload = service.getWorkload(TRAINER);
        assertEquals("Gomez", workload.lastName());
        assertEquals(TrainerStatus.INACTIVE, workload.status());
    }

    @Test
    void deleteShouldSubtractTheTrainingDuration() {
        service.updateWorkload(update(ActionType.ADD, DATE, 60));
        service.updateWorkload(update(ActionType.ADD, DATE, 45));

        service.updateWorkload(update(ActionType.DELETE, DATE, 60));

        assertEquals(45, service.getMonthlyDuration(TRAINER, PERIOD));
    }

    @Test
    void deleteOfTheLastTrainingShouldLeaveTheMonthAtZero() {
        service.updateWorkload(update(ActionType.ADD, DATE, 60));

        service.updateWorkload(update(ActionType.DELETE, DATE, 60));

        assertEquals(0, service.getMonthlyDuration(TRAINER, PERIOD));
        assertTrue(service.getWorkload(TRAINER).years().isEmpty());
    }

    @Test
    void deleteShouldNeverLeaveANegativeDuration() {
        service.updateWorkload(update(ActionType.ADD, DATE, 30));

        service.updateWorkload(update(ActionType.DELETE, DATE, 60));

        assertEquals(0, service.getMonthlyDuration(TRAINER, PERIOD));
    }

    @Test
    void deleteForUnknownTrainerShouldBeIgnored() {
        service.updateWorkload(update(ActionType.DELETE, DATE, 60));

        assertThrows(TrainerWorkloadNotFoundException.class, () -> service.getWorkload(TRAINER));
    }

    @Test
    void monthlyDurationShouldBeZeroForAMonthWithoutTrainings() {
        service.updateWorkload(update(ActionType.ADD, DATE, 60));

        assertEquals(0, service.getMonthlyDuration(TRAINER, PERIOD.minusMonths(1)));
    }

    @Test
    void readsShouldFailForUnknownTrainer() {
        assertThrows(TrainerWorkloadNotFoundException.class, () -> service.getWorkload(TRAINER));
        assertThrows(TrainerWorkloadNotFoundException.class, () -> service.getMonthlyDuration(TRAINER, PERIOD));
    }

    private static WorkloadUpdate update(ActionType actionType, LocalDate date, int duration) {
        return new WorkloadUpdate(TRAINER, "Maria", "Lopez", true, date, duration, actionType);
    }
}
