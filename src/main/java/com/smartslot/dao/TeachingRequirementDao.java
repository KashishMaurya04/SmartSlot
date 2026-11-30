package com.smartslot.dao;
import com.smartslot.model.TeachingRequirement; import java.sql.Connection; import java.util.*;
public interface TeachingRequirementDao {
 Optional<TeachingRequirement> findById(Connection c,long id);
 List<TeachingRequirement> findByTermId(Connection c,long academicTermId);
 List<TeachingRequirement> findByTermAndBatch(Connection c,long academicTermId,long batchId);
 List<TeachingRequirement> findActiveByTerm(Connection c,long academicTermId);
 List<TeachingRequirement> findAssignedByTerm(Connection c,long academicTermId);
 long insert(Connection c,TeachingRequirement requirement); int update(Connection c,TeachingRequirement requirement);
}
