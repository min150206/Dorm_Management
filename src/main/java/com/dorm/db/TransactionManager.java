package com.dorm.db;

import com.dorm.exception.ServiceException;
import java.sql.Connection;
import java.sql.SQLException;

public class TransactionManager {

    @FunctionalInterface
    public interface TransactionWork<T> {
        T execute() throws SQLException;
    }

    public static <T> T execute(TransactionWork<T> work) {
        synchronized (DatabaseConnection.class) {
            Connection c = DatabaseConnection.getInstance().getConnection();
            boolean oldAutoCommit;
            try {
                oldAutoCommit = c.getAutoCommit();
                // Re-use the outer transaction if already inside one
                if (!oldAutoCommit) {
                    return work.execute();
                }
                c.setAutoCommit(false);
            } catch (SQLException e) {
                throw new ServiceException("Failed to run database transaction: " + e.getMessage(), e);
            }

            try {
                T result = work.execute();
                c.commit();
                return result;
            } catch (SQLException e) {
                rollbackQuietly(c);
                throw new ServiceException("Database operation failed: " + e.getMessage(), e);
            } catch (RuntimeException e) {
                rollbackQuietly(c);
                throw e;
            } finally {
                try {
                    c.setAutoCommit(true);
                } catch (SQLException ignored) {
                }
            }
        }
    }

    private static void rollbackQuietly(Connection c) {
        try {
            c.rollback();
        } catch (SQLException ignored) {
        }
    }
}
