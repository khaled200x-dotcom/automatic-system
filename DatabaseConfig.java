package com.spareparts.config;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;

public class DatabaseConfig {
    private static final String SERVER_URL = "jdbc:mysql://localhost:3306/?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true";
    private static final String DB_URL = "jdbc:mysql://localhost:3306/p_auto_db?useSSL=false&serverTimezone=UTC&allowPublicKeyRetrieval=true";

    private static final String USER = "root";
    private static final String PASSWORD = ""; // تأكد من كتابة كلمة مرور الباسورد الخاصة بـ MySQL هنا

    // هذه هي الدالة التي يبحث عنها ملف MainApp.java وسيجدها الآن بنجاح
    public static void initializeDatabase() {
        try {
            // تحميل الدريفر الخاص بـ MySQL
            Class.forName("com.mysql.cj.jdbc.Driver");
            
            // 1. الاتصال بالسيرفر لإنشاء قاعدة البيانات إن لم تكن موجودة
            try (Connection serverConn = DriverManager.getConnection(SERVER_URL, USER, PASSWORD);
                 Statement stmt = serverConn.createStatement()) {
                stmt.executeUpdate("CREATE DATABASE IF NOT EXISTS p_auto_db CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci");
            }
            
            // 2. فتح اتصال داخل القاعدة لإنشاء الجداول الخمسة للبرنامج
            try (Connection conn = DriverManager.getConnection(DB_URL, USER, PASSWORD);
                 Statement dbStmt = conn.createStatement()) {
                
                // إنشاء جدول إعدادات البائع
                dbStmt.executeUpdate("CREATE TABLE IF NOT EXISTS seller_settings (" +
                        "id INT PRIMARY KEY AUTO_INCREMENT, shop_name VARCHAR(150) NOT NULL, " +
                        "address TEXT, phone VARCHAR(50), tax_number VARCHAR(100), logo_path VARCHAR(255)) ENGINE=InnoDB");

                // إنشاء جدول قطع الغيار (المخزن)
                dbStmt.executeUpdate("CREATE TABLE IF NOT EXISTS products (" +
                        "id INT AUTO_INCREMENT PRIMARY KEY, oem_reference VARCHAR(100) UNIQUE NOT NULL, " +
                        "name VARCHAR(200) NOT NULL, brand VARCHAR(100), compatible_cars TEXT, " +
                        "purchase_price DOUBLE NOT NULL, sale_price DOUBLE NOT NULL, quantity INT NOT NULL DEFAULT 0) ENGINE=InnoDB");

                // إنشاء جدول الفواتير
                dbStmt.executeUpdate("CREATE TABLE IF NOT EXISTS invoices (" +
                        "id INT AUTO_INCREMENT PRIMARY KEY, invoice_date TIMESTAMP DEFAULT CURRENT_TIMESTAMP, " +
                        "customer_name VARCHAR(150) DEFAULT 'زبون عادي', total_amount DOUBLE NOT NULL, " +
                        "payment_type ENUM('CASH', 'CREDIT') DEFAULT 'CASH') ENGINE=InnoDB");

                // إنشاء جدول تفاصيل الفواتير
                dbStmt.executeUpdate("CREATE TABLE IF NOT EXISTS invoice_details (" +
                        "id INT AUTO_INCREMENT PRIMARY KEY, invoice_id INT, product_id INT, " +
                        "qty_sold INT NOT NULL, unit_price DOUBLE NOT NULL, " +
                        "FOREIGN KEY (invoice_id) REFERENCES invoices(id) ON DELETE CASCADE, " +
                        "FOREIGN KEY (product_id) REFERENCES products(id)) ENGINE=InnoDB");

                // إنشاء جدول الديون والعملاء
                dbStmt.executeUpdate("CREATE TABLE IF NOT EXISTS customer_debts (" +
                        "id INT AUTO_INCREMENT PRIMARY KEY, customer_name VARCHAR(150) NOT NULL, " +
                        "invoice_id INT, total_debt DOUBLE NOT NULL, paid_amount DOUBLE DEFAULT 0, " +
                        "remaining_amount DOUBLE GENERATED ALWAYS AS (total_debt - paid_amount) STORED, " +
                        "status ENUM('PAID', 'UNPAID') DEFAULT 'UNPAID', " +
                        "FOREIGN KEY (invoice_id) REFERENCES invoices(id) ON DELETE CASCADE) ENGINE=InnoDB");
                // ضع هذا الكود أسفل كود إدخال بيانات البائع (seller_settings) وقبل قوس إغلاق الدالة
                var rsProducts = dbStmt.executeQuery("SELECT COUNT(*) FROM products");
                if (rsProducts.next() && rsProducts.getInt(1) == 0) {
                    dbStmt.executeUpdate("INSERT INTO products (oem_reference, name, brand, compatible_cars, purchase_price, sale_price, quantity) VALUES " +
                            "('OEM-7711', 'ممتص صدمات أمامي (Amortisseur)', 'Monroe', 'Renault Clio 4', 4500.0, 6200.0, 15), " +
                            "('OEM-8822', 'طقم فرامل أمامي (Plaquettes de frein)', 'Bosch', 'Golf 7 / Leon', 2800.0, 3900.0, 25), " +
                            "('OEM-9933', 'فلتر زيت المحرك (Filtre à huile)', 'Purflux', 'Peugeot 207 / 308 Hdi', 650.0, 950.0, 50), " +
                            "('OEM-5544', 'شمعات الإشعال (Bougies d\'allumage)', 'NGK', 'Hyundai Accent / Kia Rio', 1200.0, 1800.0, 40)");
                    System.out.println("تمت إضافة المنتجات التجريبية بنجاح لفحص شاشة المبيعات!");
                }

                // إدخال بيانات بائع افتراضية تظهر آلياً بالفواتير إذا كان الجدول فارغاً
                var rs = dbStmt.executeQuery("SELECT COUNT(*) FROM seller_settings");
                if (rs.next() && rs.getInt(1) == 0) {
                    dbStmt.executeUpdate("INSERT INTO seller_settings (shop_name, address, phone, tax_number) " +
                            "VALUES ('محل P Auto لقطع الغيار', 'الجزائر، الشلف', '0555123456', 'AI-99882211')");
                }
                System.out.println("تمت تهيئة قاعدة البيانات بنجاح، وتم توفير دالة initializeDatabase للمشروع!");
            }
        } catch (ClassNotFoundException e) {
            System.err.println("لم يتم العثور على مفسر MySQL Connector: " + e.getMessage());
        } catch (SQLException e) {
            System.err.println("خطأ في تنفيذ استعلامات SQL: " + e.getMessage());
        }
    }
}
