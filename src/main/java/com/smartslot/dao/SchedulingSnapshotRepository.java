package com.smartslot.dao;

import com.smartslot.dto.SchedulingSnapshot;

import java.sql.Connection;

/**
 * Loads a consistent academic-term scheduling input set.
 * Missing faculty availability rows remain absent; consumers must treat missing as unavailable.
 */
public interface SchedulingSnapshotRepository {

    SchedulingSnapshot loadForTerm(Connection connection, long academicTermId);
}
