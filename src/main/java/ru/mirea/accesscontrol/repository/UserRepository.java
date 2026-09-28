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
        String sql = "SELECT id, role_id, fio FROM app_user WHERE id = ?";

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
        String sql = "SELECT id, role_id, fio FROM app_user ORDER BY id";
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
        String sql = "SELECT id, role_id, fio FROM app_user WHERE role_id = ? ORDER BY id";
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

    public AppUser save(int roleId, String fullName) throws SQLException {
        String sql = "INSERT INTO app_user (role_id, fio) VALUES (?, ?) RETURNING id, role_id, fio";

        try (
                Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)
        ) {
            statement.setInt(1, roleId);
            statement.setString(2, fullName);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return mapUser(resultSet);
                }
            }
        }

        return null;
    }

    public AppUser update(int id, int roleId, String fullName) throws SQLException {
        String sql = "UPDATE app_user SET role_id = ?, fio = ? WHERE id = ? RETURNING id, role_id, fio";

        try (
                Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)
        ) {
            statement.setInt(1, roleId);
            statement.setString(2, fullName);
            statement.setInt(3, id);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return mapUser(resultSet);
                }
            }
        }

        return null;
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
                resultSet.getString("fio")
        );
    }
}
