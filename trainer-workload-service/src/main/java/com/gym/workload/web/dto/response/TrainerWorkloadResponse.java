package com.gym.workload.web.dto.response;

import com.gym.workload.model.TrainerStatus;
import io.swagger.v3.oas.annotations.media.Schema;

import java.util.List;

@Schema(description = "Monthly summary of the trainings of a trainer, grouped by year")
public record TrainerWorkloadResponse(
        @Schema(example = "Maria.Lopez") String username,
        @Schema(example = "Maria") String firstName,
        @Schema(example = "Lopez") String lastName,
        @Schema(example = "ACTIVE") TrainerStatus status,
        List<Year> years) {

    @Schema(name = "WorkloadYear", description = "Months of the year with trainings")
    public record Year(@Schema(example = "2026") int year, List<Month> months) {
    }

    @Schema(name = "WorkloadMonth", description = "Total duration of the trainings of the month")
    public record Month(
            @Schema(example = "12") int month,
            @Schema(description = "Duration in minutes", example = "120") int trainingSummaryDuration) {
    }
}
