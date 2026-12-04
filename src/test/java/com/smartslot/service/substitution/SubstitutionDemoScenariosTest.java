package com.smartslot.service.substitution;

import com.smartslot.service.leave.AffectedSession;
import com.smartslot.service.leave.LeaveImpactReport;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SubstitutionDemoScenariosTest {

    @Test
    void positiveEligible_hasAffectedSessions_rankedEligible_andRejections() {
        SubstitutionDemoScenarios.DemoScenario demo = SubstitutionDemoScenarios.byId("POS_ELIGIBLE");
        LeaveImpactReport impact = demo.analyze();
        assertFalse(impact.affectedSessions().isEmpty());
        AffectedSession session = impact.affectedSessions().getFirst();
        assertEquals(2, session.entries().size(), "multi-period lab");

        SubstituteSearchResult result = demo.findSubstitutes(session);
        assertFalse(result.eligible().isEmpty());
        assertEquals("DEMO-ELIG", result.eligible().getFirst().facultyCode());
        assertTrue(result.rejected().stream().anyMatch(r -> r.reason().toLowerCase().contains("qualified")));
        assertTrue(result.rejected().stream().anyMatch(r -> r.reason().toLowerCase().contains("clash")));
        assertTrue(demo.description().contains(SubstitutionDemoScenarios.BANNER));
    }

    @Test
    void affectedNoEligible_hasSession_butEmptyEligible() {
        SubstitutionDemoScenarios.DemoScenario demo = SubstitutionDemoScenarios.byId("AFFECTED_NO_ELIGIBLE");
        LeaveImpactReport impact = demo.analyze();
        assertEquals(1, impact.affectedSessions().size());
        SubstituteSearchResult result = demo.findSubstitutes(impact.affectedSessions().getFirst());
        assertTrue(result.eligible().isEmpty());
        assertFalse(result.rejected().isEmpty());
    }

    @Test
    void zeroImpact_hasNoAffectedSessions() {
        SubstitutionDemoScenarios.DemoScenario demo = SubstitutionDemoScenarios.byId("ZERO_IMPACT");
        assertTrue(demo.analyze().affectedSessions().isEmpty());
    }

    @Test
    void explainability_distinguishesEmptyEligible() {
        String empty = SubstitutionExplainability.eligibleBlock(java.util.List.of());
        assertTrue(empty.toLowerCase().contains("no eligible"));
        assertTrue(empty.toLowerCase().contains("not a claim of global infeasibility"));
    }

    @Test
    void positiveScenario_isIsolatedFromPersistenceContract() {
        for (SubstitutionDemoScenarios.DemoScenario s : SubstitutionDemoScenarios.all()) {
            assertTrue(s.leave().getId() >= 9000L, "demo leave ids must be synthetic");
            assertTrue(s.timetableEntries().stream().allMatch(e -> e.getTimetableId() != null && e.getTimetableId() < 0));
        }
    }
}
