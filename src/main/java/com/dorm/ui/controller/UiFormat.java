package com.dorm.ui.controller;

import com.dorm.model.enums.InvoiceStatus;
import com.dorm.model.enums.RequestStatus;

import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;

import java.sql.Timestamp;
import java.text.NumberFormat;
import java.time.format.DateTimeFormatter;
import java.util.Locale;

// formatting and cell color helpers shared by ui controller
public class UiFormat {

    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm");

    public static String money(long amount) {
        return NumberFormat.getNumberInstance(Locale.US).format(amount);
    }

    public static String timestamp(Timestamp ts) {
        if (ts == null) {
            return "-";
        }
        return ts.toLocalDateTime().format(TIME_FMT);
    }

    // Colors RESOLVED in green and PENDING / PROCESSING in red
    public static <T> void applyRequestStatusCell(TableColumn<T, String> column) {
        column.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(item);
                    if (RequestStatus.RESOLVED.name().equals(item)) {
                        setStyle("-fx-text-fill: #2E7D32; -fx-font-weight: bold;");
                    } else {
                        setStyle("-fx-text-fill: #C62828; -fx-font-weight: bold;");
                    }
                }
            }
        });
    }

    // Colors PAID in green and UNPAID in red
    public static <T> void applyInvoiceStatusCell(TableColumn<T, String> column) {
        column.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setText(null);
                    setStyle("");
                } else {
                    setText(item);
                    if (InvoiceStatus.PAID.name().equals(item)) {
                        setStyle("-fx-text-fill: #2E7D32; -fx-font-weight: bold;");
                    } else {
                        setStyle("-fx-text-fill: #C62828; -fx-font-weight: bold;");
                    }
                }
            }
        });
    }
}
