package com.gym.workload.model;

import org.junit.jupiter.api.Test;

import java.time.YearMonth;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TrainerWorkloadTest {

    private static final YearMonth DECEMBER_2026 = YearMonth.of(2026, 12);
    private static final TrainerWorkload EMPTY = TrainerWorkload.empty("Maria.Lopez");

    @Test
    void emptyWorkloadShouldHaveNoDuration() {
        assertEquals(0, EMPTY.durationOf(DECEMBER_2026));
        assertTrue(EMPTY.years().isEmpty());
    }

    @Test
    void withMonthDurationShouldCreateTheYearAndTheMonth() {
        TrainerWorkload workload = EMPTY.withMonthDuration(DECEMBER_2026, 60);

        assertEquals(60, workload.durationOf(DECEMBER_2026));
        assertEquals(List.of(new YearSummary(2026, List.of(new MonthSummary(12, 60)))), workload.years());
    }

    @Test
    void withMonthDurationShouldReplaceTheDurationOfTheMonth() {
        TrainerWorkload workload = EMPTY.withMonthDuration(DECEMBER_2026, 60).withMonthDuration(DECEMBER_2026, 90);

        assertEquals(90, workload.durationOf(DECEMBER_2026));
    }

    @Test
    void withMonthDurationShouldKeepYearsAndMonthsSorted() {
        TrainerWorkload workload = EMPTY
                .withMonthDuration(YearMonth.of(2027, 1), 30)
                .withMonthDuration(DECEMBER_2026, 60)
                .withMonthDuration(YearMonth.of(2026, 3), 45);

        assertEquals(List.of(
                new YearSummary(2026, List.of(new MonthSummary(3, 45), new MonthSummary(12, 60))),
                new YearSummary(2027, List.of(new MonthSummary(1, 30)))), workload.years());
    }

    @Test
    void zeroDurationShouldRemoveTheMonthAndTheEmptyYear() {
        TrainerWorkload workload = EMPTY
                .withMonthDuration(DECEMBER_2026, 60)
                .withMonthDuration(YearMonth.of(2027, 1), 30)
                .withMonthDuration(DECEMBER_2026, 0);

        assertEquals(List.of(new YearSummary(2027, List.of(new MonthSummary(1, 30)))), workload.years());
    }

    @Test
    void negativeDurationShouldBeRejected() {
        assertThrows(IllegalArgumentException.class, () -> EMPTY.withMonthDuration(DECEMBER_2026, -1));
    }

    @Test
    void withProfileShouldKeepTheYears() {
        TrainerWorkload workload = EMPTY.withMonthDuration(DECEMBER_2026, 60)
                .withProfile("Maria", "Lopez", TrainerStatus.ACTIVE);

        assertEquals("Maria", workload.firstName());
        assertEquals("Lopez", workload.lastName());
        assertEquals(TrainerStatus.ACTIVE, workload.status());
        assertEquals(60, workload.durationOf(DECEMBER_2026));
    }

    @Test
    void trainerStatusShouldFollowTheActiveFlag() {
        assertEquals(TrainerStatus.ACTIVE, TrainerStatus.of(true));
        assertEquals(TrainerStatus.INACTIVE, TrainerStatus.of(false));
    }
}
