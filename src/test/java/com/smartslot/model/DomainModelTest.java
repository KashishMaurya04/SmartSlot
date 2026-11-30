package com.smartslot.model;

import com.smartslot.dto.SchedulingSnapshot;
import com.smartslot.model.enums.LeaveStatus;
import com.smartslot.model.enums.RoomType;
import com.smartslot.model.enums.TermStatus;
import com.smartslot.model.enums.UserRole;
import com.smartslot.model.enums.UserStatus;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DomainModelTest {

    @Test
    void enums_mapDatabaseValues() {
        assertEquals(TermStatus.ACTIVE, TermStatus.fromDatabase("ACTIVE"));
        assertEquals(RoomType.LABORATORY, RoomType.fromDatabase("LABORATORY"));
        assertEquals(LeaveStatus.APPROVED, LeaveStatus.fromDatabase("APPROVED"));
        assertThrows(IllegalArgumentException.class, () -> TermStatus.fromDatabase(null));
        assertThrows(IllegalArgumentException.class, () -> TermStatus.fromDatabase(" "));
    }

    @Test
    void userAccount_toStringOmitsPasswordHash() {
        UserAccount user = new UserAccount();
        user.setId(1L);
        user.setUsername("admin");
        user.setPasswordHash("pbkdf2$secret-hash-value");
        user.setRole(UserRole.ADMIN);
        user.setStatus(UserStatus.ACTIVE);

        String text = user.toString();
        assertTrue(text.contains("admin"));
        assertFalse(text.contains("pbkdf2"));
        assertFalse(text.contains("secret-hash-value"));
        assertFalse(text.toLowerCase().contains("password"));
    }

    @Test
    void schedulingSnapshot_isImmutableCopy() {
        AcademicTerm term = new AcademicTerm();
        term.setId(9L);
        List<Batch> batches = new ArrayList<>();
        batches.add(new Batch());

        SchedulingSnapshot snapshot = new SchedulingSnapshot(
                term,
                batches,
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                List.of(),
                List.of());

        batches.clear();
        assertEquals(1, snapshot.getActiveBatches().size());
        assertThrows(UnsupportedOperationException.class, () -> snapshot.getActiveBatches().add(new Batch()));
    }
}
