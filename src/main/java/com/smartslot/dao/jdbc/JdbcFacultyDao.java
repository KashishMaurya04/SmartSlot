package com.smartslot.dao.jdbc;
import com.smartslot.dao.FacultyDao; import com.smartslot.dao.support.JdbcSupport; import com.smartslot.model.Faculty;
import java.sql.*; import java.util.*;
public final class JdbcFacultyDao implements FacultyDao {
 private static final String COLS="id, department_id, faculty_code, full_name, email, max_weekly_periods, active, created_at, updated_at";
 public Optional<Faculty> findById(Connection c,long id){return JdbcSupport.queryOptional(c,"SELECT "+COLS+" FROM faculty WHERE id=?",ps->ps.setLong(1,id),JdbcFacultyDao::map);}
 public Optional<Faculty> findByCode(Connection c,String code){return JdbcSupport.queryOptional(c,"SELECT "+COLS+" FROM faculty WHERE faculty_code=?",ps->ps.setString(1,code),JdbcFacultyDao::map);}
 public List<Faculty> findAll(Connection c){return JdbcSupport.queryList(c,"SELECT "+COLS+" FROM faculty ORDER BY faculty_code",null,JdbcFacultyDao::map);}
 public List<Faculty> findByDepartmentId(Connection c,long departmentId){return JdbcSupport.queryList(c,"SELECT "+COLS+" FROM faculty WHERE department_id=? ORDER BY faculty_code",ps->ps.setLong(1,departmentId),JdbcFacultyDao::map);}
 public List<Faculty> findActive(Connection c){return JdbcSupport.queryList(c,"SELECT "+COLS+" FROM faculty WHERE active=1 ORDER BY faculty_code",null,JdbcFacultyDao::map);}
 public long insert(Connection c,Faculty f){return JdbcSupport.insertAndReturnKey(c,"INSERT INTO faculty (department_id, faculty_code, full_name, email, max_weekly_periods, active) VALUES (?,?,?,?,?,?)",ps->{ps.setLong(1,f.getDepartmentId());ps.setString(2,f.getFacultyCode());ps.setString(3,f.getFullName());ps.setString(4,f.getEmail());JdbcSupport.setNullableInt(ps,5,f.getMaxWeeklyPeriods());ps.setInt(6,f.isActive()?1:0);});}
 public int update(Connection c,Faculty f){return JdbcSupport.update(c,"UPDATE faculty SET department_id=?, faculty_code=?, full_name=?, email=?, max_weekly_periods=?, active=? WHERE id=?",ps->{ps.setLong(1,f.getDepartmentId());ps.setString(2,f.getFacultyCode());ps.setString(3,f.getFullName());ps.setString(4,f.getEmail());JdbcSupport.setNullableInt(ps,5,f.getMaxWeeklyPeriods());ps.setInt(6,f.isActive()?1:0);ps.setLong(7,f.getId());});}
 private static Faculty map(ResultSet rs) throws SQLException {Faculty f=new Faculty();f.setId(rs.getLong("id"));f.setDepartmentId(rs.getLong("department_id"));f.setFacultyCode(rs.getString("faculty_code"));f.setFullName(rs.getString("full_name"));f.setEmail(rs.getString("email"));f.setMaxWeeklyPeriods(JdbcSupport.getNullableInt(rs,"max_weekly_periods"));f.setActive(JdbcSupport.getBooleanFlag(rs,"active"));f.setCreatedAt(JdbcSupport.getLocalDateTime(rs,"created_at"));f.setUpdatedAt(JdbcSupport.getLocalDateTime(rs,"updated_at"));return f;}
}
