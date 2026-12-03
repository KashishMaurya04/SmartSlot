package com.smartslot.ui.management;

import com.smartslot.app.AcademicServices;
import com.smartslot.ui.shell.MainShellFrame;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.swing.JPanel;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.Supplier;

/** Builds Phase 4 academic management workspace panels. */
public final class AcademicModuleFactory {

    private static final Logger log = LoggerFactory.getLogger(AcademicModuleFactory.class);

    private AcademicModuleFactory() {
    }

    public static Map<String, JPanel> createAll(AcademicServices services, Runnable onDataChanged) {
        Objects.requireNonNull(services, "services");
        Runnable notify = onDataChanged == null ? () -> {} : onDataChanged;
        Map<String, JPanel> modules = new LinkedHashMap<>();
        put(modules, MainShellFrame.MODULE_TERMS,
                () -> new AcademicTermManagementPanel(services, notify));
        put(modules, MainShellFrame.MODULE_DEPARTMENTS,
                () -> new DepartmentManagementPanel(services, notify));
        put(modules, MainShellFrame.MODULE_FACULTY,
                () -> new FacultyManagementPanel(services, notify));
        put(modules, MainShellFrame.MODULE_SUBJECTS,
                () -> new SubjectManagementPanel(services, notify));
        put(modules, MainShellFrame.MODULE_BATCHES,
                () -> new BatchManagementPanel(services, notify));
        put(modules, MainShellFrame.MODULE_ROOMS,
                () -> new RoomManagementPanel(services, notify));
        put(modules, MainShellFrame.MODULE_TIMESLOTS,
                () -> new TimeSlotManagementPanel(services, notify));
        put(modules, MainShellFrame.MODULE_QUALIFICATIONS,
                () -> new QualificationManagementPanel(services, notify));
        put(modules, MainShellFrame.MODULE_AVAILABILITY,
                () -> new AvailabilityManagementPanel(services, notify));
        put(modules, MainShellFrame.MODULE_TEACHING_REQ,
                () -> new TeachingRequirementManagementPanel(services, notify));
        return modules;
    }

    private static void put(Map<String, JPanel> modules, String key, Supplier<JPanel> factory) {
        try {
            modules.put(key, factory.get());
        } catch (RuntimeException ex) {
            log.error("Workspace module construction failed module={}", key, ex);
            throw new IllegalStateException(
                    "Failed to initialize workspace module '" + key + "': "
                            + (ex.getMessage() == null ? ex.getClass().getSimpleName() : ex.getMessage()),
                    ex);
        }
    }
}
