package com.spareparts.controllers;

import com.spareparts.config.DatabaseConnection;
import com.spareparts.utils.ExcelService;
import javafx.fxml.FXML;
import javafx.scene.chart.BarChart;
import javafx.scene.chart.XYChart;
import javafx.scene.control.Label;
import javafx.scene.control.Button;
import javafx.stage.Stage;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import javafx.event.ActionEvent;

public class DashboardController {

    @FXML private Label txtTodaySales;
    @FXML private Label txtTotalDebts;
    @FXML private Label txtZakatEstimate;
    @FXML private BarChart<String, Number> salesChart;
    
    @FXML private Button btnOpenSales;
    @FXML private Button btnExportExcel;
    @FXML private Button btnImportExcel;

    @FXML
    public void initialize() {
        loadStatistics();
        loadChartData();
        setupExcelButtons();
        
        // ربط يدوي حتمي ومؤمن 100% لزر المبيعات ليعمل حتى لو تجمد ملف الـ FXML
        if (btnOpenSales != null) {
            btnOpenSales.setOnAction(event -> openSalesWindow(event));
            System.out.println("تم ربط وتأمين زر شاشة المبيعات بنجاح في الخلفية!");
        }
    }


    private void setupExcelButtons() {
        if (btnExportExcel != null) {
            btnExportExcel.setOnAction(event -> {
                Stage currentStage = (Stage) btnExportExcel.getScene().getWindow();
                ExcelService.exportToExcel(currentStage);
            });
        }

        if (btnImportExcel != null) {
            btnImportExcel.setOnAction(event -> {
                Stage currentStage = (Stage) btnImportExcel.getScene().getWindow();
                ExcelService.importFromExcel(currentStage);
                loadStatistics();
                loadChartData();
            });
        }
    }

    @FXML
    public void openSalesWindow(ActionEvent event) {
        try {
            javafx.fxml.FXMLLoader loader = new javafx.fxml.FXMLLoader(getClass().getResource("/com/spareparts/views/SalesView.fxml"));
            javafx.scene.Parent root = loader.load();
            
            javafx.stage.Stage salesStage = new javafx.stage.Stage();
            salesStage.setTitle("شاشة المبيعات والفواتير - P Auto");
            salesStage.setScene(new javafx.scene.Scene(root));
            
            salesStage.initModality(javafx.stage.Modality.APPLICATION_MODAL); 
            salesStage.setMaximized(true); 
            salesStage.showAndWait();
            
            loadStatistics();
            loadChartData();
            
        } catch (Exception e) {
            System.err.println("خطأ أثناء فتح شاشة المبيعات: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void loadStatistics() {
        try (Connection conn = DatabaseConnection.getConnection()) {
            String sqlSales = "SELECT COALESCE(SUM(total_amount), 0) FROM invoices WHERE DATE(invoice_date) = CURDATE()";
            try (PreparedStatement stmtSales = conn.prepareStatement(sqlSales);
                 ResultSet rsSales = stmtSales.executeQuery()) {
                if (rsSales.next()) {
                    txtTodaySales.setText(String.format("%.2f د.ج", rsSales.getDouble(1)));
                }
            }

            String sqlDebts = "SELECT COALESCE(SUM(remaining_amount), 0) FROM customer_debts WHERE status = 'UNPAID'";
            try (PreparedStatement stmtDebts = conn.prepareStatement(sqlDebts);
                 ResultSet rsDebts = stmtDebts.executeQuery()) {
                if (rsDebts.next()) {
                    txtTotalDebts.setText(String.format("%.2f د.ج", rsDebts.getDouble(1)));
                }
            }
            
            String sqlZakat = "SELECT COALESCE((SUM(quantity * purchase_price) * 0.025), 0) FROM products";
            try (PreparedStatement stmtZakat = conn.prepareStatement(sqlZakat);
                 ResultSet rsZakat = stmtZakat.executeQuery()) {
                if (rsZakat.next()) {
                    txtZakatEstimate.setText(String.format("%.2f د.ج", rsZakat.getDouble(1)));
                }
            }
        } catch (Exception e) {
            System.err.println("خطأ أثناء جلب الإحصائيات: " + e.getMessage());
        }
    }

    private void loadChartData() {
        XYChart.Series<String, Number> series = new XYChart.Series<>();
        series.setName("المبيعات باليوم");

        String sql = "SELECT DAYNAME(invoice_date), SUM(total_amount) FROM invoices " +
                     "WHERE invoice_date >= DATE_SUB(CURDATE(), INTERVAL 7 DAY) " +
                     "GROUP BY DAYNAME(invoice_date)";
                     
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql);
             ResultSet rs = stmt.executeQuery()) {
             
            while (rs.next()) {
                series.getData().add(new XYChart.Data<>(rs.getString(1), rs.getDouble(2)));
            }
            if (salesChart != null) {
                salesChart.getData().clear();
                salesChart.getData().add(series);
            }
        } catch (Exception e) {
            System.err.println("خطأ أثناء تحميل مخطط البيانات: " + e.getMessage());
        }
    }
}
