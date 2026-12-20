package com.gym.workload.web.dto.response;

import io.swagger.v3.oas.annotations.media.Schema;

@Schema(description = "Total duration of the trainings of a trainer in one month")
public record MonthlyWorkloadResponse(
        @Schema(example = "Maria.Lopez") String username,
        @Schema(example = "2026") int year,
        @Schema(example = "12") int month,
        @Schema(description = "Duration in minutes, 0 when there are no trainings", example = "120")
        int trainingSummaryDuration) {
}
