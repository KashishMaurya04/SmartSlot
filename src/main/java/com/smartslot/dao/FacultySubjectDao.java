package com.smartslot.dao;
import com.smartslot.model.FacultySubject; import java.sql.Connection; import java.util.*;
public interface FacultySubjectDao {
 List<FacultySubject> findBySubjectId(Connection c,long subjectId); List<FacultySubject> findByFacultyId(Connection c,long facultyId); List<FacultySubject> findAll(Connection c);
 int insert(Connection c,long facultyId,long subjectId); int delete(Connection c,long facultyId,long subjectId);
}
