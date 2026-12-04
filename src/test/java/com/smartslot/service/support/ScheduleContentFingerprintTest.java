package com.smartslot.service.support;

import com.smartslot.model.TimetableEntry;
import com.smartslot.scheduler.algorithm.GreedyScheduler;
import com.smartslot.scheduler.model.ScheduledAssignment;
import com.smartslot.scheduler.model.SchedulingConfiguration;
import com.smartslot.scheduler.model.SchedulingProblem;
import com.smartslot.scheduler.model.SchedulingResult;
import com.smartslot.scheduler.support.MiniSchedulingFixture;
import com.smartslot.model.TimeSlot;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class ScheduleContentFingerprintTest {

    @Test
    void assignmentAndEntryFingerprints_matchIgnoringSessionGroupIds() {
        SchedulingProblem problem = MiniSchedulingFixture.feasibleTwoSessionProblem();
        SchedulingResult result = new GreedyScheduler().solve(problem, SchedulingConfiguration.defaults());
        String fromAssignments = ScheduleContentFingerprint.fromAssignments(result.assignments());

        List<TimetableEntry> entries = new ArrayList<>();
        for (ScheduledAssignment a : result.assignments()) {
            int offset = 0;
            String group = UUID.randomUUID().toString();
            for (TimeSlot slot : a.slots()) {
                TimetableEntry e = new TimetableEntry();
                e.setId((long) (entries.size() + 1));
                e.setTeachingRequirementId(a.occurrence().requirementId());
                e.setBatchId(a.occurrence().batchId());
                e.setSubjectId(a.occurrence().subjectId());
                e.setFacultyId(a.facultyId());
                e.setRoomId(a.roomId());
                e.setTimeSlotId(slot.getId());
                e.setSessionGroupId(group);
                e.setPeriodOffset(offset++);
                entries.add(e);
            }
        }
        assertEquals(fromAssignments, ScheduleContentFingerprint.fromEntries(entries));
    }

    @Test
    void differentAllocations_produceDifferentFingerprints() {
        SchedulingProblem problem = MiniSchedulingFixture.feasibleTwoSessionProblem();
        SchedulingResult result = new GreedyScheduler().solve(problem, SchedulingConfiguration.defaults());
        String original = ScheduleContentFingerprint.fromAssignments(result.assignments());
        List<TimetableEntry> mutated = new ArrayList<>();
        for (ScheduledAssignment a : result.assignments()) {
            int offset = 0;
            for (TimeSlot slot : a.slots()) {
                TimetableEntry e = new TimetableEntry();
                e.setTeachingRequirementId(a.occurrence().requirementId());
                e.setBatchId(a.occurrence().batchId());
                e.setSubjectId(a.occurrence().subjectId());
                e.setFacultyId(a.facultyId() + 99);
                e.setRoomId(a.roomId());
                e.setTimeSlotId(slot.getId());
                e.setPeriodOffset(offset++);
                mutated.add(e);
            }
        }
        assertNotEquals(original, ScheduleContentFingerprint.fromEntries(mutated));
    }
}
