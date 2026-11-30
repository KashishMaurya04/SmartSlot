package com.smartslot.dao.jdbc;
import com.smartslot.dao.UserDao; import com.smartslot.dao.support.JdbcSupport; import com.smartslot.model.UserAccount; import com.smartslot.model.enums.UserRole; import com.smartslot.model.enums.UserStatus;
import java.sql.*; import java.util.*;
public final class JdbcUserDao implements UserDao {
 private static final String COLS="id, username, password_hash, display_name, role, status, created_at, updated_at";
 public Optional<UserAccount> findById(Connection c,long id){return JdbcSupport.queryOptional(c,"SELECT "+COLS+" FROM users WHERE id=?",ps->ps.setLong(1,id),JdbcUserDao::map);}
 public Optional<UserAccount> findByUsername(Connection c,String username){return JdbcSupport.queryOptional(c,"SELECT "+COLS+" FROM users WHERE username=?",ps->ps.setString(1,username),JdbcUserDao::map);}
 public long insert(Connection c,UserAccount u){return JdbcSupport.insertAndReturnKey(c,"INSERT INTO users (username, password_hash, display_name, role, status) VALUES (?,?,?,?,?)",ps->{ps.setString(1,u.getUsername());ps.setString(2,u.getPasswordHash());ps.setString(3,u.getDisplayName());ps.setString(4,u.getRole().name());ps.setString(5,u.getStatus().name());});}
 public int update(Connection c,UserAccount u){return JdbcSupport.update(c,"UPDATE users SET username=?, password_hash=?, display_name=?, role=?, status=? WHERE id=?",ps->{ps.setString(1,u.getUsername());ps.setString(2,u.getPasswordHash());ps.setString(3,u.getDisplayName());ps.setString(4,u.getRole().name());ps.setString(5,u.getStatus().name());ps.setLong(6,u.getId());});}
 private static UserAccount map(ResultSet rs) throws SQLException {UserAccount u=new UserAccount();u.setId(rs.getLong("id"));u.setUsername(rs.getString("username"));u.setPasswordHash(rs.getString("password_hash"));u.setDisplayName(rs.getString("display_name"));u.setRole(UserRole.fromDatabase(rs.getString("role")));u.setStatus(UserStatus.fromDatabase(rs.getString("status")));u.setCreatedAt(JdbcSupport.getLocalDateTime(rs,"created_at"));u.setUpdatedAt(JdbcSupport.getLocalDateTime(rs,"updated_at"));return u;}
}
