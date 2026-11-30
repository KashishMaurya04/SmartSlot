package com.smartslot.dto;

import com.smartslot.model.AcademicTerm;
import com.smartslot.model.Batch;
import com.smartslot.model.Faculty;
import com.smartslot.model.FacultyAvailability;
import com.smartslot.model.FacultySubject;
import com.smartslot.model.Room;
import com.smartslot.model.Subject;
import com.smartslot.model.TeachingRequirement;
import com.smartslot.model.TimeSlot;

import java.util.List;
import java.util.Objects;

/**
 * Immutable academic-term input bundle for future scheduling algorithms.
 * Loaded through one transactional connection for read consistency.
 */
public final class SchedulingSnapshot {

    private final AcademicTerm academicTerm;
    private final List<Batch> activeBatches;
    private final List<Subject> activeSubjects;
    private final List<Faculty> activeFaculty;
    private final List<FacultySubject> qualifications;
    private final List<Room> activeRooms;
    private final List<TimeSlot> orderedTeachingSlots;
    private final List<FacultyAvailability> availability;
    private final List<TeachingRequirement> activeRequirements;

    public SchedulingSnapshot(
            AcademicTerm academicTerm,
            List<Batch> activeBatches,
            List<Subject> activeSubjects,
            List<Faculty> activeFaculty,
            List<FacultySubject> qualifications,
            List<Room> activeRooms,
            List<TimeSlot> orderedTeachingSlots,
            List<FacultyAvailability> availability,
            List<TeachingRequirement> activeRequirements) {
        this.academicTerm = Objects.requireNonNull(academicTerm, "academicTerm");
        this.activeBatches = List.copyOf(activeBatches);
        this.activeSubjects = List.copyOf(activeSubjects);
        this.activeFaculty = List.copyOf(activeFaculty);
        this.qualifications = List.copyOf(qualifications);
        this.activeRooms = List.copyOf(activeRooms);
        this.orderedTeachingSlots = List.copyOf(orderedTeachingSlots);
        this.availability = List.copyOf(availability);
        this.activeRequirements = List.copyOf(activeRequirements);
    }

    public AcademicTerm getAcademicTerm() { return academicTerm; }
    public List<Batch> getActiveBatches() { return activeBatches; }
    public List<Subject> getActiveSubjects() { return activeSubjects; }
    public List<Faculty> getActiveFaculty() { return activeFaculty; }
    public List<FacultySubject> getQualifications() { return qualifications; }
    public List<Room> getActiveRooms() { return activeRooms; }
    public List<TimeSlot> getOrderedTeachingSlots() { return orderedTeachingSlots; }
    public List<FacultyAvailability> getAvailability() { return availability; }
    public List<TeachingRequirement> getActiveRequirements() { return activeRequirements; }
}
