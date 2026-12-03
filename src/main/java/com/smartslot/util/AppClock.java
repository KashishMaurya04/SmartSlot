package com.smartslot.util;

import java.time.LocalDate;

/** Injectable calendar clock for ended-term and date-dependent rules. */
@FunctionalInterface
public interface AppClock {

    LocalDate today();

    static AppClock system() {
        return LocalDate::now;
    }
}
