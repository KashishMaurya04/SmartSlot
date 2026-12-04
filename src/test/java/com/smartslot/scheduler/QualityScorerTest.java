package com.smartslot.scheduler;

import com.smartslot.scheduler.algorithm.GreedyScheduler;
import com.smartslot.scheduler.model.QualityScore;
import com.smartslot.scheduler.model.SchedulingConfiguration;
import com.smartslot.scheduler.model.SchedulingProblem;
import com.smartslot.scheduler.model.SchedulingResult;
import com.smartslot.scheduler.scoring.QualityScorer;
import com.smartslot.scheduler.support.MiniSchedulingFixture;
import com.smartslot.scheduler.validation.IndependentScheduleValidator;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class QualityScorerTest {

    @Test
    void completeSchedule_hasFinalNumericScore() {
        SchedulingProblem problem = MiniSchedulingFixture.feasibleTwoSessionProblem();
        SchedulingResult result = new GreedyScheduler().solve(problem, SchedulingConfiguration.defaults());
        QualityScore score = result.qualityScore();
        assertEquals(QualityScore.QualityKind.FINAL, score.kind());
        assertTrue(score.isNumeric());
        assertTrue(score.total() >= 0.0 && score.total() <= 100.0);
        assertFalse(score.displayText().contains("N/A"));
    }

    @Test
    void emptyAssignments_areNotApplicableNotPerfect() {
        SchedulingProblem problem = MiniSchedulingFixture.feasibleTwoSessionProblem();
        QualityScore score = QualityScorer.score(
                problem, List.of(), SchedulingConfiguration.QualityWeights.defaults());
        assertEquals(QualityScore.QualityKind.NOT_APPLICABLE, score.kind());
        assertNull(score.total());
        assertEquals("N/A — No scheduled sessions", score.displayText());
    }

    @Test
    void noFacultyResult_presentsNaNotOneHundred() {
        SchedulingProblem problem = MiniSchedulingFixture.infeasibleNoFaculty();
        SchedulingResult result = new GreedyScheduler().solve(problem, SchedulingConfiguration.defaults());
        assertTrue(result.assignments().isEmpty());
        assertEquals(QualityScore.QualityKind.NOT_APPLICABLE, result.qualityScore().kind());
        assertNull(result.metrics().qualityScore());
        assertFalse(result.qualityScore().displayText().contains("100"));
    }

    @Test
    void partialValid_isProvisional() {
        SchedulingProblem problem = MiniSchedulingFixture.feasibleTwoSessionProblem();
        var only = IndependentScheduleValidator.validate(problem, List.of());
        // Build one valid assignment via greedy then drop second by scoring one assignment
        SchedulingResult full = new GreedyScheduler().solve(problem, SchedulingConfiguration.defaults());
        var partialAssignments = List.of(full.assignments().getFirst());
        var report = IndependentScheduleValidator.validate(problem, partialAssignments);
        QualityScore score = QualityScorer.score(
                problem, partialAssignments, SchedulingConfiguration.QualityWeights.defaults(), report);
        assertEquals(QualityScore.QualityKind.PROVISIONAL, score.kind());
        assertTrue(score.displayText().contains("provisional"));
        assertTrue(only.missingOccurrences() > 0 || report.missingOccurrences() > 0);
    }

    @Test
    void invalidAssignments_areMarkedInvalid() {
        SchedulingProblem problem = MiniSchedulingFixture.feasibleTwoSessionProblem();
        SchedulingResult full = new GreedyScheduler().solve(problem, SchedulingConfiguration.defaults());
        var dup = List.of(full.assignments().getFirst(), full.assignments().getFirst());
        var report = IndependentScheduleValidator.validate(problem, dup);
        QualityScore score = QualityScorer.score(
                problem, dup, SchedulingConfiguration.QualityWeights.defaults(), report);
        assertEquals(QualityScore.QualityKind.INVALID, score.kind());
        assertNull(score.total());
        assertTrue(score.displayText().toLowerCase().contains("invalid"));
    }

    @Test
    void invalidWeights_rejected() {
        assertThrows(IllegalArgumentException.class,
                () -> new SchedulingConfiguration.QualityWeights(10, 10, 10, 10, 10, 10));
    }
}
