package com.smartslot.dao.jdbc;
import com.smartslot.dao.FacultySubjectDao; import com.smartslot.dao.support.JdbcSupport; import com.smartslot.model.FacultySubject;
import java.sql.*; import java.util.*;
public final class JdbcFacultySubjectDao implements FacultySubjectDao {
 private static final String COLS="faculty_id, subject_id, created_at";
 public List<FacultySubject> findBySubjectId(Connection c,long subjectId){return JdbcSupport.queryList(c,"SELECT "+COLS+" FROM faculty_subjects WHERE subject_id=? ORDER BY faculty_id",ps->ps.setLong(1,subjectId),JdbcFacultySubjectDao::map);}
 public List<FacultySubject> findByFacultyId(Connection c,long facultyId){return JdbcSupport.queryList(c,"SELECT "+COLS+" FROM faculty_subjects WHERE faculty_id=? ORDER BY subject_id",ps->ps.setLong(1,facultyId),JdbcFacultySubjectDao::map);}
 public List<FacultySubject> findAll(Connection c){return JdbcSupport.queryList(c,"SELECT "+COLS+" FROM faculty_subjects ORDER BY faculty_id, subject_id",null,JdbcFacultySubjectDao::map);}
 public int insert(Connection c,long facultyId,long subjectId){return JdbcSupport.update(c,"INSERT INTO faculty_subjects (faculty_id, subject_id) VALUES (?,?)",ps->{ps.setLong(1,facultyId);ps.setLong(2,subjectId);});}
 public int delete(Connection c,long facultyId,long subjectId){return JdbcSupport.update(c,"DELETE FROM faculty_subjects WHERE faculty_id=? AND subject_id=?",ps->{ps.setLong(1,facultyId);ps.setLong(2,subjectId);});}
 private static FacultySubject map(ResultSet rs) throws SQLException {FacultySubject m=new FacultySubject();m.setFacultyId(rs.getLong("faculty_id"));m.setSubjectId(rs.getLong("subject_id"));m.setCreatedAt(JdbcSupport.getLocalDateTime(rs,"created_at"));return m;}
}
