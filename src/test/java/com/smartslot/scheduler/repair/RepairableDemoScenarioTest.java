package com.smartslot.scheduler.repair;

import com.smartslot.scheduler.model.SchedulingConfiguration;
import com.smartslot.scheduler.model.SchedulingResult;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class RepairableDemoScenarioTest {

    @Test
    void repairableRoomClash_hasSessionIdentityAndFeasibleRepair() {
        ConflictDemoScenarios.DemoScenario demo = ConflictDemoScenarios.byId("REPAIRABLE_ROOM_CLASH");
        assertNotNull(demo);
        assertFalse(demo.result().violations().isEmpty());

        List<ConflictDiagnosis> diagnoses = ConflictDiagnoser.diagnose(demo.result());
        assertTrue(diagnoses.stream().anyMatch(d ->
                d.category() == ConflictDiagnosis.ConflictCategory.HARD_VIOLATION
                        && d.affectedSessionKey() != null
                        && !d.affectedSessionKey().isBlank()));

        ConflictDiagnosis focus = diagnoses.stream()
                .filter(d -> d.constraintId().name().contains("ROOM") || d.affectedSessionKey() != null)
                .findFirst()
                .orElse(diagnoses.getFirst());

        List<RepairRecommendation> recs = RankedRepairEngine.recommend(
                demo.problem(),
                demo.result(),
                focus,
                SchedulingConfiguration.defaults(),
                RepairSearchBudget.defaults());
        assertFalse(recs.isEmpty(), "Expected at least one feasible repair for isolated room clash");
        RepairRecommendation best = recs.getFirst();
        assertTrue(best.hardViolationsAfter() < best.hardViolationsBefore()
                || best.candidateResult().isCompleteAndValid());
        SchedulingResult after = best.candidateResult();
        assertTrue(after.violations().size() <= demo.result().violations().size());
        // Original demo result object remains the broken source used for before-state.
        assertFalse(demo.result().isCompleteAndValid());
    }

    @Test
    void unscheduledNoFaculty_honestNoFeasibleInsert() {
        ConflictDemoScenarios.DemoScenario demo = ConflictDemoScenarios.byId("UNSCHEDULED_NO_FACULTY");
        List<ConflictDiagnosis> diagnoses = ConflictDiagnoser.diagnose(demo.result());
        ConflictDiagnosis focus = diagnoses.stream()
                .filter(d -> d.category() == ConflictDiagnosis.ConflictCategory.UNSCHEDULED_SESSION)
                .findFirst()
                .orElseThrow();
        List<RepairRecommendation> recs = RankedRepairEngine.recommend(
                demo.problem(),
                demo.result(),
                focus,
                SchedulingConfiguration.defaults(),
                RepairSearchBudget.defaults());
        assertTrue(recs.isEmpty(), "No faculty qualifications ⇒ honest empty repair set");
    }

    @Test
    void diagnosisPresentation_omitsNullEvidence() {
        ConflictDemoScenarios.DemoScenario demo = ConflictDemoScenarios.byId("REPAIRABLE_ROOM_CLASH");
        ConflictDiagnosis d = ConflictDiagnoser.diagnose(demo.result()).getFirst();
        String text = DiagnosisPresentation.detailText(d, demo.problem(), demo.result(), false);
        assertFalse(text.contains("=null"));
        assertTrue(text.contains(d.summary()) || text.contains("Room"));
    }
}
