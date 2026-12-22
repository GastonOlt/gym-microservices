package com.gym.workload.messaging;

import com.gym.workload.model.ActionType;
import com.gym.workload.model.WorkloadUpdate;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

import java.time.LocalDate;

public record TrainerWorkloadMessage(@NotBlank @Size(max = 100) String username,
                                     @NotBlank @Size(max = 100) String firstName,
                                     @NotBlank @Size(max = 100) String lastName,
                                     @NotNull Boolean isActive,
                                     @NotNull LocalDate trainingDate,
                                     @NotNull @Positive Integer trainingDuration,
                                     @NotNull ActionType actionType) {

    public WorkloadUpdate toUpdate() {
        return new WorkloadUpdate(username, firstName, lastName, isActive, trainingDate, trainingDuration,
                actionType);
    }
}
