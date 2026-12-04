package com.smartslot.service;

import com.smartslot.dto.SchedulingSnapshot;
import com.smartslot.scheduler.support.MiniSchedulingFixture;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;

class TimetableSchedulingFingerprintTest {

    @Test
    void fingerprint_isStableForIdenticalSnapshot() {
        SchedulingSnapshot a = MiniSchedulingFixture.snapshotForFingerprint();
        SchedulingSnapshot b = MiniSchedulingFixture.snapshotForFingerprint();
        assertEquals(TimetableSchedulingService.fingerprint(a), TimetableSchedulingService.fingerprint(b));
    }

    @Test
    void fingerprint_changesWhenRequirementCountChanges() {
        SchedulingSnapshot base = MiniSchedulingFixture.snapshotForFingerprint();
        SchedulingSnapshot altered = MiniSchedulingFixture.snapshotWithFewerRequirements();
        assertNotEquals(
                TimetableSchedulingService.fingerprint(base),
                TimetableSchedulingService.fingerprint(altered));
    }
}
