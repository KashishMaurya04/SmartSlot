package com.smartslot.service.support;

import com.smartslot.model.enums.TimetableStatus;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class TimetableLabelFormatterTest {

    @Test
    void doesNotDuplicateEmbeddedVersion() {
        String label = TimetableLabelFormatter.format("Draft v3", 3, TimetableStatus.DRAFT, 212L);
        assertEquals("Draft v3 · DRAFT · ID 212", label);
        assertFalse(label.contains("v3 v3"));
    }

    @Test
    void appendsVersionWhenMissing() {
        String label = TimetableLabelFormatter.format("Morning plan", 2, TimetableStatus.DRAFT, 99L);
        assertEquals("Morning plan v2 · DRAFT · ID 99", label);
    }

    @Test
    void versionTokenBoundaryAware() {
        assertTrue(TimetableLabelFormatter.containsVersionToken("Draft v3", "v3"));
        assertFalse(TimetableLabelFormatter.containsVersionToken("Draftv3", "v3"));
    }
}
