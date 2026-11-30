package com.smartslot.dao.jdbc;
import com.smartslot.dao.AcademicTermDao; import com.smartslot.dao.support.JdbcSupport;
import com.smartslot.model.AcademicTerm; import com.smartslot.model.enums.TermStatus;
import java.sql.*; import java.util.*;
public final class JdbcAcademicTermDao implements AcademicTermDao {
  private static final String COLS="id, academic_year, term_name, start_date, end_date, status, created_at, updated_at";
  public Optional<AcademicTerm> findById(Connection c,long id){return JdbcSupport.queryOptional(c,"SELECT "+COLS+" FROM academic_terms WHERE id=?",ps->ps.setLong(1,id),JdbcAcademicTermDao::map);}
  public List<AcademicTerm> findAll(Connection c){return JdbcSupport.queryList(c,"SELECT "+COLS+" FROM academic_terms ORDER BY start_date",null,JdbcAcademicTermDao::map);}
  public List<AcademicTerm> findActive(Connection c){return JdbcSupport.queryList(c,"SELECT "+COLS+" FROM academic_terms WHERE status='ACTIVE' ORDER BY start_date",null,JdbcAcademicTermDao::map);}
  public long insert(Connection c, AcademicTerm t){return JdbcSupport.insertAndReturnKey(c,"INSERT INTO academic_terms (academic_year, term_name, start_date, end_date, status) VALUES (?,?,?,?,?)",ps->{ps.setString(1,t.getAcademicYear());ps.setString(2,t.getTermName());JdbcSupport.setLocalDate(ps,3,t.getStartDate());JdbcSupport.setLocalDate(ps,4,t.getEndDate());ps.setString(5,t.getStatus().name());});}
  public int update(Connection c, AcademicTerm t){return JdbcSupport.update(c,"UPDATE academic_terms SET academic_year=?, term_name=?, start_date=?, end_date=?, status=? WHERE id=?",ps->{ps.setString(1,t.getAcademicYear());ps.setString(2,t.getTermName());JdbcSupport.setLocalDate(ps,3,t.getStartDate());JdbcSupport.setLocalDate(ps,4,t.getEndDate());ps.setString(5,t.getStatus().name());ps.setLong(6,t.getId());});}
  private static AcademicTerm map(ResultSet rs) throws SQLException {AcademicTerm t=new AcademicTerm();t.setId(rs.getLong("id"));t.setAcademicYear(rs.getString("academic_year"));t.setTermName(rs.getString("term_name"));t.setStartDate(JdbcSupport.getLocalDate(rs,"start_date"));t.setEndDate(JdbcSupport.getLocalDate(rs,"end_date"));t.setStatus(TermStatus.fromDatabase(rs.getString("status")));t.setCreatedAt(JdbcSupport.getLocalDateTime(rs,"created_at"));t.setUpdatedAt(JdbcSupport.getLocalDateTime(rs,"updated_at"));return t;}
}
