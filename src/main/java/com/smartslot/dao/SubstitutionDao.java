package com.smartslot.dao;
import com.smartslot.model.Substitution; import java.sql.Connection; import java.time.LocalDate; import java.util.*;
public interface SubstitutionDao {
 List<Substitution> findByDate(Connection c,LocalDate date);
 List<Substitution> findByTimetableEntryId(Connection c,long timetableEntryId);
 long insert(Connection c,Substitution substitution); int update(Connection c,Substitution substitution);
}
