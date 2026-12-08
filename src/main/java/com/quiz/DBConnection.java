package com.quiz;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DBConnection {

    private static final String URL =
            System.getenv().getOrDefault("QUIZ_DB_URL", "jdbc:mysql://localhost:3306/quiz_management");

    private static final String USER = System.getenv().getOrDefault("QUIZ_DB_USER", "root");
    private static final String PASSWORD = System.getenv().getOrDefault("QUIZ_DB_PASSWORD", "");

    public static Connection getConnection() throws SQLException {
        // Tomcat may initialize JDBC before scanning the web application's driver JAR.
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException ex) {
            throw new SQLException("MySQL Connector/J is missing from the runtime classpath", ex);
        }
        return DriverManager.getConnection(URL, USER, PASSWORD);
    }
}