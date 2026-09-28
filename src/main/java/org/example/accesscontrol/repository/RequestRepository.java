package org.example.accesscontrol.repository;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

import org.example.accesscontrol.model.Request;
import org.example.accesscontrol.model.RequestStatus;
import org.example.accesscontrol.util.DatabaseConnection;

public class RequestRepository {

    public Request findById(int id) throws SQLException {
        String sql = "SELECT id, status, to_who, from_who FROM request WHERE id = ?";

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
        String sql = "SELECT id, status, to_who, from_who FROM request ORDER BY id";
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
        String sql = "SELECT id, status, to_who, from_who FROM request WHERE status = ? ORDER BY id";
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

    public Request save(RequestStatus status, int toWho, int fromWho) throws SQLException {
        String sql = "INSERT INTO request (status, to_who, from_who) VALUES (?, ?, ?) RETURNING id, status, to_who, from_who";

        try (
                Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setString(1, status.name());
            statement.setInt(2, toWho);
            statement.setInt(3, fromWho);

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
                resultSet.getInt("to_who"),
                resultSet.getInt("from_who"));
    }

    public List<Request> findByFromWho(int fromWho) throws SQLException {
        String sql = "SELECT id, status, to_who, from_who FROM request WHERE from_who = ? ORDER BY id";
        List<Request> requests = new ArrayList<>();

        try (
                Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, fromWho);

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    requests.add(mapRequest(resultSet));
                }
            }
        }

        return requests;
    }

    public List<Request> findByToWho(int toWho) throws SQLException {
        String sql = "SELECT id, status, to_who, from_who FROM request WHERE to_who = ? ORDER BY id";
        List<Request> requests = new ArrayList<>();

        try (
                Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)) {
            statement.setInt(1, toWho);

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    requests.add(mapRequest(resultSet));
                }
            }
        }

        return requests;
    }
}
