package com.smartslot.dao.jdbc;
import com.smartslot.dao.SubjectDao; import com.smartslot.dao.support.JdbcSupport; import com.smartslot.model.Subject; import com.smartslot.model.enums.SubjectClassification;
import java.sql.*; import java.util.*;
public final class JdbcSubjectDao implements SubjectDao {
 private static final String COLS="id, department_id, code, name, classification, active, created_at, updated_at";
 public Optional<Subject> findById(Connection c,long id){return JdbcSupport.queryOptional(c,"SELECT "+COLS+" FROM subjects WHERE id=?",ps->ps.setLong(1,id),JdbcSubjectDao::map);}
 public List<Subject> findAll(Connection c){return JdbcSupport.queryList(c,"SELECT "+COLS+" FROM subjects ORDER BY code",null,JdbcSubjectDao::map);}
 public List<Subject> findByDepartmentId(Connection c,long departmentId){return JdbcSupport.queryList(c,"SELECT "+COLS+" FROM subjects WHERE department_id=? ORDER BY code",ps->ps.setLong(1,departmentId),JdbcSubjectDao::map);}
 public List<Subject> findActive(Connection c){return JdbcSupport.queryList(c,"SELECT "+COLS+" FROM subjects WHERE active=1 ORDER BY code",null,JdbcSubjectDao::map);}
 public long insert(Connection c,Subject s){return JdbcSupport.insertAndReturnKey(c,"INSERT INTO subjects (department_id, code, name, classification, active) VALUES (?,?,?,?,?)",ps->{ps.setLong(1,s.getDepartmentId());ps.setString(2,s.getCode());ps.setString(3,s.getName());ps.setString(4,s.getClassification().name());ps.setInt(5,s.isActive()?1:0);});}
 public int update(Connection c,Subject s){return JdbcSupport.update(c,"UPDATE subjects SET department_id=?, code=?, name=?, classification=?, active=? WHERE id=?",ps->{ps.setLong(1,s.getDepartmentId());ps.setString(2,s.getCode());ps.setString(3,s.getName());ps.setString(4,s.getClassification().name());ps.setInt(5,s.isActive()?1:0);ps.setLong(6,s.getId());});}
 private static Subject map(ResultSet rs) throws SQLException {Subject s=new Subject();s.setId(rs.getLong("id"));s.setDepartmentId(rs.getLong("department_id"));s.setCode(rs.getString("code"));s.setName(rs.getString("name"));s.setClassification(SubjectClassification.fromDatabase(rs.getString("classification")));s.setActive(JdbcSupport.getBooleanFlag(rs,"active"));s.setCreatedAt(JdbcSupport.getLocalDateTime(rs,"created_at"));s.setUpdatedAt(JdbcSupport.getLocalDateTime(rs,"updated_at"));return s;}
}
