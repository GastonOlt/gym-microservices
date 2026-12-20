package com.gym.workload.service;

import com.gym.workload.model.TrainerWorkload;
import com.gym.workload.model.WorkloadUpdate;

import java.time.YearMonth;

public interface TrainerWorkloadService {

    void updateWorkload(WorkloadUpdate update);

    TrainerWorkload getWorkload(String username);

    int getMonthlyDuration(String username, YearMonth period);
}
