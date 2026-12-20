package com.gym.workload.service;

import com.gym.workload.exception.TrainerWorkloadNotFoundException;
import com.gym.workload.model.TrainerStatus;
import com.gym.workload.model.TrainerWorkload;
import com.gym.workload.model.WorkloadUpdate;
import com.gym.workload.repository.TrainerWorkloadRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.YearMonth;
import java.util.Optional;

@Service
public class TrainerWorkloadServiceImpl implements TrainerWorkloadService {

    private static final Logger log = LoggerFactory.getLogger(TrainerWorkloadServiceImpl.class);

    private final TrainerWorkloadRepository repository;

    public TrainerWorkloadServiceImpl(TrainerWorkloadRepository repository) {
        this.repository = repository;
    }

    @Override
    public void updateWorkload(WorkloadUpdate update) {
        YearMonth period = YearMonth.from(update.trainingDate());
        log.debug("Updating workload: trainer={}, action={}, period={}, duration={}min", update.username(),
                update.actionType(), period, update.trainingDuration());
        repository.update(update.username(), current -> apply(current, update, period))
                .ifPresent(workload -> log.info("Workload updated: trainer={}, action={}, period={}, "
                                + "monthDuration={}min", update.username(), update.actionType(), period,
                        workload.durationOf(period)));
    }

    @Override
    public TrainerWorkload getWorkload(String username) {
        TrainerWorkload workload = repository.findByUsername(username).orElseThrow(() -> notFound(username));
        log.debug("Found workload of trainer={} with {} years", username, workload.years().size());
        return workload;
    }

    @Override
    public int getMonthlyDuration(String username, YearMonth period) {
        int duration = getWorkload(username).durationOf(period);
        log.debug("Trainer={} worked {}min in {}", username, duration, period);
        return duration;
    }

    private static Optional<TrainerWorkload> apply(Optional<TrainerWorkload> current, WorkloadUpdate update,
                                                   YearMonth period) {
        return switch (update.actionType()) {
            case ADD -> Optional.of(add(current.orElseGet(() -> TrainerWorkload.empty(update.username())), update,
                    period));
            case DELETE -> current.map(workload -> delete(workload, update, period))
                    .or(() -> {
                        log.warn("Deleted training ignored: trainer={} has no workload", update.username());
                        return Optional.empty();
                    });
        };
    }

    private static TrainerWorkload add(TrainerWorkload workload, WorkloadUpdate update, YearMonth period) {
        return withProfile(workload, update)
                .withMonthDuration(period, workload.durationOf(period) + update.trainingDuration());
    }

    private static TrainerWorkload delete(TrainerWorkload workload, WorkloadUpdate update, YearMonth period) {
        int monthDuration = workload.durationOf(period);
        if (update.trainingDuration() > monthDuration) {
            log.warn("Deleted training of {}min exceeds the {}min of trainer={} in {}: the month is reset to 0",
                    update.trainingDuration(), monthDuration, update.username(), period);
        }
        return withProfile(workload, update)
                .withMonthDuration(period, Math.max(0, monthDuration - update.trainingDuration()));
    }

    private static TrainerWorkload withProfile(TrainerWorkload workload, WorkloadUpdate update) {
        return workload.withProfile(update.firstName(), update.lastName(), TrainerStatus.of(update.active()));
    }

    private static TrainerWorkloadNotFoundException notFound(String username) {
        log.warn("Workload of trainer={} not found", username);
        return new TrainerWorkloadNotFoundException(username);
    }
}
