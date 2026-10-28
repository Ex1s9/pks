package ru.mirea.accesscontrol.repository;

import ru.mirea.accesscontrol.model.AppUser;
import ru.mirea.accesscontrol.util.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class UserRepository {

    public AppUser findById(int id) throws SQLException {
        String sql = "SELECT id, role_id, first_name, last_name, middle_name FROM app_user WHERE id = ?";

        try (
                Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)
        ) {
            statement.setInt(1, id);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return mapUser(resultSet);
                }
            }
        }

        return null;
    }

    public List<AppUser> findAll() throws SQLException {
        String sql = "SELECT id, role_id, first_name, last_name, middle_name FROM app_user ORDER BY id";
        List<AppUser> users = new ArrayList<>();

        try (
                Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql);
                ResultSet resultSet = statement.executeQuery()
        ) {
            while (resultSet.next()) {
                users.add(mapUser(resultSet));
            }
        }

        return users;
    }

    public List<AppUser> findByRoleId(int roleId) throws SQLException {
        String sql = "SELECT id, role_id, first_name, last_name, middle_name FROM app_user WHERE role_id = ? ORDER BY id";
        List<AppUser> users = new ArrayList<>();

        try (
                Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)
        ) {
            statement.setInt(1, roleId);

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    users.add(mapUser(resultSet));
                }
            }
        }

        return users;
    }

    public AppUser save(int roleId, String firstName, String lastName, String middleName) throws SQLException {
        String sql = "INSERT INTO app_user (role_id, first_name, last_name, middle_name) VALUES (?, ?, ?, ?) "
                + "RETURNING id, role_id, first_name, last_name, middle_name";

        try (
                Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)
        ) {
            statement.setInt(1, roleId);
            statement.setString(2, firstName);
            statement.setString(3, lastName);
            statement.setString(4, middleName);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return mapUser(resultSet);
                }
            }
        }

        return null;
    }

    public AppUser update(int id, int roleId, String firstName, String lastName, String middleName) throws SQLException {
        String sql = "UPDATE app_user SET role_id = ?, first_name = ?, last_name = ?, middle_name = ? WHERE id = ? "
                + "RETURNING id, role_id, first_name, last_name, middle_name";

        try (
                Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)
        ) {
            statement.setInt(1, roleId);
            statement.setString(2, firstName);
            statement.setString(3, lastName);
            statement.setString(4, middleName);
            statement.setInt(5, id);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return mapUser(resultSet);
                }
            }
        }

        return null;
    }

    public boolean hasOpenRequestsToApprove(int userId) throws SQLException {
        String sql = "SELECT 1 FROM request WHERE recipient_id = ? AND status IN ('NEW', 'IN_PROGRESS') LIMIT 1";

        try (
                Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)
        ) {
            statement.setInt(1, userId);

            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        }
    }

    public boolean deleteById(int id) throws SQLException {
        String sql = "DELETE FROM app_user WHERE id = ?";

        try (
                Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)
        ) {
            statement.setInt(1, id);
            return statement.executeUpdate() > 0;
        }
    }

    private AppUser mapUser(ResultSet resultSet) throws SQLException {
        return new AppUser(
                resultSet.getInt("id"),
                resultSet.getInt("role_id"),
                resultSet.getString("first_name"),
                resultSet.getString("last_name"),
                resultSet.getString("middle_name")
        );
    }
}
