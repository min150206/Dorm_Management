package com.dorm.ui.controller;

import com.dorm.exception.ServiceException;

import com.dorm.model.Contract;
import com.dorm.model.Invoice;
import com.dorm.model.Request;
import com.dorm.model.Room;
import com.dorm.model.RoomType;
import com.dorm.model.Student;
import com.dorm.model.enums.ContractStatus;
import com.dorm.model.enums.RequestStatus;
import com.dorm.model.enums.RoomStatus;

import com.dorm.service.ContractService;
import com.dorm.service.InvoiceService;
import com.dorm.service.RequestService;
import com.dorm.service.RoomService;
import com.dorm.service.StudentService;
import com.dorm.service.impl.ContractServiceImpl;
import com.dorm.service.impl.InvoiceServiceImpl;
import com.dorm.service.impl.RequestServiceImpl;
import com.dorm.service.impl.RoomServiceImpl;
import com.dorm.service.impl.StudentServiceImpl;

import com.dorm.util.Session;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.util.StringConverter;

import java.sql.Date;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

public class AdminRoomDetailController implements Refreshable {

    @FXML private Button backBtn;
    @FXML private Label detailRoomHeaderLabel;
    @FXML private Label detailRoomSubLabel;
    @FXML private ComboBox<RoomStatus> roomStatusCombo;
    @FXML private Button saveRoomStatusBtn;

    @FXML private Button kickResidentBtn;
    @FXML private TableView<Student> residentsTable;
    @FXML private TableColumn<Student, String> colResStudentId;
    @FXML private TableColumn<Student, String> colResFullName;
    @FXML private TableColumn<Student, String> colResGender;
    @FXML private TableColumn<Student, String> colResPhone;
    @FXML private TableColumn<Student, String> colResStartDate;
    @FXML private TableColumn<Student, String> colResEndDate;

    @FXML private ComboBox<Student> unassignedStudentCombo;
    @FXML private DatePicker contractStartPicker;
    @FXML private DatePicker contractEndPicker;
    @FXML private Button addResidentBtn;
    @FXML private Label residentActionStatusLabel;

    @FXML private Label roomDetailIssueBadge;
    @FXML private TableView<Request> roomIssuesTable;
    @FXML private TableColumn<Request, String> colRoomIssueStudent;
    @FXML private TableColumn<Request, String> colRoomIssueTitle;
    @FXML private TableColumn<Request, String> colRoomIssueStatus;
    @FXML private Label selectedIssueDescLabel;
    @FXML private Button markProcessingBtn;
    @FXML private Button markResolvedBtn;

    @FXML private Button markInvoicePaidBtn;
    @FXML private TableView<Invoice> roomPaymentsTable;
    @FXML private TableColumn<Invoice, String> colPayStudent;
    @FXML private TableColumn<Invoice, String> colPayTitle;
    @FXML private TableColumn<Invoice, String> colPayFee;
    @FXML private TableColumn<Invoice, String> colPayStatus;
    @FXML private ComboBox<Contract> billResidentContractCombo;
    @FXML private TextField billTitleInput;
    @FXML private TextField billFeeInput;
    @FXML private Button createBillBtn;

    private final RoomService roomService = new RoomServiceImpl();
    private final StudentService studentService = new StudentServiceImpl();
    private final ContractService contractService = new ContractServiceImpl();
    private final RequestService requestService = new RequestServiceImpl();
    private final InvoiceService invoiceService = new InvoiceServiceImpl();

    private int roomId;
    private Room currentRoom;
    private Runnable backAction;
    private final Map<String, Contract> activeContractByStudent = new HashMap<>();
    private final Map<Integer, String> studentIdByContractId = new HashMap<>();

    public void setup(int roomId, Runnable backAction) {
        this.roomId = roomId;
        this.backAction = backAction;
    }

    @FXML
    public void initialize() {
        roomStatusCombo.setItems(FXCollections.observableArrayList(RoomStatus.values()));
        contractStartPicker.setValue(LocalDate.now());
        contractEndPicker.setValue(LocalDate.now().plusMonths(6));

        unassignedStudentCombo.setConverter(new StringConverter<>() {
            @Override
            public String toString(Student s) {
                return s == null ? "" : s.getStudentId() + " - " + s.getFullName();
            }

            @Override
            public Student fromString(String s) {
                return null;
            }
        });

        billResidentContractCombo.setConverter(new StringConverter<>() {
            @Override
            public String toString(Contract c) {
                return c == null ? "" : c.getStudentId();
            }

            @Override
            public Contract fromString(String s) {
                return null;
            }
        });

        colResStudentId.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getStudentId()));
        colResFullName.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getFullName()));
        colResGender.setCellValueFactory(c -> new SimpleStringProperty(
                c.getValue().getGender() != null ? c.getValue().getGender().name() : "-"));
        colResPhone.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getPhone()));
        colResStartDate.setCellValueFactory(c -> {
            Contract ct = activeContractByStudent.get(c.getValue().getStudentId());
            return new SimpleStringProperty(ct != null ? ct.getStartDate().toString() : "-");
        });
        colResEndDate.setCellValueFactory(c -> {
            Contract ct = activeContractByStudent.get(c.getValue().getStudentId());
            return new SimpleStringProperty(ct != null ? ct.getEndDate().toString() : "-");
        });

        colRoomIssueStudent.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getStudentId()));
        colRoomIssueTitle.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getTitle()));
        colRoomIssueStatus.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getRequestStatus().name()));
        UiFormat.applyRequestStatusCell(colRoomIssueStatus);

        roomIssuesTable.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, selected) -> {
            if (selected != null) {
                selectedIssueDescLabel.setText(selected.getDescription());
            } else {
                selectedIssueDescLabel.setText("Select an issue above to read its description.");
            }
        });

        colPayStudent.setCellValueFactory(c -> new SimpleStringProperty(
                studentIdByContractId.getOrDefault(c.getValue().getContractId(), "-")));
        colPayTitle.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getTitle()));
        colPayFee.setCellValueFactory(c -> new SimpleStringProperty(UiFormat.money(c.getValue().getFee())));
        colPayStatus.setCellValueFactory(c -> new SimpleStringProperty(c.getValue().getInvoiceStatus().name()));
        UiFormat.applyInvoiceStatusCell(colPayStatus);
    }

    @Override
    public void refresh() {
        if (roomId <= 0) {
            return;
        }
        try {
            Optional<Room> roomOpt = roomService.getRoomById(roomId);
            if (roomOpt.isEmpty()) {
                detailRoomHeaderLabel.setText("Room not found");
                return;
            }
            currentRoom = roomOpt.get();
            roomStatusCombo.setValue(currentRoom.getRoomStatus());
            detailRoomHeaderLabel.setText("Dorm " + currentRoom.getBuilding() + " - Room " + currentRoom.getRoomNumber());

            Optional<RoomType> rtOpt = roomService.getRoomTypeById(currentRoom.getRoomTypeId());
            if (rtOpt.isPresent()) {
                RoomType rt = rtOpt.get();
                detailRoomSubLabel.setText("Type: " + rt.getTypeName()
                        + "  |  Occupancy: " + currentRoom.getCurrentOccupancy() + " / " + rt.getCapacity()
                        + "  |  Price: " + UiFormat.money(rt.getPrice()) + " VND");
            }

            // Contracts & residents for this room
            activeContractByStudent.clear();
            studentIdByContractId.clear();
            List<Contract> roomContracts = contractService.getContractsByRoom(roomId);
            List<Contract> activeContracts = new ArrayList<>();
            List<Invoice> roomInvoices = new ArrayList<>();

            for (Contract ct : roomContracts) {
                studentIdByContractId.put(ct.getId(), ct.getStudentId());
                if (ct.getContractStatus() == ContractStatus.ACTIVE) {
                    activeContractByStudent.put(ct.getStudentId(), ct);
                    activeContracts.add(ct);
                }
                roomInvoices.addAll(invoiceService.getInvoicesByContract(ct.getId()));
            }

            residentsTable.setItems(FXCollections.observableArrayList(studentService.getResidentsOfRoom(roomId)));
            unassignedStudentCombo.setItems(FXCollections.observableArrayList(studentService.getStudentsWithoutRoom()));
            billResidentContractCombo.setItems(FXCollections.observableArrayList(activeContracts));
            if (!activeContracts.isEmpty()) {
                billResidentContractCombo.getSelectionModel().selectFirst();
            }

            List<Request> requests = requestService.getRequestsByRoom(roomId);
            roomIssuesTable.setItems(FXCollections.observableArrayList(requests));
            roomDetailIssueBadge.setText(String.valueOf(requests.size()));

            roomPaymentsTable.setItems(FXCollections.observableArrayList(roomInvoices));
        } catch (ServiceException e) {
            residentActionStatusLabel.setStyle("-fx-text-fill: #C62828;");
            residentActionStatusLabel.setText(e.getMessage());
        }
    }

    @FXML
    private void handleBack() {
        if (backAction != null) {
            backAction.run();
        }
    }

    @FXML
    private void handleUpdateRoomStatus() {
        if (currentRoom == null || roomStatusCombo.getValue() == null) {
            return;
        }
        try {
            currentRoom.setRoomStatus(roomStatusCombo.getValue());
            roomService.updateRoom(currentRoom);
            refresh();
        } catch (ServiceException e) {
            new Alert(Alert.AlertType.ERROR, e.getMessage()).showAndWait();
        }
    }

    @FXML
    private void handleAddResident() {
        Student selected = unassignedStudentCombo.getValue();
        LocalDate start = contractStartPicker.getValue();
        LocalDate end = contractEndPicker.getValue();
        if (selected == null || start == null || end == null) {
            residentActionStatusLabel.setStyle("-fx-text-fill: #C62828;");
            residentActionStatusLabel.setText("Select a student, start date, and end date.");
            return;
        }
        try {
            contractService.createContract(selected.getStudentId(), roomId, Date.valueOf(start), Date.valueOf(end));
            residentActionStatusLabel.setStyle("-fx-text-fill: #2E7D32;");
            residentActionStatusLabel.setText("Assigned " + selected.getFullName() + " to room.");
            refresh();
        } catch (ServiceException e) {
            residentActionStatusLabel.setStyle("-fx-text-fill: #C62828;");
            residentActionStatusLabel.setText(e.getMessage());
        }
    }

    @FXML
    private void handleKickResident() {
        Student selected = residentsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            residentActionStatusLabel.setStyle("-fx-text-fill: #C62828;");
            residentActionStatusLabel.setText("Select a resident in the table to remove.");
            return;
        }
        try {
            contractService.cancelActiveContractByStudent(selected.getStudentId());
            residentActionStatusLabel.setStyle("-fx-text-fill: #2E7D32;");
            residentActionStatusLabel.setText("Removed " + selected.getFullName() + " from room.");
            refresh();
        } catch (ServiceException e) {
            residentActionStatusLabel.setStyle("-fx-text-fill: #C62828;");
            residentActionStatusLabel.setText(e.getMessage());
        }
    }

    @FXML
    private void handleMarkProcessing() {
        updateSelectedIssueStatus(RequestStatus.PROCESSING);
    }

    @FXML
    private void handleMarkResolved() {
        updateSelectedIssueStatus(RequestStatus.RESOLVED);
    }

    private void updateSelectedIssueStatus(RequestStatus targetStatus) {
        Request selected = roomIssuesTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            new Alert(Alert.AlertType.INFORMATION, "Select an issue first.").showAndWait();
            return;
        }
        try {
            requestService.resolveRequest(selected.getId(), Session.getAccount().getId(), targetStatus);
            refresh();
        } catch (ServiceException e) {
            new Alert(Alert.AlertType.ERROR, e.getMessage()).showAndWait();
        }
    }

    @FXML
    private void handleMarkInvoicePaid() {
        Invoice selected = roomPaymentsTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            new Alert(Alert.AlertType.INFORMATION, "Select an invoice first.").showAndWait();
            return;
        }
        try {
            invoiceService.payInvoice(selected.getId());
            refresh();
        } catch (ServiceException e) {
            new Alert(Alert.AlertType.ERROR, e.getMessage()).showAndWait();
        }
    }

    @FXML
    private void handleCreateBill() {
        Contract contract = billResidentContractCombo.getValue();
        if (contract == null) {
            new Alert(Alert.AlertType.WARNING, "Select an active resident first.").showAndWait();
            return;
        }
        try {
            long fee = Long.parseLong(billFeeInput.getText().trim());
            invoiceService.createInvoice(contract.getId(), billTitleInput.getText(), fee);
            billTitleInput.clear();
            billFeeInput.clear();
            refresh();
        } catch (NumberFormatException e) {
            new Alert(Alert.AlertType.WARNING, "Amount must be a valid number.").showAndWait();
        } catch (ServiceException e) {
            new Alert(Alert.AlertType.ERROR, e.getMessage()).showAndWait();
        }
    }
}
