package com.dorm.ui.controller;

import com.dorm.exception.ServiceException;
import com.dorm.model.Contract;
import com.dorm.model.Invoice;
import com.dorm.model.Room;
import com.dorm.model.enums.InvoiceStatus;
import com.dorm.service.ContractService;
import com.dorm.service.InvoiceService;
import com.dorm.service.RoomService;
import com.dorm.service.impl.ContractServiceImpl;
import com.dorm.service.impl.InvoiceServiceImpl;
import com.dorm.service.impl.RoomServiceImpl;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.util.StringConverter;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class AdminPaymentController implements Refreshable {

    @FXML private ComboBox<String> paymentFilterCombo;
    @FXML private TableView<Invoice> adminInvoicesTable;
    @FXML private TableColumn<Invoice, String> colInvId;
    @FXML private TableColumn<Invoice, String> colInvRoom;
    @FXML private TableColumn<Invoice, String> colInvStudent;
    @FXML private TableColumn<Invoice, String> colInvTitle;
    @FXML private TableColumn<Invoice, String> colInvFee;
    @FXML private TableColumn<Invoice, String> colInvStatus;

    @FXML private Label unpaidSummaryLabel;
    @FXML private Button openDebtorRoomBtn;
    @FXML private Button rejectPaymentBtn;
    @FXML private Button confirmPaidBtn;

    @FXML private ComboBox<Contract> activeContractCombo;
    @FXML private TextField newInvoiceTitleInput;
    @FXML private TextField newInvoiceFeeInput;
    @FXML private Label invoiceFormStatusLabel;
    @FXML private Button createInvoiceBtn;

    private final InvoiceService invoiceService = new InvoiceServiceImpl();
    private final ContractService contractService = new ContractServiceImpl();
    private final RoomService roomService = new RoomServiceImpl();

    private AdminLayoutController layoutController;
    private final Map<Integer, Contract> contractById = new HashMap<>();
    private final Map<Integer, Room> roomById = new HashMap<>();

    public void setLayoutController(AdminLayoutController layoutController) {
        this.layoutController = layoutController;
    }

    @FXML
    public void initialize() {
        paymentFilterCombo.setItems(FXCollections.observableArrayList(
                "All Invoices",
                "Unpaid Only",
                "Pending Confirmation",
                "Paid Only"
        ));
        paymentFilterCombo.getSelectionModel().selectFirst();
        paymentFilterCombo.setOnAction(e -> renderInvoices());

        activeContractCombo.setConverter(new StringConverter<>() {
            @Override
            public String toString(Contract c) {
                if (c == null) {
                    return "";
                }
                Room r = roomById.get(c.getRoomId());
                String roomLabel = r != null ? r.getBuilding() + "-" + r.getRoomNumber() : "Room #" + c.getRoomId();
                return c.getStudentId() + " (" + roomLabel + ")";
            }

            @Override
            public Contract fromString(String s) {
                return null;
            }
        });

        colInvId.setCellValueFactory(c -> new SimpleStringProperty("#" + c.getValue().getInvoiceId()));
        colInvRoom.setCellValueFactory(c -> {
            Contract ct = contractById.get(c.getValue().getContractId());
            Room r = ct != null ? roomById.get(ct.getRoomId()) : null;
            return new SimpleStringProperty(r != null ? r.getBuilding() + " - " + r.getRoomNumber() : "-");
        });
        colInvStudent.setCellValueFactory(c -> {
            Contract ct = contractById.get(c.getValue().getContractId());
            return new SimpleStringProperty(ct != null ? ct.getStudentId() : "-");
        });
        colInvTitle.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getTitle()));
        colInvFee.setCellValueFactory(c -> new SimpleStringProperty(UiFormat.money(c.getValue().getFee())));
        colInvStatus.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getInvoiceStatus().name()));
        UiFormat.applyInvoiceStatusCell(colInvStatus);
    }

    @Override
    public void refresh() {
        try {
            roomById.clear();
            for (Room r : roomService.getAllRooms()) {
                roomById.put(r.getId(), r);
            }

            contractById.clear();
            for (Contract c : contractService.getAllContracts()) {
                contractById.put(c.getId(), c);
            }

            List<Contract> activeContracts = contractService.getActiveContracts();
            activeContractCombo.setItems(FXCollections.observableArrayList(activeContracts));
            if (!activeContracts.isEmpty() && activeContractCombo.getValue() == null) {
                activeContractCombo.getSelectionModel().selectFirst();
            }

            renderInvoices();
        } catch (ServiceException e) {
            invoiceFormStatusLabel.setStyle("-fx-text-fill: #C62828;");
            invoiceFormStatusLabel.setText(e.getMessage());
        }
    }

    private void renderInvoices() {
        try {
            String filter = paymentFilterCombo.getValue();
            List<Invoice> list;
            if ("Unpaid Only".equals(filter)) {
                list = invoiceService.getUnpaidInvoices();
            } else if ("Pending Confirmation".equals(filter)) {
                list = invoiceService.getInvoicesByStatus(InvoiceStatus.PENDING_CONFIRMATION);
            } else if ("Paid Only".equals(filter)) {
                list = invoiceService.getInvoicesByStatus(InvoiceStatus.PAID);
            } else {
                list = invoiceService.getAllInvoices();
            }
            adminInvoicesTable.setItems(FXCollections.observableArrayList(list));

            long unpaidTotal = 0;
            int unpaidCount = 0;
            for (Invoice inv : invoiceService.getUnpaidInvoices()) {
                unpaidCount++;
                unpaidTotal += inv.getFee();
            }
            unpaidSummaryLabel.setText(unpaidCount + " unpaid (" + UiFormat.money(unpaidTotal) + " VND)");
        } catch (ServiceException e) {
            invoiceFormStatusLabel.setStyle("-fx-text-fill: #C62828;");
            invoiceFormStatusLabel.setText(e.getMessage());
        }
    }

    @FXML
    private void handleConfirmPaid() {
        Invoice selected = adminInvoicesTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            invoiceFormStatusLabel.setStyle("-fx-text-fill: #C62828;");
            invoiceFormStatusLabel.setText("Select an invoice first.");
            return;
        }
        try {
            invoiceService.confirmPayment(selected.getId());
            invoiceFormStatusLabel.setStyle("-fx-text-fill: #2E7D32;");
            invoiceFormStatusLabel.setText("Confirmed invoice #" + selected.getId() + " as PAID.");
            refresh();
        } catch (ServiceException e) {
            invoiceFormStatusLabel.setStyle("-fx-text-fill: #C62828;");
            invoiceFormStatusLabel.setText(e.getMessage());
        }
    }

    @FXML
    private void handleRejectPayment() {
        Invoice selected = adminInvoicesTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            invoiceFormStatusLabel.setStyle("-fx-text-fill: #C62828;");
            invoiceFormStatusLabel.setText("Select a pending invoice first.");
            return;
        }
        try {
            invoiceService.rejectPayment(selected.getId());
            invoiceFormStatusLabel.setStyle("-fx-text-fill: #2E7D32;");
            invoiceFormStatusLabel.setText("Rejected payment report for invoice #" + selected.getId() + ".");
            refresh();
        } catch (ServiceException e) {
            invoiceFormStatusLabel.setStyle("-fx-text-fill: #C62828;");
            invoiceFormStatusLabel.setText(e.getMessage());
        }
    }

    @FXML
    private void handleOpenRoomDetail() {
        Invoice selected = adminInvoicesTable.getSelectionModel().getSelectedItem();
        if (selected == null || layoutController == null) {
            invoiceFormStatusLabel.setStyle("-fx-text-fill: #C62828;");
            invoiceFormStatusLabel.setText("Select an invoice row to inspect its room.");
            return;
        }
        Contract ct = contractById.get(selected.getContractId());
        if (ct != null) {
            layoutController.openRoomDetail(ct.getRoomId(), layoutController::showPayments);
        }
    }

    @FXML
    private void handleCreateInvoice() {
        Contract contract = activeContractCombo.getValue();
        if (contract == null) {
            invoiceFormStatusLabel.setStyle("-fx-text-fill: #C62828;");
            invoiceFormStatusLabel.setText("Select an active contract.");
            return;
        }
        try {
            long fee = Long.parseLong(newInvoiceFeeInput.getText().trim());
            invoiceService.createInvoice(contract.getId(), newInvoiceTitleInput.getText(), fee);
            newInvoiceTitleInput.clear();
            newInvoiceFeeInput.clear();
            invoiceFormStatusLabel.setStyle("-fx-text-fill: #2E7D32;");
            invoiceFormStatusLabel.setText("Invoice created successfully.");
            refresh();
        } catch (NumberFormatException e) {
            invoiceFormStatusLabel.setStyle("-fx-text-fill: #C62828;");
            invoiceFormStatusLabel.setText("Amount must be a valid number.");
        } catch (ServiceException e) {
            invoiceFormStatusLabel.setStyle("-fx-text-fill: #C62828;");
            invoiceFormStatusLabel.setText(e.getMessage());
        }
    }
}
