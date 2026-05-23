package com.spareparts.utils;

import com.spareparts.config.DatabaseConnection;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import javafx.scene.control.Alert;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;


public class ExcelService {

        // 1. دالة التصدير المحدثة للحفظ على سطح المكتب تلقائياً
    public static void exportToExcel(Stage stage) {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("حفظ مخزن قطع الغيار");
        
        // الحصول على مسار مجلد المستخدم الحالي (مثال: C:\Users\Pc 2027)
        String userHome = System.getProperty("user.home");
        // دمج المسار للوصول إلى سطح المكتب مباشرة
        File desktopDir = new File(userHome, "Desktop");
        
        // التحقق من وجود المجلد ثم توجيه مستعرض الحفظ إليه افتراضياً
        if (desktopDir.exists() && desktopDir.isDirectory()) {
            fileChooser.setInitialDirectory(desktopDir);
        }
        
        // تضمين التاريخ والوقت في الاسم الافتراضي كما طلبنا سابقاً
        LocalDateTime currentDateTime = LocalDateTime.now();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd_HH-mm");
        String formattedDate = currentDateTime.format(formatter);
        fileChooser.setInitialFileName("P_Auto_Stock_" + formattedDate + ".xlsx");
        
        fileChooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Excel Files", "*.xlsx"));
        File file = fileChooser.showSaveDialog(stage);

        if (file == null) return;
        
        // ... (باقي الكود القديم للدالة تحت هذا السطر يبقى كما هو دون أي تغيير) ...


        try (Workbook workbook = new XSSFWorkbook();
             Connection conn = DatabaseConnection.getConnection()) {

            Sheet sheet = workbook.createSheet("المخزن الحالي");
            sheet.setRightToLeft(true); // التوافق مع اللغة العربية

            // تصميم ستايل رأس الجدول
            Font headerFont = workbook.createFont();
            headerFont.setBold(true);
            headerFont.setColor(IndexedColors.WHITE.getIndex());
            
            CellStyle headerStyle = workbook.createCellStyle();
            headerStyle.setFont(headerFont);
            headerStyle.setFillForegroundColor(IndexedColors.DARK_BLUE.getIndex()); 
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
            headerStyle.setAlignment(HorizontalAlignment.CENTER);

            String[] columns = {"رقم القطعة التلقائي", "الرقم المصنعي (OEM)", "اسم قطعة الغيار", "الماركة/الشركة", "السيارات المتوافقة", "سعر الشراء", "سعر البيع", "الكمية بالمخزن"};
            Row headerRow = sheet.createRow(0);
            for (int i = 0; i < columns.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(columns[i]);
                cell.setCellStyle(headerStyle);
            }

            String sql = "SELECT * FROM products";
            PreparedStatement stmt = conn.prepareStatement(sql);
            ResultSet rs = stmt.executeQuery();

            int rowNum = 1;
            while (rs.next()) {
                Row row = sheet.createRow(rowNum++);
                row.createCell(0).setCellValue(rs.getInt("id"));
                row.createCell(1).setCellValue(rs.getString("oem_reference"));
                row.createCell(2).setCellValue(rs.getString("name"));
                row.createCell(3).setCellValue(rs.getString("brand"));
                row.createCell(4).setCellValue(rs.getString("compatible_cars"));
                row.createCell(5).setCellValue(rs.getDouble("purchase_price"));
                row.createCell(6).setCellValue(rs.getDouble("sale_price"));
                row.createCell(7).setCellValue(rs.getInt("quantity"));
            }

            for (int i = 0; i < columns.length; i++) {
                sheet.autoSizeColumn(i);
            }

            // كتابة وحفظ الملف الفعلي في الهارد ديسك
            try (FileOutputStream fileOut = new FileOutputStream(file)) {
                workbook.write(fileOut);
                
                // عرض رسالة نجاح منبثقة للمستخدم للتأكيد
                showNotification("نجاح التصدير", "تم حفظ بيانات المخزن في ملف Excel بنجاح!", Alert.AlertType.INFORMATION);
            }

        } catch (Exception e) {
            e.printStackTrace();
            showNotification("خطأ في التصدير", "فشل حفظ الملف: " + e.getMessage(), Alert.AlertType.ERROR);
        }
    }

    // 2. دالة استيراد المنتجات من ملف إكسل منظم
    public static void importFromExcel(Stage stage) {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("اختر ملف إكسل لاستيراد المنتجات");
        fileChooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("Excel Files", "*.xlsx"));
        File file = fileChooser.showOpenDialog(stage);

        if (file == null) return;

        String sql = "INSERT INTO products (oem_reference, name, brand, compatible_cars, purchase_price, sale_price, quantity) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?) ON DUPLICATE KEY UPDATE quantity = quantity + VALUES(quantity)";

        try (FileInputStream fis = new FileInputStream(file);
             Workbook workbook = new XSSFWorkbook(fis);
             Connection conn = DatabaseConnection.getConnection();
             PreparedStatement stmt = conn.prepareStatement(sql)) {

            Sheet sheet = workbook.getSheetAt(0);
            
            for (int i = 1; i <= sheet.getLastRowNum(); i++) {
                Row row = sheet.getRow(i);
                if (row == null) continue;

                stmt.setString(1, row.getCell(1).getStringCellValue()); 
                stmt.setString(2, row.getCell(2).getStringCellValue()); 
                stmt.setString(3, row.getCell(3).getStringCellValue()); 
                stmt.setString(4, row.getCell(4).getStringCellValue()); 
                stmt.setDouble(5, row.getCell(5).getNumericCellValue()); 
                stmt.setDouble(6, row.getCell(6).getNumericCellValue()); 
                stmt.setInt(7, (int) row.getCell(7).getNumericCellValue()); 

                stmt.addBatch(); 
            }

            stmt.executeBatch(); 
            showNotification("نجاح الاستيراد", "تم استيراد كافة المنتجات وتحديث كميات المخزن بنجاح!", Alert.AlertType.INFORMATION);

        } catch (Exception e) {
            e.printStackTrace();
            showNotification("خطأ في الاستيراد", "فشل الاستيراد، تأكد من مطابقة ترتيب أعمدة ملف الإكسل.", Alert.AlertType.ERROR);
        }
    }

    // أداة مساعدة لإظهار الإشعارات المرئية للمستخدم
    private static void showNotification(String title, String content, Alert.AlertType type) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }
}
