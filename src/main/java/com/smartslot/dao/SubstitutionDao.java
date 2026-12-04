package com.smartslot.dao;
import com.smartslot.model.Substitution;

import java.sql.Connection;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
public interface SubstitutionDao {
 Optional<Substitution> findById(Connection c, long id);
 List<Substitution> findByDate(Connection c,LocalDate date);
 List<Substitution> findEffectiveByDate(Connection c, LocalDate date);
 List<Substitution> findByLeaveId(Connection c, long facultyLeaveId);
 List<Substitution> findByTimetableEntryId(Connection c,long timetableEntryId);
 long insert(Connection c,Substitution substitution); int update(Connection c,Substitution substitution);
}
