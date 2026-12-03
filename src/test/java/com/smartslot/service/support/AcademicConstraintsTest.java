package com.smartslot.service.support;

import com.smartslot.exception.ValidationException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

class AcademicConstraintsTest {

    @Test
    void normalizeCode_uppercases() {
        assertEquals("CSE", AcademicConstraints.normalizeCode(" cse ", "Code"));
    }

    @Test
    void optionalPositive_nullMeansUnlimited() {
        assertNull(AcademicConstraints.optionalPositive(null, "Max"));
    }

    @Test
    void optionalPositive_rejectsZero() {
        assertThrows(ValidationException.class, () -> AcademicConstraints.optionalPositive(0, "Max"));
    }

    @Test
    void semesterRange_enforced() {
        assertThrows(ValidationException.class, () -> AcademicConstraints.requireRange(0, 1, 10, "Semester"));
        assertThrows(ValidationException.class, () -> AcademicConstraints.requireRange(11, 1, 10, "Semester"));
        assertEquals(5, AcademicConstraints.requireRange(5, 1, 10, "Semester"));
    }

    @Test
    void email_optionalButValidated() {
        assertNull(AcademicConstraints.optionalEmail(" "));
        assertEquals("a@b.co", AcademicConstraints.optionalEmail("a@b.co"));
        assertThrows(ValidationException.class, () -> AcademicConstraints.optionalEmail("not-an-email"));
    }
}
