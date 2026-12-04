package com.smartslot.ui.scheduling;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SavedTimetablePresentationTest {

    @Test
    void algorithmLabel_mapsStoredCodes() {
        assertEquals("Greedy", SavedTimetablePresentation.algorithmLabel("GREEDY"));
        assertEquals("Backtracking", SavedTimetablePresentation.algorithmLabel("backtracking"));
        assertEquals("—", SavedTimetablePresentation.algorithmLabel(null));
        assertEquals("CUSTOM", SavedTimetablePresentation.algorithmLabel("CUSTOM"));
    }

    @Test
    void formatCreated_isProfessionalAndTooltipKeepsFullValue() {
        LocalDateTime at = LocalDateTime.of(2026, 12, 1, 14, 5, 33);
        assertEquals("2026-12-01 14:05", SavedTimetablePresentation.formatCreated(at));
        assertEquals("—", SavedTimetablePresentation.formatCreated(null));
        String tip = SavedTimetablePresentation.createdTooltip(at);
        assertTrue(tip.contains("2026-12-01T14:05:33"));
        assertNull(SavedTimetablePresentation.createdTooltip(null));
    }
}
