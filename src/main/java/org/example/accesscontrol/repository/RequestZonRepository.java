package org.example.accesscontrol.repository;

import org.example.accesscontrol.model.RequestZone;
import org.example.accesscontrol.util.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class RequestZonRepository {

    public List<RequestZone> findByRequestId(int requestId) throws SQLException {
        String sql = "SELECT zone_id, request_id FROM request_zone WHERE request_id = ? ORDER BY zone_id";
        List<RequestZone> requestZones = new ArrayList<>();

        try (
                Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)
        ) {
            statement.setInt(1, requestId);

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    requestZones.add(mapRequestZone(resultSet));
                }
            }
        }

        return requestZones;
    }

    public List<RequestZone> findByZoneId(int zoneId) throws SQLException {
        String sql = "SELECT zone_id, request_id FROM request_zone WHERE zone_id = ? ORDER BY request_id";
        List<RequestZone> requestZones = new ArrayList<>();

        try (
                Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)
        ) {
            statement.setInt(1, zoneId);

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    requestZones.add(mapRequestZone(resultSet));
                }
            }
        }

        return requestZones;
    }

    public void save(int zoneId, int requestId) throws SQLException {
        String sql = "INSERT INTO request_zone (zone_id, request_id) VALUES (?, ?)";

        try (
                Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)
        ) {
            statement.setInt(1, zoneId);
            statement.setInt(2, requestId);
            statement.executeUpdate();
        }
    }

    public boolean delete(int zoneId, int requestId) throws SQLException {
        String sql = "DELETE FROM request_zone WHERE zone_id = ? AND request_id = ?";

        try (
                Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)
        ) {
            statement.setInt(1, zoneId);
            statement.setInt(2, requestId);
            return statement.executeUpdate() > 0;
        }
    }

    private RequestZone mapRequestZone(ResultSet resultSet) throws SQLException {
        return new RequestZone(
                resultSet.getInt("zone_id"),
                resultSet.getInt("request_id")
        );
    }
}
