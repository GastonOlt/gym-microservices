package com.gym.workload.repository;

import com.gym.workload.model.TrainerWorkload;
import org.junit.jupiter.api.Test;

import java.time.YearMonth;
import java.util.Optional;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class InMemoryTrainerWorkloadRepositoryTest {

    private static final String TRAINER = "Maria.Lopez";
    private static final YearMonth PERIOD = YearMonth.of(2026, 12);

    private final InMemoryTrainerWorkloadRepository repository = new InMemoryTrainerWorkloadRepository();

    @Test
    void findByUsernameShouldBeEmptyForUnknownTrainer() {
        assertTrue(repository.findByUsername(TRAINER).isEmpty());
    }

    @Test
    void updateShouldStoreTheResultOfTheUpdater() {
        TrainerWorkload workload = TrainerWorkload.empty(TRAINER).withMonthDuration(PERIOD, 60);

        Optional<TrainerWorkload> stored = repository.update(TRAINER, current -> Optional.of(workload));

        assertEquals(Optional.of(workload), stored);
        assertEquals(Optional.of(workload), repository.findByUsername(TRAINER));
    }

    @Test
    void updateShouldPassTheCurrentWorkloadToTheUpdater() {
        TrainerWorkload workload = TrainerWorkload.empty(TRAINER);
        repository.update(TRAINER, current -> Optional.of(workload));

        repository.update(TRAINER, current -> {
            assertEquals(Optional.of(workload), current);
            return current;
        });
    }

    @Test
    void emptyResultShouldLeaveTheTrainerWithoutWorkload() {
        repository.update(TRAINER, current -> Optional.of(TrainerWorkload.empty(TRAINER)));

        Optional<TrainerWorkload> stored = repository.update(TRAINER, current -> Optional.empty());

        assertTrue(stored.isEmpty());
        assertTrue(repository.findByUsername(TRAINER).isEmpty());
    }

    @Test
    void concurrentUpdatesShouldNotLoseDurations() throws InterruptedException {
        ExecutorService executor = Executors.newFixedThreadPool(8);
        IntStream.range(0, 100).forEach(i -> executor.submit(() -> repository.update(TRAINER, current -> {
            TrainerWorkload workload = current.orElseGet(() -> TrainerWorkload.empty(TRAINER));
            return Optional.of(workload.withMonthDuration(PERIOD, workload.durationOf(PERIOD) + 10));
        })));
        executor.shutdown();

        assertTrue(executor.awaitTermination(10, TimeUnit.SECONDS));
        assertEquals(1000, repository.findByUsername(TRAINER).orElseThrow().durationOf(PERIOD));
    }
}
