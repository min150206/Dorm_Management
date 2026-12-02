package com.dorm.dao.impl;

import com.dorm.dao.AccountDAO;
import com.dorm.model.Account;
import com.dorm.model.enums.Role;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public class AccountDAOImpl extends AbstractDAO<Account, Integer> implements AccountDAO {

    @Override
    protected String getTableName() {
        return "account";
    }

    @Override
    protected String getIdColumnName() {
        return "account_id";
    }

    @Override
    protected Account mapRow(ResultSet rs) throws SQLException {
        return new Account(
                rs.getInt("account_id"),
                rs.getString("username"),
                rs.getString("password"),
                Role.fromString(rs.getString("role")),
                rs.getBoolean("is_active")
        );
    }

    @Override
    protected String getInsertSQL() {
        return "INSERT INTO account (username, password, role, is_active) VALUES (?, ?, ?, ?)";
    }

    @Override
    protected String getUpdateSQL() {
        return "UPDATE account SET username = ?, password = ?, role = ?, is_active = ? WHERE account_id = ?";
    }

    @Override
    protected void setInsertParameters(PreparedStatement ps, Account entity) throws SQLException {
        ps.setString(1, entity.getUsername());
        ps.setString(2, entity.getPassword());
        ps.setString(3, entity.getRole().name());
        ps.setBoolean(4, entity.isActive());
    }

    @Override
    protected void setUpdateParameters(PreparedStatement ps, Account entity) throws SQLException {
        ps.setString(1, entity.getUsername());
        ps.setString(2, entity.getPassword());
        ps.setString(3, entity.getRole().name());
        ps.setBoolean(4, entity.isActive());
        ps.setInt(5, entity.getAccountId());
    }

    @Override
    public Optional<Account> findByUsername(String username) throws SQLException {
        return querySingle("SELECT * FROM account WHERE username = ?", username);
    }

    @Override
    public List<Account> findByRole(Role role) throws SQLException {
        return queryList("SELECT * FROM account WHERE role = ? ORDER BY username", role.name());
    }

    @Override
    public boolean usernameExists(String username) throws SQLException {
        return findByUsername(username).isPresent();
    }

    @Override
    public boolean updateActiveStatus(int accountId, boolean active) throws SQLException {
        String sql = "UPDATE account SET is_active = ? WHERE account_id = ?";
        try (PreparedStatement ps = getConnection().prepareStatement(sql)) {
            ps.setBoolean(1, active);
            ps.setInt(2, accountId);
            return ps.executeUpdate() > 0;
        }
    }
}
