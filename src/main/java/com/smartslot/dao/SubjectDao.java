package com.smartslot.dao;
import com.smartslot.model.Subject; import java.sql.Connection; import java.util.*;
public interface SubjectDao {
 Optional<Subject> findById(Connection c,long id); List<Subject> findAll(Connection c); List<Subject> findByDepartmentId(Connection c,long departmentId); List<Subject> findActive(Connection c);
 long insert(Connection c,Subject s); int update(Connection c,Subject s);
}
