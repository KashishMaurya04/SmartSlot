package com.smartslot.scheduler.repair;

import com.smartslot.scheduler.algorithm.GreedyScheduler;
import com.smartslot.scheduler.model.ScheduledAssignment;
import com.smartslot.scheduler.model.SchedulingConfiguration;
import com.smartslot.scheduler.model.SchedulingProblem;
import com.smartslot.scheduler.model.SchedulingResult;
import com.smartslot.scheduler.support.MiniSchedulingFixture;

import java.util.ArrayList;
import java.util.List;

/**
 * In-memory demonstration scenarios — never persisted.
 * Banner: DEMONSTRATION SIMULATION — NOT SAVED TO DATABASE
 */
public final class ConflictDemoScenarios {

    public static final String BANNER = "DEMONSTRATION SIMULATION — NOT SAVED TO DATABASE";

    private ConflictDemoScenarios() {
    }

    public record DemoScenario(String id, String title, String description, SchedulingResult result, SchedulingProblem problem) {
    }

    public static List<DemoScenario> all() {
        List<DemoScenario> out = new ArrayList<>();
        out.add(repairableRoomClash());
        out.add(facultyClashMultiViolation());
        out.add(unscheduledNoFaculty());
        out.add(completeValidBaseline());
        return List.copyOf(out);
    }

    public static DemoScenario byId(String id) {
        for (DemoScenario s : all()) {
            if (s.id().equals(id)) {
                return s;
            }
        }
        return null;
    }

    /**
     * Isolated room double-booking with a second compatible room available.
     * Expected: RankedRepairEngine finds REASSIGN_ROOM (or relocate) for the injected session.
     */
    private static DemoScenario repairableRoomClash() {
        SchedulingProblem problem = MiniSchedulingFixture.feasibleTwoBatchTwoRoomProblem();
        SchedulingResult valid = new GreedyScheduler().solve(problem, SchedulingConfiguration.defaults());
        if (valid.assignments().size() < 2 || problem.roomsById().size() < 2) {
            return new DemoScenario(
                    "REPAIRABLE_ROOM_CLASH",
                    "Repairable room clash",
                    BANNER + " — fixture could not build a two-room clash.",
                    valid,
                    problem);
        }
        ScheduledAssignment a0 = valid.assignments().get(0);
        ScheduledAssignment a1 = valid.assignments().get(1);
        // Keep a1 faculty and time; force shared room with a0 only when times already overlap,
        // otherwise move a1 onto a0's slots (different batches ⇒ room clash without batch clash).
        boolean alreadySameSlots = sameSlots(a0.slots(), a1.slots());
        ScheduledAssignment clashing = new ScheduledAssignment(
                a1.occurrence(),
                a1.facultyId(),
                a0.roomId(),
                alreadySameSlots ? a1.slots() : a0.slots(),
                a1.sessionGroupId());
        SchedulingResult broken = ScheduleRebuild.toResult(
                problem, List.of(a0, clashing), SchedulingConfiguration.defaults(), "DEMO_ROOM", 0L);
        return new DemoScenario(
                "REPAIRABLE_ROOM_CLASH",
                "Repairable room double-booking",
                BANNER + " — isolated room clash across two batches; an alternate classroom exists. "
                        + "Use Find ranked repairs on the room conflict for the injected session.",
                broken,
                problem);
    }

    private static boolean sameSlots(
            java.util.List<com.smartslot.model.TimeSlot> a,
            java.util.List<com.smartslot.model.TimeSlot> b) {
        if (a.size() != b.size()) {
            return false;
        }
        for (int i = 0; i < a.size(); i++) {
            if (a.get(i).getId() != b.get(i).getId()) {
                return false;
            }
        }
        return true;
    }

    /**
     * Multi-violation faculty injection (faculty + often batch/room/mandatory faculty).
     * May still be repairable via relocation with correct mandatory faculty once session identity is present.
     */
    private static DemoScenario facultyClashMultiViolation() {
        SchedulingProblem problem = MiniSchedulingFixture.feasibleTwoSessionProblem();
        SchedulingResult valid = new GreedyScheduler().solve(problem, SchedulingConfiguration.defaults());
        if (valid.assignments().size() < 2) {
            return new DemoScenario(
                    "FACULTY_CLASH",
                    "Faculty clash (multi-violation)",
                    BANNER + " — insufficient assignments to inject clash.",
                    valid,
                    problem);
        }
        ScheduledAssignment a0 = valid.assignments().get(0);
        ScheduledAssignment a1 = valid.assignments().get(1);
        ScheduledAssignment clashing = new ScheduledAssignment(
                a1.occurrence(),
                a0.facultyId(),
                a1.roomId(),
                a0.slots(),
                a1.sessionGroupId());
        SchedulingResult result = ScheduleRebuild.toResult(
                problem, List.of(a0, clashing), SchedulingConfiguration.defaults(), "DEMO_CLASH", 0L);
        return new DemoScenario(
                "FACULTY_CLASH",
                "Faculty double-booking (multi-violation)",
                BANNER + " — injected faculty/time overlap. Often produces multiple hard violations "
                        + "(faculty, batch, room, mandatory faculty). Prefer the room-clash scenario "
                        + "to demonstrate a single isolated repairable conflict.",
                result,
                problem);
    }

    private static DemoScenario unscheduledNoFaculty() {
        SchedulingProblem problem = MiniSchedulingFixture.infeasibleNoFaculty();
        SchedulingResult result = new GreedyScheduler().solve(problem, SchedulingConfiguration.defaults());
        return new DemoScenario(
                "UNSCHEDULED_NO_FACULTY",
                "Unscheduled sessions (no feasible faculty)",
                BANNER + " — honest no-feasible-repair control: qualifications removed.",
                result,
                problem);
    }

    private static DemoScenario completeValidBaseline() {
        SchedulingProblem problem = MiniSchedulingFixture.feasibleTwoSessionProblem();
        SchedulingResult result = new GreedyScheduler().solve(problem, SchedulingConfiguration.defaults());
        return new DemoScenario(
                "COMPLETE_VALID",
                "Complete valid schedule (control)",
                BANNER + " — control case with zero hard conflicts.",
                result,
                problem);
    }
}
