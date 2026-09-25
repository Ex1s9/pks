package org.example.accesscontrol.repository;

import org.example.accesscontrol.model.Role;
import org.example.accesscontrol.util.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class RoleRepository {

    public Role findById(int id) throws SQLException {
        String sql = "SELECT id, name FROM role WHERE id = ?";

        try (
                Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)
        ) {
            statement.setInt(1, id);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return mapRole(resultSet);
                }
            }
        }

        return null;
    }

    public Role findByName(String name) throws SQLException {
        String sql = "SELECT id, name FROM role WHERE name = ?";

        try (
                Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)
        ) {
            statement.setString(1, name);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return mapRole(resultSet);
                }
            }
        }

        return null;
    }

    public List<Role> findAll() throws SQLException {
        String sql = "SELECT id, name FROM role ORDER BY id";
        List<Role> roles = new ArrayList<>();

        try (
                Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql);
                ResultSet resultSet = statement.executeQuery()
        ) {
            while (resultSet.next()) {
                roles.add(mapRole(resultSet));
            }
        }

        return roles;
    }

    public Role save(String name) throws SQLException {
        String sql = "INSERT INTO role (name) VALUES (?) RETURNING id, name";

        try (
                Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)
        ) {
            statement.setString(1, name);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return mapRole(resultSet);
                }
            }
        }

        return null;
    }

    public Role update(int id, String name) throws SQLException {
        String sql = "UPDATE role SET name = ? WHERE id = ? RETURNING id, name";

        try (
                Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)
        ) {
            statement.setString(1, name);
            statement.setInt(2, id);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return mapRole(resultSet);
                }
            }
        }

        return null;
    }

    public boolean deleteById(int id) throws SQLException {
        String sql = "DELETE FROM role WHERE id = ?";

        try (
                Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)
        ) {
            statement.setInt(1, id);
            return statement.executeUpdate() > 0;
        }
    }

    private Role mapRole(ResultSet resultSet) throws SQLException {
        return new Role(
                resultSet.getInt("id"),
                resultSet.getString("name")
        );
    }
}
