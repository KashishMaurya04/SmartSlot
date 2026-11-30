package com.smartslot.dao;
import com.smartslot.model.UserAccount; import java.sql.Connection; import java.util.*;
public interface UserDao {
 Optional<UserAccount> findById(Connection c,long id); Optional<UserAccount> findByUsername(Connection c,String username);
 long insert(Connection c,UserAccount user); int update(Connection c,UserAccount user);
}
