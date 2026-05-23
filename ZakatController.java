package com.spareparts.controllers;

import com.spareparts.utils.ZakatCalculator;
import javafx.fxml.FXML;
import javafx.scene.control.Label;

public class ZakatController {

    @FXML private Label lblZakatAmount;

    @FXML
    public void initialize() {
        handleCalculate();
    }

    @FXML
    private void handleCalculate() {
        double zakat = ZakatCalculator.calculateZakat();
        lblZakatAmount.setText(String.format("%,.2f د.ج", zakat));
    }
}
