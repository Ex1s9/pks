package org.example.accesscontrol.repository;

import org.example.accesscontrol.model.Role;
import org.example.accesscontrol.util.DatabaseConnection;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class RoleRepository {

    public static Role findById(int id) throws SQLException {

        String sql = "SELECT id, name FROM Role WHERE id = ?";

        try (
                Connection connection = DatabaseConnection.getConnection();
                PreparedStatement statement = connection.prepareStatement(sql)
        ) {

            statement.setInt(1, id);

            try (ResultSet resultSet = statement.executeQuery()) {

                if (resultSet.next()) {
                    int roleId = resultSet.getInt("id");
                    String name = resultSet.getString("name");

                    return new Role(roleId, name);
                }
            }
        }

        return null;
    }
}