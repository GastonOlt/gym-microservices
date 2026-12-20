package com.gym.workload.exception;

public class TrainerWorkloadNotFoundException extends RuntimeException {

    public TrainerWorkloadNotFoundException(String username) {
        super("Workload of trainer '" + username + "' not found");
    }
}
