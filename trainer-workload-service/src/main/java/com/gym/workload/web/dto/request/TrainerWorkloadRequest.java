package com.gym.workload.web.dto.request;

import com.gym.workload.model.ActionType;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

@Schema(description = "Training added to or deleted from the main service, with the trainer data")
public record TrainerWorkloadRequest(
        @Schema(example = "Maria.Lopez") @NotBlank @Size(max = 100) String username,
        @Schema(example = "Maria") @NotBlank @Size(max = 100) String firstName,
        @Schema(example = "Lopez") @NotBlank @Size(max = 100) String lastName,
        @Schema(example = "true") @NotNull Boolean isActive,
        @Schema(example = "2026-12-15") @NotNull LocalDate trainingDate,
        @Schema(description = "Duration in minutes", example = "60") @NotNull @Positive Integer trainingDuration,
        @Schema(description = "ADD when the training is planned, DELETE when it is cancelled", example = "ADD")
        @NotNull ActionType actionType) {
}
