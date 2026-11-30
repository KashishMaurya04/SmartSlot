package com.smartslot.dao;
import com.smartslot.model.TimetableEntry; import java.sql.Connection; import java.util.*;
public interface TimetableEntryDao {
 List<TimetableEntry> findByTimetableId(Connection c,long timetableId);
 List<TimetableEntry> findByTimetableAndFaculty(Connection c,long timetableId,long facultyId);
 List<TimetableEntry> findByTimetableAndRoom(Connection c,long timetableId,long roomId);
 List<TimetableEntry> findByTimetableAndBatch(Connection c,long timetableId,long batchId);
 long insert(Connection c,TimetableEntry entry);
 int insertAll(Connection c,List<TimetableEntry> entries);
}
