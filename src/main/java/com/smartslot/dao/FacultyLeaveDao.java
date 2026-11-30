package com.smartslot.dao;
import com.smartslot.model.FacultyLeave; import java.sql.Connection; import java.time.LocalDate; import java.util.*;
public interface FacultyLeaveDao {
 Optional<FacultyLeave> findById(Connection c,long id);
 List<FacultyLeave> findAll(Connection c);
 List<FacultyLeave> findByFacultyId(Connection c,long facultyId);
 List<FacultyLeave> findApprovedOverlapping(Connection c,long facultyId,LocalDate from,LocalDate to);
 long insert(Connection c,FacultyLeave leave); int update(Connection c,FacultyLeave leave);
}
