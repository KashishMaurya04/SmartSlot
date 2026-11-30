package com.smartslot.dao;
import com.smartslot.model.Room; import com.smartslot.model.enums.RoomType; import java.sql.Connection; import java.util.*;
public interface RoomDao {
 Optional<Room> findById(Connection c,long id); Optional<Room> findByCode(Connection c,String code);
 List<Room> findAll(Connection c); List<Room> findByRoomType(Connection c,RoomType type); List<Room> findActiveWithMinCapacity(Connection c,RoomType type,int minCapacity);
 long insert(Connection c,Room r); int update(Connection c,Room r);
}
