package org.example.accesscontrol.repository;

import org.example.accesscontrol.model.RoleZone;
import org.example.accesscontrol.util.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class RoleZoneRepository {

    public List<RoleZone> findByRoleId(int roleId) throws SQLException {
        String sql = "SELECT role_id, zone_id FROM role_zone WHERE role_id = ? ORDER BY zone_id";
        List<RoleZone> roleZones = new ArrayList<>();

        try (
                Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)
        ) {
            statement.setInt(1, roleId);

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    roleZones.add(mapRoleZone(resultSet));
                }
            }
        }

        return roleZones;
    }

    public List<RoleZone> findByZoneId(int zoneId) throws SQLException {
        String sql = "SELECT role_id, zone_id FROM role_zone WHERE zone_id = ? ORDER BY role_id";
        List<RoleZone> roleZones = new ArrayList<>();

        try (
                Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)
        ) {
            statement.setInt(1, zoneId);

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    roleZones.add(mapRoleZone(resultSet));
                }
            }
        }

        return roleZones;
    }

    public void save(int roleId, int zoneId) throws SQLException {
        String sql = "INSERT INTO role_zone (role_id, zone_id) VALUES (?, ?)";

        try (
                Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)
        ) {
            statement.setInt(1, roleId);
            statement.setInt(2, zoneId);
            statement.executeUpdate();
        }
    }

    public boolean delete(int roleId, int zoneId) throws SQLException {
        String sql = "DELETE FROM role_zone WHERE role_id = ? AND zone_id = ?";

        try (
                Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)
        ) {
            statement.setInt(1, roleId);
            statement.setInt(2, zoneId);
            return statement.executeUpdate() > 0;
        }
    }

    private RoleZone mapRoleZone(ResultSet resultSet) throws SQLException {
        return new RoleZone(
                resultSet.getInt("role_id"),
                resultSet.getInt("zone_id")
        );
    }
}
