package com.dorm.ui.controller;

import com.dorm.exception.ServiceException;
import com.dorm.model.Account;
import com.dorm.model.Invoice;
import com.dorm.model.Student;
import com.dorm.model.enums.InvoiceStatus;
import com.dorm.service.AuthService;
import com.dorm.service.InvoiceService;
import com.dorm.service.impl.AuthServiceImpl;
import com.dorm.service.impl.InvoiceServiceImpl;
import com.dorm.util.Session;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableCell;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class StudentPaymentController implements Refreshable {

    @FXML private Label unpaidCountBadge;
    @FXML private TableView<Invoice> unpaidInvoicesTable;
    @FXML private TableColumn<Invoice, String> colUnpaidId;
    @FXML private TableColumn<Invoice, String> colUnpaidTitle;
    @FXML private TableColumn<Invoice, String> colUnpaidFee;
    @FXML private TableColumn<Invoice, String> colUnpaidStatus;
    @FXML private TableColumn<Invoice, String> colUnpaidAction;

    @FXML private Label totalUnpaidAmountLabel;
    @FXML private Label paymentStatusLabel;
    @FXML private Button paySelectedInvoiceBtn;

    @FXML private TableView<Invoice> paidInvoicesTable;
    @FXML private TableColumn<Invoice, String> colPaidTitle;
    @FXML private TableColumn<Invoice, String> colPaidFee;
    @FXML private TableColumn<Invoice, String> colPaidTime;

    private final AuthService authService = new AuthServiceImpl();
    private final InvoiceService invoiceService = new InvoiceServiceImpl();

    @FXML
    public void initialize() {
        colUnpaidId.setCellValueFactory(c -> new SimpleStringProperty("#" + c.getValue().getInvoiceId()));
        colUnpaidTitle.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getTitle()));
        colUnpaidFee.setCellValueFactory(c -> new SimpleStringProperty(UiFormat.money(c.getValue().getFee())));
        colUnpaidStatus.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getInvoiceStatus().name()));
        UiFormat.applyInvoiceStatusCell(colUnpaidStatus);

        colUnpaidAction.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getInvoiceStatus().name()));
        colUnpaidAction.setCellFactory(col -> new TableCell<>() {
            private final Button reportBtn = new Button("Report Paid");
            {
                reportBtn.getStyleClass().add("btn-dark");
                reportBtn.setOnAction(e -> {
                    Invoice inv = getTableView().getItems().get(getIndex());
                    reportInvoiceNow(inv);
                });
            }

            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                if (empty || item == null) {
                    setGraphic(null);
                    setText(null);
                } else if (InvoiceStatus.UNPAID.name().equals(item)) {
                    setText(null);
                    setGraphic(reportBtn);
                } else {
                    setGraphic(null);
                    setText("Waiting...");
                }
            }
        });

        colPaidTitle.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getTitle()));
        colPaidFee.setCellValueFactory(c -> new SimpleStringProperty(UiFormat.money(c.getValue().getFee())));
        colPaidTime.setCellValueFactory(c -> new SimpleStringProperty(UiFormat.timestamp(c.getValue().getPaidTime())));
    }

    @Override
    public void refresh() {
        Account acc = Session.getAccount();
        if (acc == null) {
            return;
        }
        try {
            Optional<Student> studentOpt = authService.getStudentProfile(acc.getId());
            if (studentOpt.isEmpty()) {
                return;
            }
            String studentId = studentOpt.get().getStudentId();

            List<Invoice> toPayOrPending = new ArrayList<>();
            List<Invoice> paid = new ArrayList<>();
            long totalDue = 0;

            for (Invoice inv : invoiceService.getInvoicesByStudent(studentId)) {
                if (inv.getInvoiceStatus() == InvoiceStatus.PAID) {
                    paid.add(inv);
                } else {
                    toPayOrPending.add(inv);
                    if (inv.getInvoiceStatus() == InvoiceStatus.UNPAID) {
                        totalDue += inv.getFee();
                    }
                }
            }

            unpaidInvoicesTable.setItems(FXCollections.observableArrayList(toPayOrPending));
            paidInvoicesTable.setItems(FXCollections.observableArrayList(paid));
            unpaidCountBadge.setText(String.valueOf(toPayOrPending.size()));
            totalUnpaidAmountLabel.setText("Total Due: " + UiFormat.money(totalDue) + " VND");
        } catch (ServiceException e) {
            paymentStatusLabel.setStyle("-fx-text-fill: #C62828;");
            paymentStatusLabel.setText(e.getMessage());
        }
    }

    @FXML
    private void handlePaySelected() {
        Invoice selected = unpaidInvoicesTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            paymentStatusLabel.setStyle("-fx-text-fill: #C62828;");
            paymentStatusLabel.setText("Select an unpaid invoice first.");
            return;
        }
        reportInvoiceNow(selected);
    }

    private void reportInvoiceNow(Invoice invoice) {
        try {
            invoiceService.reportPayment(invoice.getInvoiceId());
            paymentStatusLabel.setStyle("-fx-text-fill: #2E7D32;");
            paymentStatusLabel.setText("Reported payment for #" + invoice.getInvoiceId() + " (Pending Confirmation).");
            refresh();
        } catch (ServiceException e) {
            paymentStatusLabel.setStyle("-fx-text-fill: #C62828;");
            paymentStatusLabel.setText(e.getMessage());
        }
    }
}
