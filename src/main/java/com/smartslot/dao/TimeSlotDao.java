package com.smartslot.dao;
import com.smartslot.model.TimeSlot; import java.sql.Connection; import java.util.*;
public interface TimeSlotDao {
 Optional<TimeSlot> findById(Connection c,long id); List<TimeSlot> findAllOrdered(Connection c);
 List<TimeSlot> findByWeekday(Connection c,int weekday); List<TimeSlot> findActiveTeachingSlots(Connection c);
}
