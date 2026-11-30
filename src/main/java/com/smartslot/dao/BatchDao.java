package com.smartslot.dao;
import com.smartslot.model.Batch; import java.sql.Connection; import java.util.*;
public interface BatchDao {
 Optional<Batch> findById(Connection c,long id); List<Batch> findAll(Connection c); List<Batch> findByDepartmentId(Connection c,long departmentId); List<Batch> findActive(Connection c);
 long insert(Connection c,Batch b); int update(Connection c,Batch b);
}
