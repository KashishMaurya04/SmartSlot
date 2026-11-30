package com.smartslot.dao.jdbc;
import com.smartslot.dao.RoomDao; import com.smartslot.dao.support.JdbcSupport; import com.smartslot.model.Room; import com.smartslot.model.enums.RoomType;
import java.sql.*; import java.util.*;
public final class JdbcRoomDao implements RoomDao {
 private static final String COLS="id, code, name, room_type, capacity, active, created_at, updated_at";
 public Optional<Room> findById(Connection c,long id){return JdbcSupport.queryOptional(c,"SELECT "+COLS+" FROM rooms WHERE id=?",ps->ps.setLong(1,id),JdbcRoomDao::map);}
 public Optional<Room> findByCode(Connection c,String code){return JdbcSupport.queryOptional(c,"SELECT "+COLS+" FROM rooms WHERE code=?",ps->ps.setString(1,code),JdbcRoomDao::map);}
 public List<Room> findAll(Connection c){return JdbcSupport.queryList(c,"SELECT "+COLS+" FROM rooms ORDER BY code",null,JdbcRoomDao::map);}
 public List<Room> findByRoomType(Connection c,RoomType type){return JdbcSupport.queryList(c,"SELECT "+COLS+" FROM rooms WHERE room_type=? ORDER BY code",ps->ps.setString(1,type.name()),JdbcRoomDao::map);}
 public List<Room> findActiveWithMinCapacity(Connection c,RoomType type,int minCapacity){return JdbcSupport.queryList(c,"SELECT "+COLS+" FROM rooms WHERE active=1 AND room_type=? AND capacity>=? ORDER BY capacity, code",ps->{ps.setString(1,type.name());ps.setInt(2,minCapacity);},JdbcRoomDao::map);}
 public long insert(Connection c,Room r){return JdbcSupport.insertAndReturnKey(c,"INSERT INTO rooms (code, name, room_type, capacity, active) VALUES (?,?,?,?,?)",ps->{ps.setString(1,r.getCode());ps.setString(2,r.getName());ps.setString(3,r.getRoomType().name());ps.setInt(4,r.getCapacity());ps.setInt(5,r.isActive()?1:0);});}
 public int update(Connection c,Room r){return JdbcSupport.update(c,"UPDATE rooms SET code=?, name=?, room_type=?, capacity=?, active=? WHERE id=?",ps->{ps.setString(1,r.getCode());ps.setString(2,r.getName());ps.setString(3,r.getRoomType().name());ps.setInt(4,r.getCapacity());ps.setInt(5,r.isActive()?1:0);ps.setLong(6,r.getId());});}
 private static Room map(ResultSet rs) throws SQLException {Room r=new Room();r.setId(rs.getLong("id"));r.setCode(rs.getString("code"));r.setName(rs.getString("name"));r.setRoomType(RoomType.fromDatabase(rs.getString("room_type")));r.setCapacity(rs.getInt("capacity"));r.setActive(JdbcSupport.getBooleanFlag(rs,"active"));r.setCreatedAt(JdbcSupport.getLocalDateTime(rs,"created_at"));r.setUpdatedAt(JdbcSupport.getLocalDateTime(rs,"updated_at"));return r;}
}
