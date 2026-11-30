package com.smartslot.dao;
import com.smartslot.model.AcademicTerm;
import java.sql.Connection; import java.util.List; import java.util.Optional;
public interface AcademicTermDao {
    Optional<AcademicTerm> findById(Connection c, long id);
    List<AcademicTerm> findAll(Connection c);
    List<AcademicTerm> findActive(Connection c);
    long insert(Connection c, AcademicTerm term);
    int update(Connection c, AcademicTerm term);
}
