package com.gym.workload.model;

import java.time.YearMonth;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

public record TrainerWorkload(String username, String firstName, String lastName, TrainerStatus status,
                              List<YearSummary> years) {

    public TrainerWorkload {
        years = List.copyOf(years);
    }

    public static TrainerWorkload empty(String username) {
        return new TrainerWorkload(username, null, null, TrainerStatus.INACTIVE, List.of());
    }

    public TrainerWorkload withProfile(String firstName, String lastName, TrainerStatus status) {
        return new TrainerWorkload(username, firstName, lastName, status, years);
    }

    public int durationOf(YearMonth period) {
        return years.stream()
                .filter(summary -> summary.year() == period.getYear())
                .mapToInt(summary -> summary.durationOf(period.getMonthValue()))
                .findFirst()
                .orElse(0);
    }

    public TrainerWorkload withMonthDuration(YearMonth period, int duration) {
        if (duration < 0) {
            throw new IllegalArgumentException("Training duration cannot be negative: " + duration);
        }
        YearSummary updatedYear = years.stream()
                .filter(summary -> summary.year() == period.getYear())
                .findFirst()
                .orElseGet(() -> YearSummary.empty(period.getYear()))
                .withMonthDuration(period.getMonthValue(), duration);
        Stream<YearSummary> otherYears = years.stream().filter(summary -> summary.year() != period.getYear());
        Stream<YearSummary> keptYear = updatedYear.isEmpty() ? Stream.empty() : Stream.of(updatedYear);
        return new TrainerWorkload(username, firstName, lastName, status, Stream.concat(otherYears, keptYear)
                .sorted(Comparator.comparingInt(YearSummary::year))
                .toList());
    }
}
