package com.smartslot.scheduler.algorithm;

import com.smartslot.scheduler.model.SchedulingConfiguration;
import com.smartslot.scheduler.model.SchedulingProblem;
import com.smartslot.scheduler.model.SchedulingResult;

public interface SchedulingAlgorithm {
    String name();

    SchedulingResult solve(SchedulingProblem problem, SchedulingConfiguration configuration);
}
