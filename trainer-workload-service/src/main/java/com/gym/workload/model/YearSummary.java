package com.gym.workload.model;

import java.util.Comparator;
import java.util.List;
import java.util.stream.Stream;

public record YearSummary(int year, List<MonthSummary> months) {

    public YearSummary {
        months = List.copyOf(months);
    }

    public static YearSummary empty(int year) {
        return new YearSummary(year, List.of());
    }

    public int durationOf(int month) {
        return months.stream()
                .filter(summary -> summary.month() == month)
                .mapToInt(MonthSummary::trainingSummaryDuration)
                .findFirst()
                .orElse(0);
    }

    public YearSummary withMonthDuration(int month, int duration) {
        Stream<MonthSummary> otherMonths = months.stream().filter(summary -> summary.month() != month);
        Stream<MonthSummary> updatedMonth = duration > 0 ? Stream.of(new MonthSummary(month, duration)) : Stream.empty();
        return new YearSummary(year, Stream.concat(otherMonths, updatedMonth)
                .sorted(Comparator.comparingInt(MonthSummary::month))
                .toList());
    }

    public boolean isEmpty() {
        return months.isEmpty();
    }
}
