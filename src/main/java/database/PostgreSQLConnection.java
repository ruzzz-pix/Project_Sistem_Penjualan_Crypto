package main.java.database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class PostgreSQLConnection {
    private static final String URL = "jdbc:postgresql://localhost:5432/Projectuas";
    private static final String USER = "fairuz";
    private static final String PASSWORD = "fairuz30";

    public static Connection getConnection() throws SQLException {
        try {
            Class.forName("org.postgresql.Driver");
        } catch (ClassNotFoundException e) {
            throw new SQLException("Driver PostgreSQL (postgresql-42.7.14.jar) belum ditambahkan ke Referenced Libraries", e);
        }
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }
}
