package ru.mirea.accesscontrol.repository;

import ru.mirea.accesscontrol.model.AccessHistory;
import ru.mirea.accesscontrol.util.DatabaseConnection;

import java.sql.Connection;
import java.sql.Date;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class AccessHistoryRepository {

    public AccessHistory findById(int id) throws SQLException {
        String sql = "SELECT id, user_id, zone_id, granted_at, expires_at, revoked_at FROM access_history WHERE id = ?";

        try (
                Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)
        ) {
            statement.setInt(1, id);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return mapAccessHistory(resultSet);
                }
            }
        }

        return null;
    }

    public List<AccessHistory> findByUserId(int userId) throws SQLException {
        String sql = "SELECT id, user_id, zone_id, granted_at, expires_at, revoked_at "
                + "FROM access_history "
                + "WHERE user_id = ? "
                + "ORDER BY granted_at DESC, id DESC";
        List<AccessHistory> history = new ArrayList<>();

        try (
                Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)
        ) {
            statement.setInt(1, userId);

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    history.add(mapAccessHistory(resultSet));
                }
            }
        }

        return history;
    }

    public AccessHistory save(int userId, int zoneId, LocalDate grantedAt, LocalDate expiresAt, LocalDate revokedAt)
            throws SQLException {
        String sql = "INSERT INTO access_history (user_id, zone_id, granted_at, expires_at, revoked_at) "
                + "VALUES (?, ?, ?, ?, ?) "
                + "RETURNING id, user_id, zone_id, granted_at, expires_at, revoked_at";

        try (
                Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)
        ) {
            statement.setInt(1, userId);
            statement.setInt(2, zoneId);
            setDate(statement, 3, grantedAt);
            setDate(statement, 4, expiresAt);
            setDate(statement, 5, revokedAt);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return mapAccessHistory(resultSet);
                }
            }
        }

        return null;
    }

    public boolean revokeOpen(int userId, int zoneId, LocalDate revokedAt) throws SQLException {
        String sql = "UPDATE access_history SET revoked_at = ? "
                + "WHERE user_id = ? AND zone_id = ? AND revoked_at IS NULL";

        try (
                Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)
        ) {
            setDate(statement, 1, revokedAt);
            statement.setInt(2, userId);
            statement.setInt(3, zoneId);
            return statement.executeUpdate() > 0;
        }
    }

    private AccessHistory mapAccessHistory(ResultSet resultSet) throws SQLException {
        Date grantedAt = resultSet.getDate("granted_at");
        Date expiresAt = resultSet.getDate("expires_at");
        Date revokedAt = resultSet.getDate("revoked_at");

        return new AccessHistory(
                resultSet.getInt("id"),
                resultSet.getInt("user_id"),
                resultSet.getInt("zone_id"),
                grantedAt == null ? null : grantedAt.toLocalDate(),
                expiresAt == null ? null : expiresAt.toLocalDate(),
                revokedAt == null ? null : revokedAt.toLocalDate()
        );
    }

    private void setDate(PreparedStatement statement, int index, LocalDate value) throws SQLException {
        if (value == null) {
            statement.setNull(index, Types.DATE);
            return;
        }

        statement.setDate(index, Date.valueOf(value));
    }
}
