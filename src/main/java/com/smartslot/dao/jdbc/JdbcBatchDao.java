package com.smartslot.dao.jdbc;
import com.smartslot.dao.BatchDao; import com.smartslot.dao.support.JdbcSupport; import com.smartslot.model.Batch;
import java.sql.*; import java.util.*;
public final class JdbcBatchDao implements BatchDao {
 private static final String COLS="id, department_id, code, name, programme, semester, student_strength, active, created_at, updated_at";
 public Optional<Batch> findById(Connection c,long id){return JdbcSupport.queryOptional(c,"SELECT "+COLS+" FROM batches WHERE id=?",ps->ps.setLong(1,id),JdbcBatchDao::map);}
 public List<Batch> findAll(Connection c){return JdbcSupport.queryList(c,"SELECT "+COLS+" FROM batches ORDER BY code",null,JdbcBatchDao::map);}
 public List<Batch> findByDepartmentId(Connection c,long departmentId){return JdbcSupport.queryList(c,"SELECT "+COLS+" FROM batches WHERE department_id=? ORDER BY code",ps->ps.setLong(1,departmentId),JdbcBatchDao::map);}
 public List<Batch> findActive(Connection c){return JdbcSupport.queryList(c,"SELECT "+COLS+" FROM batches WHERE active=1 ORDER BY code",null,JdbcBatchDao::map);}
 public long insert(Connection c,Batch b){return JdbcSupport.insertAndReturnKey(c,"INSERT INTO batches (department_id, code, name, programme, semester, student_strength, active) VALUES (?,?,?,?,?,?,?)",ps->{ps.setLong(1,b.getDepartmentId());ps.setString(2,b.getCode());ps.setString(3,b.getName());ps.setString(4,b.getProgramme());ps.setInt(5,b.getSemester());ps.setInt(6,b.getStudentStrength());ps.setInt(7,b.isActive()?1:0);});}
 public int update(Connection c,Batch b){return JdbcSupport.update(c,"UPDATE batches SET department_id=?, code=?, name=?, programme=?, semester=?, student_strength=?, active=? WHERE id=?",ps->{ps.setLong(1,b.getDepartmentId());ps.setString(2,b.getCode());ps.setString(3,b.getName());ps.setString(4,b.getProgramme());ps.setInt(5,b.getSemester());ps.setInt(6,b.getStudentStrength());ps.setInt(7,b.isActive()?1:0);ps.setLong(8,b.getId());});}
 private static Batch map(ResultSet rs) throws SQLException {Batch b=new Batch();b.setId(rs.getLong("id"));b.setDepartmentId(rs.getLong("department_id"));b.setCode(rs.getString("code"));b.setName(rs.getString("name"));b.setProgramme(rs.getString("programme"));b.setSemester(rs.getInt("semester"));b.setStudentStrength(rs.getInt("student_strength"));b.setActive(JdbcSupport.getBooleanFlag(rs,"active"));b.setCreatedAt(JdbcSupport.getLocalDateTime(rs,"created_at"));b.setUpdatedAt(JdbcSupport.getLocalDateTime(rs,"updated_at"));return b;}
}
