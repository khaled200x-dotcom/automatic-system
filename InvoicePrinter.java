package com.spareparts.utils;

import com.spareparts.models.Product;
import javafx.collections.ObservableList;
import java.io.FileWriter;
import java.io.PrintWriter;

public class InvoicePrinter {
    public static void printInvoice(int invoiceId, String customer, ObservableList<Product> items, double total) {
        try (FileWriter fw = new FileWriter("invoice_" + invoiceId + ".txt");
             PrintWriter pw = new PrintWriter(fw)) {
             
            pw.println("========================================");
            pw.println("         محل P Auto لقطع الغيار         ");
            pw.println("========================================");
            pw.println("رقم الفاتورة: " + invoiceId);
            pw.println("الزبون: " + customer);
            pw.println("----------------------------------------");
            pw.printf("%-20s %-5s %-10s\n", "المادة", "الكمية", "السعر");
            pw.println("----------------------------------------");
            
            for (Product item : items) {
                pw.printf("%-20s %-5d %-10.2f\n", item.getName(), item.getQuantity(), item.getPrice());
            }
            
            pw.println("----------------------------------------");
            pw.printf("الإجمالي النهائي: %.2f د.ج\n", total);
            pw.println("========================================");
            
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}
