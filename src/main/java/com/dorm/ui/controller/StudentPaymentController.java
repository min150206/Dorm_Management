package com.dorm.ui.controller;

import com.dorm.exception.ServiceException;

import com.dorm.model.Account;
import com.dorm.model.Contract;
import com.dorm.model.Invoice;
import com.dorm.model.Student;
import com.dorm.model.enums.InvoiceStatus;
import com.dorm.service.AuthService;
import com.dorm.service.ContractService;
import com.dorm.service.InvoiceService;
import com.dorm.service.impl.AuthServiceImpl;
import com.dorm.service.impl.ContractServiceImpl;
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
    @FXML private TableColumn<Invoice, String> colUnpaidAction;

    @FXML private Label totalUnpaidAmountLabel;
    @FXML private Label paymentStatusLabel;
    @FXML private Button paySelectedInvoiceBtn;

    @FXML private TableView<Invoice> paidInvoicesTable;
    @FXML private TableColumn<Invoice, String> colPaidTitle;
    @FXML private TableColumn<Invoice, String> colPaidFee;
    @FXML private TableColumn<Invoice, String> colPaidTime;

    private final AuthService authService = new AuthServiceImpl();
    private final ContractService contractService = new ContractServiceImpl();
    private final InvoiceService invoiceService = new InvoiceServiceImpl();

    @FXML
    public void initialize() {
        colUnpaidId.setCellValueFactory(c -> new SimpleStringProperty("#" + c.getValue().getInvoiceId()));
        colUnpaidTitle.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getTitle()));
        colUnpaidFee.setCellValueFactory(c -> new SimpleStringProperty(UiFormat.money(c.getValue().getFee())));

        // Renders a direct "Pay" button inside each unpaid row
        colUnpaidAction.setCellValueFactory(c -> new SimpleStringProperty("PAY"));
        colUnpaidAction.setCellFactory(col -> new TableCell<>() {
            private final Button payBtn = new Button("Pay");
            {
                payBtn.getStyleClass().add("btn-dark");
                payBtn.setOnAction(e -> {
                    Invoice inv = getTableView().getItems().get(getIndex());
                    payInvoiceNow(inv);
                });
            }

            @Override
            protected void updateItem(String item, boolean empty) {
                super.updateItem(item, empty);
                setGraphic(empty ? null : payBtn);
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
            List<Contract> contracts = contractService.getContractsByStudent(studentId);

            List<Invoice> unpaid = new ArrayList<>();
            List<Invoice> paid = new ArrayList<>();
            long totalDue = 0;

            for (Contract c : contracts) {
                for (Invoice inv : invoiceService.getInvoicesByContract(c.getContractId())) {
                    if (inv.getInvoiceStatus() == InvoiceStatus.UNPAID) {
                        unpaid.add(inv);
                        totalDue += inv.getFee();
                    } else {
                        paid.add(inv);
                    }
                }
            }

            unpaidInvoicesTable.setItems(FXCollections.observableArrayList(unpaid));
            paidInvoicesTable.setItems(FXCollections.observableArrayList(paid));
            unpaidCountBadge.setText(String.valueOf(unpaid.size()));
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
            paymentStatusLabel.setText("Select an invoice first.");
            return;
        }
        payInvoiceNow(selected);
    }

    private void payInvoiceNow(Invoice invoice) {
        try {
            invoiceService.payInvoice(invoice.getInvoiceId());
            paymentStatusLabel.setStyle("-fx-text-fill: #2E7D32;");
            paymentStatusLabel.setText("Paid #" + invoice.getInvoiceId() + "!");
            refresh();
        } catch (ServiceException e) {
            paymentStatusLabel.setStyle("-fx-text-fill: #C62828;");
            paymentStatusLabel.setText(e.getMessage());
        }
    }
}
