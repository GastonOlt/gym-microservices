package com.gym.workload.repository;

import com.gym.workload.model.TrainerWorkload;
import org.springframework.stereotype.Repository;

import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.UnaryOperator;

@Repository
public class InMemoryTrainerWorkloadRepository implements TrainerWorkloadRepository {

    private final Map<String, TrainerWorkload> workloads = new ConcurrentHashMap<>();

    @Override
    public Optional<TrainerWorkload> findByUsername(String username) {
        return Optional.ofNullable(workloads.get(username));
    }

    @Override
    public Optional<TrainerWorkload> update(String username, UnaryOperator<Optional<TrainerWorkload>> updater) {
        return Optional.ofNullable(workloads.compute(username,
                (key, current) -> updater.apply(Optional.ofNullable(current)).orElse(null)));
    }
}
