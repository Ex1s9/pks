package ru.mirea.accesscontrol.repository;

import ru.mirea.accesscontrol.model.Access;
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

public class AccessRepository {

    public Access findById(int id) throws SQLException {
        String sql = "SELECT id, zone_id, request_id, expires_at FROM access WHERE id = ?";

        try (
                Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)
        ) {
            statement.setInt(1, id);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return mapAccess(resultSet);
                }
            }
        }

        return null;
    }

    public List<Access> findAll() throws SQLException {
        String sql = "SELECT id, zone_id, request_id, expires_at FROM access ORDER BY id";
        List<Access> accesses = new ArrayList<>();

        try (
                Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql);
                ResultSet resultSet = statement.executeQuery()
        ) {
            while (resultSet.next()) {
                accesses.add(mapAccess(resultSet));
            }
        }

        return accesses;
    }

    public List<Access> findByRequestId(int requestId) throws SQLException {
        String sql = "SELECT id, zone_id, request_id, expires_at FROM access WHERE request_id = ? ORDER BY id";
        List<Access> accesses = new ArrayList<>();

        try (
                Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)
        ) {
            statement.setInt(1, requestId);

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    accesses.add(mapAccess(resultSet));
                }
            }
        }

        return accesses;
    }

    public List<Access> findByUserId(int userId) throws SQLException {
        String sql = "SELECT a.id, a.zone_id, a.request_id, a.expires_at "
                + "FROM access a "
                + "JOIN request r ON a.request_id = r.id "
                + "WHERE r.requester_id = ? "
                + "ORDER BY a.id";
        List<Access> accesses = new ArrayList<>();

        try (
                Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)
        ) {
            statement.setInt(1, userId);

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    accesses.add(mapAccess(resultSet));
                }
            }
        }

        return accesses;
    }

    public Access save(int zoneId, int requestId, LocalDate expiresAt) throws SQLException {
        String sql = "INSERT INTO access (zone_id, request_id, expires_at) "
                + "VALUES (?, ?, ?) "
                + "RETURNING id, zone_id, request_id, expires_at";

        try (
                Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)
        ) {
            statement.setInt(1, zoneId);
            statement.setInt(2, requestId);
            setDate(statement, 3, expiresAt);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return mapAccess(resultSet);
                }
            }
        }

        return null;
    }

    public Access updateExpiresAt(int id, LocalDate expiresAt) throws SQLException {
        String sql = "UPDATE access SET expires_at = ? WHERE id = ? "
                + "RETURNING id, zone_id, request_id, expires_at";

        try (
                Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)
        ) {
            setDate(statement, 1, expiresAt);
            statement.setInt(2, id);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return mapAccess(resultSet);
                }
            }
        }

        return null;
    }

    public boolean existsActiveAccess(int userId, int zoneId) throws SQLException {
        String sql = "SELECT 1 "
                + "FROM access a "
                + "JOIN request r ON a.request_id = r.id "
                + "WHERE r.requester_id = ? "
                + "AND a.zone_id = ? "
                + "AND (a.expires_at IS NULL OR a.expires_at >= CURRENT_DATE)";

        try (
                Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)
        ) {
            statement.setInt(1, userId);
            statement.setInt(2, zoneId);

            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        }
    }

    public boolean deleteById(int id) throws SQLException {
        String sql = "DELETE FROM access WHERE id = ?";

        try (
                Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)
        ) {
            statement.setInt(1, id);
            return statement.executeUpdate() > 0;
        }
    }

    private Access mapAccess(ResultSet resultSet) throws SQLException {
        Date expiresAt = resultSet.getDate("expires_at");

        return new Access(
                resultSet.getInt("id"),
                resultSet.getInt("zone_id"),
                resultSet.getInt("request_id"),
                expiresAt == null ? null : expiresAt.toLocalDate()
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
