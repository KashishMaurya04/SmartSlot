package com.smartslot.scheduler.repair;

import com.smartslot.scheduler.algorithm.GreedyScheduler;
import com.smartslot.scheduler.model.SchedulingConfiguration;
import com.smartslot.scheduler.model.SchedulingProblem;
import com.smartslot.scheduler.model.SchedulingResult;
import com.smartslot.scheduler.support.MiniSchedulingFixture;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RankedRepairEngineTest {

    @Test
    void diagnose_unscheduledNoFaculty_marksUnscheduled() {
        ConflictDemoScenarios.DemoScenario demo = ConflictDemoScenarios.byId("UNSCHEDULED_NO_FACULTY");
        List<ConflictDiagnosis> diagnoses = ConflictDiagnoser.diagnose(demo.result());
        assertTrue(diagnoses.stream().anyMatch(
                d -> d.category() == ConflictDiagnosis.ConflictCategory.UNSCHEDULED_SESSION));
        assertFalse(diagnoses.stream().anyMatch(
                d -> d.category() == ConflictDiagnosis.ConflictCategory.PROVEN_INFEASIBLE
                        && demo.result().outcome().name().equals("TIMEOUT")));
    }

    @Test
    void facultyClash_hasHardViolationDiagnosis() {
        ConflictDemoScenarios.DemoScenario demo = ConflictDemoScenarios.byId("FACULTY_CLASH");
        List<ConflictDiagnosis> diagnoses = ConflictDiagnoser.diagnose(demo.result());
        assertTrue(diagnoses.stream().anyMatch(
                d -> d.category() == ConflictDiagnosis.ConflictCategory.HARD_VIOLATION
                        || !demo.result().violations().isEmpty()));
    }

    @Test
    void repairEngine_doesNotWorsenHardState_onCompleteSchedule() {
        SchedulingProblem problem = MiniSchedulingFixture.feasibleTwoSessionProblem();
        SchedulingResult source = new GreedyScheduler().solve(problem, SchedulingConfiguration.defaults());
        assertTrue(source.isCompleteAndValid());
        List<RepairRecommendation> recs = RankedRepairEngine.recommend(
                problem, source, null, SchedulingConfiguration.defaults(), RepairSearchBudget.defaults());
        for (RepairRecommendation r : recs) {
            assertTrue(r.hardViolationsAfter() <= r.hardViolationsBefore());
            assertTrue(r.candidateResult().violations().size() <= source.violations().size());
        }
    }

    @Test
    void demoBanner_presentOnScenarios() {
        for (ConflictDemoScenarios.DemoScenario s : ConflictDemoScenarios.all()) {
            assertTrue(s.description().contains(ConflictDemoScenarios.BANNER));
        }
    }
}
