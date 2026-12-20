package com.gym.workload.model;

import java.time.LocalDate;

public record WorkloadUpdate(String username, String firstName, String lastName, boolean active,
                             LocalDate trainingDate, int trainingDuration, ActionType actionType) {
}
