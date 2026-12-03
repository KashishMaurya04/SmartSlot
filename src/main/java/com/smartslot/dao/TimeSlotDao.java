package com.smartslot.dao;

import com.smartslot.model.TimeSlot;

import java.sql.Connection;
import java.util.List;
import java.util.Optional;

public interface TimeSlotDao {

    Optional<TimeSlot> findById(Connection c, long id);

    List<TimeSlot> findAllOrdered(Connection c);

    List<TimeSlot> findByWeekday(Connection c, int weekday);

    List<TimeSlot> findActiveTeachingSlots(Connection c);

    long insert(Connection c, TimeSlot slot);

    int update(Connection c, TimeSlot slot);
}
