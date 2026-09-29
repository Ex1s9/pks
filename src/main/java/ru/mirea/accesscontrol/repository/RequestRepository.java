package ru.mirea.accesscontrol.repository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import ru.mirea.accesscontrol.model.Request;
import ru.mirea.accesscontrol.model.RequestStatus;
import ru.mirea.accesscontrol.util.DatabaseConnection;

public class RequestRepository {

    public Request findById(int id) throws SQLException {
        String sql = "SELECT id, status, recipient_id, requester_id FROM request WHERE id = ?";

        try (
                Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, id);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return mapRequest(resultSet);
                }
            }
        }

        return null;
    }

    public List<Request> findAll() throws SQLException {
        String sql = "SELECT id, status, recipient_id, requester_id FROM request ORDER BY id";
        List<Request> requests = new ArrayList<>();

        try (
                Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql);
                ResultSet resultSet = statement.executeQuery()) {
            while (resultSet.next()) {
                requests.add(mapRequest(resultSet));
            }
        }

        return requests;
    }

    public List<Request> findByStatus(RequestStatus status) throws SQLException {
        String sql = "SELECT id, status, recipient_id, requester_id FROM request WHERE status = ? ORDER BY id";
        List<Request> requests = new ArrayList<>();

        try (
                Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, status.name());

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    requests.add(mapRequest(resultSet));
                }
            }
        }

        return requests;
    }

    public Request save(RequestStatus status, int recipientId, int requesterId) throws SQLException {
        String sql = "INSERT INTO request (status, recipient_id, requester_id) VALUES (?, ?, ?) RETURNING id, status, recipient_id, requester_id";

        try (
                Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, status.name());
            statement.setInt(2, recipientId);
            statement.setInt(3, requesterId);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return mapRequest(resultSet);
                }
            }
        }

        return null;
    }

    public boolean updateStatus(int id, RequestStatus status) throws SQLException {
        String sql = "UPDATE request SET status = ? WHERE id = ?";

        try (
                Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, status.name());
            statement.setInt(2, id);
            return statement.executeUpdate() > 0;
        }
    }

    public boolean deleteById(int id) throws SQLException {
        String sql = "DELETE FROM request WHERE id = ?";

        try (
                Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, id);
            return statement.executeUpdate() > 0;
        }
    }

    private Request mapRequest(ResultSet resultSet) throws SQLException {
        return new Request(
                resultSet.getInt("id"),
                RequestStatus.valueOf(resultSet.getString("status")),
                resultSet.getInt("recipient_id"),
                resultSet.getInt("requester_id"));
    }

    public List<Request> findByRequesterId(int requesterId) throws SQLException {
        String sql = "SELECT id, status, recipient_id, requester_id FROM request WHERE requester_id = ? ORDER BY id";
        List<Request> requests = new ArrayList<>();

        try (
                Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, requesterId);

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    requests.add(mapRequest(resultSet));
                }
            }
        }

        return requests;
    }

    public List<Request> findByRecipientId(int recipientId) throws SQLException {
        String sql = "SELECT id, status, recipient_id, requester_id FROM request WHERE recipient_id = ? ORDER BY id";
        List<Request> requests = new ArrayList<>();

        try (
                Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, recipientId);

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    requests.add(mapRequest(resultSet));
                }
            }
        }

        return requests;
    }

    public List<Request> findByZoneId(int zoneId) throws SQLException {
        String sql = """
                SELECT r.id, r.status, r.recipient_id, r.requester_id
                FROM request r
                JOIN request_zone rz ON r.id = rz.request_id
                WHERE rz.zone_id = ?
                ORDER BY r.id
                """;
        List<Request> requests = new ArrayList<>();

        try (
                Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, zoneId);

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    requests.add(mapRequest(resultSet));
                }
            }
        }

        return requests;
    }
}
