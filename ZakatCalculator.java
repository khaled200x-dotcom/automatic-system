package com.spareparts.utils;

import com.spareparts.config.DatabaseConnection;
import java.sql.Connection;
import java.sql.ResultSet;
import java.sql.Statement;

public class ZakatCalculator {
    public static double calculateZakat() {
        double totalStockValue = 0;
        String query = "SELECT SUM(purchase_price * quantity) FROM products";
        
        try (Connection conn = DatabaseConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(query)) {
            
            if (rs.next()) {
                totalStockValue = rs.getDouble(1);
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return totalStockValue * 0.025;
    }
}
