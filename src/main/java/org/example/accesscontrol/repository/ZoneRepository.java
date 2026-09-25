package org.example.accesscontrol.repository;

import org.example.accesscontrol.model.Zone;
import org.example.accesscontrol.util.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class ZoneRepository {

    public Zone findById(int id) throws SQLException {
        String sql = "SELECT id, name, type FROM zone WHERE id = ?";

        try (
                Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)
        ) {
            statement.setInt(1, id);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return mapZone(resultSet);
                }
            }
        }

        return null;
    }

    public List<Zone> findAll() throws SQLException {
        String sql = "SELECT id, name, type FROM zone ORDER BY id";
        List<Zone> zones = new ArrayList<>();

        try (
                Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql);
                ResultSet resultSet = statement.executeQuery()
        ) {
            while (resultSet.next()) {
                zones.add(mapZone(resultSet));
            }
        }

        return zones;
    }

    public List<Zone> findByType(String type) throws SQLException {
        String sql = "SELECT id, name, type FROM zone WHERE type = ? ORDER BY id";
        List<Zone> zones = new ArrayList<>();

        try (
                Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)
        ) {
            statement.setString(1, type);

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    zones.add(mapZone(resultSet));
                }
            }
        }

        return zones;
    }

    public Zone save(String name, String type) throws SQLException {
        String sql = "INSERT INTO zone (name, type) VALUES (?, ?) RETURNING id, name, type";

        try (
                Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)
        ) {
            statement.setString(1, name);
            statement.setString(2, type);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return mapZone(resultSet);
                }
            }
        }

        return null;
    }

    public Zone update(int id, String name, String type) throws SQLException {
        String sql = "UPDATE zone SET name = ?, type = ? WHERE id = ? RETURNING id, name, type";

        try (
                Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)
        ) {
            statement.setString(1, name);
            statement.setString(2, type);
            statement.setInt(3, id);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return mapZone(resultSet);
                }
            }
        }

        return null;
    }

    public boolean deleteById(int id) throws SQLException {
        String sql = "DELETE FROM zone WHERE id = ?";

        try (
                Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)
        ) {
            statement.setInt(1, id);
            return statement.executeUpdate() > 0;
        }
    }

    private Zone mapZone(ResultSet resultSet) throws SQLException {
        return new Zone(
                resultSet.getInt("id"),
                resultSet.getString("name"),
                resultSet.getString("type")
        );
    }
}
