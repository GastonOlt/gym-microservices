package com.gym.workload.web.mapper;

import com.gym.workload.model.MonthSummary;
import com.gym.workload.model.TrainerWorkload;
import com.gym.workload.model.YearSummary;
import com.gym.workload.web.dto.response.MonthlyWorkloadResponse;
import com.gym.workload.web.dto.response.TrainerWorkloadResponse;
import org.springframework.stereotype.Component;

import java.time.YearMonth;

@Component
public class TrainerWorkloadMapper {

    public TrainerWorkloadResponse toResponse(TrainerWorkload workload) {
        return new TrainerWorkloadResponse(workload.username(), workload.firstName(), workload.lastName(),
                workload.status(), workload.years().stream().map(TrainerWorkloadMapper::toResponse).toList());
    }

    public MonthlyWorkloadResponse toMonthlyResponse(String username, YearMonth period, int duration) {
        return new MonthlyWorkloadResponse(username, period.getYear(), period.getMonthValue(), duration);
    }

    private static TrainerWorkloadResponse.Year toResponse(YearSummary year) {
        return new TrainerWorkloadResponse.Year(year.year(),
                year.months().stream().map(TrainerWorkloadMapper::toResponse).toList());
    }

    private static TrainerWorkloadResponse.Month toResponse(MonthSummary month) {
        return new TrainerWorkloadResponse.Month(month.month(), month.trainingSummaryDuration());
    }
}
