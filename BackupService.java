package com.spareparts.utils;

import java.io.File;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

public class BackupService {
    public static void createBackup(Stage stage) {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("حفظ نسخة احتياطية");
        fileChooser.getExtensionFilters().add(new FileChooser.ExtensionFilter("SQL Files", "*.sql"));
        File file = fileChooser.showSaveDialog(stage);

        if (file == null) return;

        try {
            String dbName = "p_auto_db";
            String dbUser = "root";
            String dbPass = "tahraoui";
            String executeCmd = "mysqldump -u " + dbUser + " -p" + dbPass + " " + dbName + " -r " + file.getAbsolutePath();
            
            Process runtimeProcess = Runtime.getRuntime().exec(executeCmd);
            int processComplete = runtimeProcess.waitFor();

            if (processComplete == 0) {
                System.out.println("تم إنشاء النسخة الاحتياطية بنجاح!");
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
