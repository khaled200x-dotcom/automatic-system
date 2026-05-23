package com.spareparts.models;

public class Product {
    private String oemReference;
    private String name;
    private double price;
    private int quantity; // الكمية المطلوبة بالفاتورة
    private double total;
    private int stockAvailable; // الخاصية الجديدة للمخزون المتوفر

    public Product(String oemReference, String name, double price, int quantity, int stockAvailable) {
        this.oemReference = oemReference;
        this.name = name;
        this.price = price;
        this.quantity = quantity;
        this.total = price * quantity;
        this.stockAvailable = stockAvailable;
    }

    // الـ Getters القياسية بالكامل
    public String getOemReference() { return oemReference; }
    public String getName() { return name; }
    public double getPrice() { return price; }
    public int getQuantity() { return quantity; }
    public double getTotal() { return total; }
    public int getStockAvailable() { return stockAvailable; } // Getter العمود الجديد

    public void setOemReference(String oemReference) { this.oemReference = oemReference; }
    public void setName(String name) { this.name = name; }
    public void setPrice(double price) { this.price = price; }
    public void setQuantity(int quantity) { this.quantity = quantity; }
    public void setTotal(double total) { this.total = total; }
    public void setStockAvailable(int stockAvailable) { this.stockAvailable = stockAvailable; }
}
