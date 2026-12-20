package com.gym.workload.repository;

import com.gym.workload.model.TrainerWorkload;

import java.util.Optional;
import java.util.function.UnaryOperator;

public interface TrainerWorkloadRepository {

    Optional<TrainerWorkload> findByUsername(String username);

    Optional<TrainerWorkload> update(String username, UnaryOperator<Optional<TrainerWorkload>> updater);
}
