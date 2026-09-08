package org.example.accesscontrol;

import org.example.accesscontrol.util.DatabaseConnection;

import java.sql.Connection;

public class Main {
    public static void main(String[] args) {
        try (Connection connection = DatabaseConnection.getConnection()) {
            System.out.println("Database connected!");
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}