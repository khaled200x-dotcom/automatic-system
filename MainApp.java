package com.spareparts;

import com.spareparts.config.DatabaseConfig;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class MainApp extends Application {

    @Override
    public void start(Stage primaryStage) {
        try {
            // تهيئة قاعدة البيانات والجداول آلياً في الخلفية
            DatabaseConfig.initializeDatabase();
            
            // تحميل واجهة الداشبورد الرسمية من مجلد الموارد
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/spareparts/views/Dashboard.fxml"));
            Parent root = loader.load();
            
            Scene scene = new Scene(root);
            primaryStage.setTitle("نظام P Auto لإدارة قطع غيار السيارات");
            primaryStage.setScene(scene);
            primaryStage.setMaximized(true); // فتح البرنامج بكامل الشاشة تلقائياً
            primaryStage.show();
            
        } catch(Exception e) {
            System.err.println("خطأ أثناء تحميل الواجهة الرسومية: " + e.getMessage());
            e.printStackTrace();
        }
    }

    public static void main(String[] args) {
        // تشغيل JavaFX القياسي
        launch(args);
    }
}
