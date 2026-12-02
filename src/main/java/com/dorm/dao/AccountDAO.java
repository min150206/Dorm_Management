package com.dorm.dao;

import com.dorm.model.Account;
import com.dorm.model.enums.Role;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public interface AccountDAO extends GenericDAO<Account, Integer> {

    Optional<Account> findByUsername(String username) throws SQLException;

    List<Account> findByRole(Role role) throws SQLException;

    boolean usernameExists(String username) throws SQLException;

    boolean updateActiveStatus(int accountId, boolean active) throws SQLException;
}
