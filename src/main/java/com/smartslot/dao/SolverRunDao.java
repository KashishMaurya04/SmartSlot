package com.smartslot.dao;
import com.smartslot.model.SolverRun; import java.sql.Connection; import java.util.*;
public interface SolverRunDao {
 Optional<SolverRun> findById(Connection c,long id);
 List<SolverRun> findByTermId(Connection c,long academicTermId);
 long insert(Connection c,SolverRun run); int update(Connection c,SolverRun run);
}
