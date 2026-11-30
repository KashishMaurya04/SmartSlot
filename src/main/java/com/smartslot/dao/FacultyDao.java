package com.smartslot.dao;
import com.smartslot.model.Faculty; import java.sql.Connection; import java.util.*;
public interface FacultyDao {
 Optional<Faculty> findById(Connection c,long id); Optional<Faculty> findByCode(Connection c,String code);
 List<Faculty> findAll(Connection c); List<Faculty> findByDepartmentId(Connection c,long departmentId); List<Faculty> findActive(Connection c);
 long insert(Connection c,Faculty f); int update(Connection c,Faculty f);
}
