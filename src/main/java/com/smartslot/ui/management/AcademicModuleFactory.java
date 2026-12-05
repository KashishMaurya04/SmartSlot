package com.smartslot.ui.management;

import com.smartslot.app.AcademicServices;
import com.smartslot.service.TimetableSchedulingService;
import com.smartslot.service.report.ReportingService;
import com.smartslot.ui.reports.ReportsPanel;
import com.smartslot.ui.scheduling.ConflictAnalysisPanel;
import com.smartslot.ui.scheduling.TimetableGenerationPanel;
import com.smartslot.ui.shell.MainShellFrame;
import com.smartslot.util.AppClock;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.swing.JPanel;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Supplier;

/** Builds Phase 4 academic management and Phase 5 scheduling workspace panels. */
public final class AcademicModuleFactory {

    private static final Logger log = LoggerFactory.getLogger(AcademicModuleFactory.class);

    private AcademicModuleFactory() {
    }

    public static Map<String, JPanel> createAll(AcademicServices services, Runnable onDataChanged) {
        return createAll(services, null, null, AppClock.system(), onDataChanged);
    }

    public static Map<String, JPanel> createAll(
            AcademicServices services,
            TimetableSchedulingService schedulingService,
            Runnable onDataChanged) {
        return createAll(services, schedulingService, null, AppClock.system(), onDataChanged);
    }

    public static Map<String, JPanel> createAll(
            AcademicServices services,
            TimetableSchedulingService schedulingService,
            AppClock clock,
            Runnable onDataChanged) {
        return createAll(services, schedulingService, null, clock, onDataChanged);
    }

    public static Map<String, JPanel> createAll(
            AcademicServices services,
            TimetableSchedulingService schedulingService,
            ReportingService reportingService,
            AppClock clock,
            Runnable onDataChanged) {
        Objects.requireNonNull(services, "services");
        AppClock effectiveClock = clock == null ? AppClock.system() : clock;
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
        AtomicReference<SubstitutionManagementPanel> substitutions = new AtomicReference<>();
        put(modules, MainShellFrame.MODULE_LEAVES,
                () -> new FacultyLeaveManagementPanel(services, () -> {
                    notify.run();
                    SubstitutionManagementPanel panel = substitutions.get();
                    if (panel != null) {
                        panel.reloadData();
                    }
                }));
        put(modules, MainShellFrame.MODULE_SUBSTITUTIONS, () -> {
            SubstitutionManagementPanel panel = new SubstitutionManagementPanel(services);
            substitutions.set(panel);
            return panel;
        });
        if (schedulingService != null) {
            AtomicReference<TimetableGenerationPanel> generation = new AtomicReference<>();
            put(modules, MainShellFrame.MODULE_TIMETABLES, () -> {
                TimetableGenerationPanel panel =
                        new TimetableGenerationPanel(services, schedulingService, effectiveClock);
                generation.set(panel);
                return panel;
            });
            put(modules, MainShellFrame.MODULE_CONFLICTS, () -> new ConflictAnalysisPanel(
                    () -> {
                        TimetableGenerationPanel panel = generation.get();
                        return panel == null ? null : panel.lastResult();
                    },
                    () -> {
                        TimetableGenerationPanel panel = generation.get();
                        return panel == null ? null : panel.lastProblem();
                    },
                    services.sessionManager()));
        }
        if (reportingService != null && schedulingService != null) {
            put(modules, MainShellFrame.MODULE_REPORTS,
                    () -> new ReportsPanel(services, schedulingService, reportingService));
        }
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
