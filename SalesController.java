package com.spareparts.controllers;

import com.spareparts.config.DatabaseConnection;
import com.spareparts.models.Product;
import com.spareparts.utils.InvoicePrinter;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;

public class SalesController {

    @FXML private TextField searchField;
    @FXML private TextField qtyField;
    @FXML private Button btnAddToInvoice;
    
    @FXML private TableView<Product> invoiceTable;
    @FXML private TableColumn<Product, String> colOem;
    @FXML private TableColumn<Product, String> colName;
    @FXML private TableColumn<Product, Integer> colStock; // ربط المعرف لعمود المخزون الجديد
    @FXML private TableColumn<Product, Double> colPrice;
    @FXML private TableColumn<Product, Integer> colQty;
    @FXML private TableColumn<Product, Double> colTotal;
    
    @FXML private Label lblTotalAmount;
    @FXML private Button btnPayCash;
    @FXML private Button btnPayCredit;

    private final ObservableList<Product> invoiceItems = FXCollections.observableArrayList();

    @FXML
    public void initialize() {
        if (colOem != null) colOem.setCellValueFactory(new PropertyValueFactory<>("oemReference"));
        if (colName != null) colName.setCellValueFactory(new PropertyValueFactory<>("name"));
        if (colStock != null) colStock.setCellValueFactory(new PropertyValueFactory<>("stockAvailable")); // تفعيل عمود المخزون
        if (colPrice != null) colPrice.setCellValueFactory(new PropertyValueFactory<>("price"));
        if (colQty != null) colQty.setCellValueFactory(new PropertyValueFactory<>("quantity"));
        if (colTotal != null) colTotal.setCellValueFactory(new PropertyValueFactory<>("total"));

        if (invoiceTable != null) {
            invoiceTable.setItems(invoiceItems);
        }
        
        if (btnAddToInvoice != null) {
            btnAddToInvoice.setOnAction(event -> handleAddToInvoice());
        }
        
        if (btnPayCash != null) btnPayCash.setOnAction(event -> processPayment("CASH"));
        if (btnPayCredit != null) btnPayCredit.setOnAction(event -> processPayment("CREDIT"));
    }

    private void handleAddToInvoice() {
        String searchKey = searchField.getText().trim();
        String qtyText = qtyField.getText().trim();

        if (searchKey.isEmpty()) {
            showAlert("تنبيه", "يرجى إدخال رقم القطعة (OEM) أو اسم السلعة للبحث!");
            return;
        }

        int inputQty = 1;
        try {
            inputQty = Integer.parseInt(qtyText);
            if (inputQty <= 0) throw new NumberFormatException();
        } catch (NumberFormatException e) {
            showAlert("خطأ في الكمية", "يرجى إدخال كمية صحيحة أكبر من الصفر!");
            return;
        }

        String sql = "SELECT * FROM products WHERE oem_reference = ? OR name LIKE ?";
        
        try (Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {
            
            stmt.setString(1, searchKey);
            stmt.setString(2, "%" + searchKey + "%");
            
            try (ResultSet rs = stmt.executeQuery()) {
                if (rs.next()) {
                    String oem = rs.getString("oem_reference");
                    String name = rs.getString("name");
                    double price = rs.getDouble("sale_price");
                    int stockQty = rs.getInt("quantity"); // قراءة المخزون الفعلي من جافا ومسند لقاعدة البيانات

                    if (stockQty < inputQty) {
                        showAlert("نقص في المخزن", "الكمية المطلوبة غير متوفرة! المتاح حالياً في المخزن: " + stockQty);
                        return;
                    }

                    // تمرير كمية المخزن المتاحة (stockQty) إلى كائن السلعة المضافة
                    Product item = new Product(oem, name, price, inputQty, stockQty);
                    invoiceItems.add(item);
                    updateTotalAmount();
                    
                    searchField.clear();
                    qtyField.setText("1");
                    
                } else {
                    showAlert("لم يتم العثور على القطعة", "هذه القطعة غير موجودة في المخزن حالياً.");
                }
            }
        } catch (Exception e) {
            System.err.println("خطأ أثناء البحث في المخزن: " + e.getMessage());
        }
    }

    private void updateTotalAmount() {
        double totalSum = 0;
        for (Product item : invoiceItems) {
            totalSum += item.getTotal();
        }
        lblTotalAmount.setText(String.format("%.2f د.ج", totalSum));
    }

    private void processPayment(String type) {
        if (invoiceItems.isEmpty()) {
            showAlert("تنبيه", "لا توجد أي مواد مضافة في الفاتورة لإتمام العملية!");
            return;
        }

        double totalSum = 0;
        for (Product item : invoiceItems) {
            totalSum += item.getTotal();
        }

        String insertInvoiceSQL = "INSERT INTO invoices (customer_name, total_amount, payment_type) VALUES (?, ?, ?)";
        String insertDetailsSQL = "INSERT INTO invoice_details (invoice_id, product_id, qty_sold, unit_price) VALUES (?, (SELECT id FROM products WHERE oem_reference = ?), ?, ?)";
        String updateStockSQL = "UPDATE products SET quantity = quantity - ? WHERE oem_reference = ?";

        Connection conn = null;
        try {
            conn = DatabaseConnection.getConnection();
            conn.setAutoCommit(false); 

            int generatedInvoiceId = 0;
            try (PreparedStatement stmtInvoice = conn.prepareStatement(insertInvoiceSQL, Statement.RETURN_GENERATED_KEYS)) {
                stmtInvoice.setString(1, "زبون عادي");
                stmtInvoice.setDouble(2, totalSum);
                stmtInvoice.setString(3, type);
                stmtInvoice.executeUpdate();

                try (ResultSet rs = stmtInvoice.getGeneratedKeys()) {
                    if (rs.next()) {
                        generatedInvoiceId = rs.getInt(1);
                    }
                }
            }

            try (PreparedStatement stmtDetails = conn.prepareStatement(insertDetailsSQL);
                 PreparedStatement stmtStock = conn.prepareStatement(updateStockSQL)) {

                for (Product item : invoiceItems) {
                    stmtDetails.setInt(1, generatedInvoiceId);
                    stmtDetails.setString(2, item.getOemReference());
                    stmtDetails.setInt(3, item.getQuantity());
                    stmtDetails.setDouble(4, item.getPrice());
                    stmtDetails.addBatch();

                    stmtStock.setInt(1, item.getQuantity());
                    stmtStock.setString(2, item.getOemReference());
                    stmtStock.addBatch();
                }

                stmtDetails.executeBatch();
                stmtStock.executeBatch();
            }

            conn.commit();
            conn.setAutoCommit(true);

            InvoicePrinter.printInvoice(generatedInvoiceId, "زبون عادي", invoiceItems, totalSum);

            Alert alert = new Alert(Alert.AlertType.INFORMATION);
            alert.setTitle("نجاح العملية");
            alert.setHeaderText(null);
            alert.setContentText("تم تسجيل الفاتورة رقم (" + generatedInvoiceId + ") بنجاح.");
            alert.showAndWait();

            invoiceItems.clear();
            lblTotalAmount.setText("0.00 د.ج");

        } catch (Exception e) {
            try {
                if (conn != null) conn.rollback();
            } catch (Exception ex) {
                ex.printStackTrace();
            }
            e.printStackTrace();
            showAlert("خطأ برميجي", "فشلت العملية! تأكد من اتصال قاعدة البيانات.");
        }
    }

    private void showAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.WARNING);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    @FXML
    private void handleBackToDashboard(javafx.event.ActionEvent event) {
        javafx.stage.Stage stage = (javafx.stage.Stage) ((javafx.scene.Node) event.getSource()).getScene().getWindow();
        stage.close();
    }
}
