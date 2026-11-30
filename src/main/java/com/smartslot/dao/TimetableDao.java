package com.smartslot.dao;
import com.smartslot.model.Timetable; import java.sql.Connection; import java.util.*;
public interface TimetableDao {
 Optional<Timetable> findById(Connection c,long id);
 List<Timetable> findByTermId(Connection c,long academicTermId);
 Optional<Timetable> findActiveByTermId(Connection c,long academicTermId);
 long insert(Connection c,Timetable timetable); int update(Connection c,Timetable timetable);
}
