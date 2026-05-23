package com.spareparts.config;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class DatabaseConnection {
    private static Connection connection = null;
    private static final String URL = "jdbc:mysql://localhost:3306/p_auto_db?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true";

    private static final String USER = "root";
    // تم تصحيح كلمة المرور هنا لتطابق السيرفر الخاص بك وتختفي رسالة رفض الدخول
    private static final String PASSWORD = ""; 

    public static Connection getConnection() throws SQLException {
        if (connection == null || connection.isClosed()) {
            try {
                Class.forName("com.mysql.cj.jdbc.Driver");
                connection = DriverManager.getConnection(URL, USER, PASSWORD);
            } catch (ClassNotFoundException e) {
                System.err.println("لم يتم العثور على مفسر MySQL: " + e.getMessage());
            }
        }
        return connection;
    }
}
