package com.smartslot.dao;
import com.smartslot.model.FacultyAvailability; import java.sql.Connection; import java.util.*;
public interface FacultyAvailabilityDao {
 List<FacultyAvailability> findByTermId(Connection c,long academicTermId);
 List<FacultyAvailability> findByTermAndFaculty(Connection c,long academicTermId,long facultyId);
 List<FacultyAvailability> findAvailableByTermAndFaculty(Connection c,long academicTermId,long facultyId);
 List<FacultyAvailability> findUnavailableByTermAndFaculty(Connection c,long academicTermId,long facultyId);
 long insert(Connection c,FacultyAvailability availability);
 int updateAvailabilityFlag(Connection c,long id,boolean available);
}
