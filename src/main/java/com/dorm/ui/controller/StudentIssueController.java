package com.dorm.ui.controller;

import com.dorm.exception.ServiceException;
import com.dorm.model.Account;
import com.dorm.model.Contract;
import com.dorm.model.Request;
import com.dorm.model.Room;
import com.dorm.model.Student;
import com.dorm.model.enums.RequestStatus;
import com.dorm.model.enums.RequestType;
import com.dorm.service.AuthService;
import com.dorm.service.ContractService;
import com.dorm.service.RequestService;
import com.dorm.service.RoomService;
import com.dorm.service.impl.AuthServiceImpl;
import com.dorm.service.impl.ContractServiceImpl;
import com.dorm.service.impl.RequestServiceImpl;
import com.dorm.service.impl.RoomServiceImpl;
import com.dorm.util.Session;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class StudentIssueController implements Refreshable {

    @FXML private Label currentRoomHintLabel;
    @FXML private ComboBox<RequestType> requestTypeCombo;
    @FXML private TextField issueTitleInput;
    @FXML private TextArea issueDescriptionInput;
    @FXML private Label submitStatusLabel;
    @FXML private Button submitIssueBtn;

    @FXML private ComboBox<String> issueStatusFilterCombo;
    @FXML private TableView<Request> roomIssuesTable;
    @FXML private TableColumn<Request, String> colReqType;
    @FXML private TableColumn<Request, String> colReqTitle;
    @FXML private TableColumn<Request, String> colReqDescription;
    @FXML private TableColumn<Request, String> colReqTime;
    @FXML private TableColumn<Request, String> colReqStatus;

    private final AuthService authService = new AuthServiceImpl();
    private final ContractService contractService = new ContractServiceImpl();
    private final RoomService roomService = new RoomServiceImpl();
    private final RequestService requestService = new RequestServiceImpl();

    private String currentStudentId;
    private Integer currentRoomId;
    private List<Request> myRequests = new ArrayList<>();

    @FXML
    public void initialize() {
        requestTypeCombo.setItems(FXCollections.observableArrayList(RequestType.values()));
        requestTypeCombo.getSelectionModel().selectFirst();

        issueStatusFilterCombo.setItems(FXCollections.observableArrayList(
                "All Statuses",
                RequestStatus.PENDING.name(),
                RequestStatus.PROCESSING.name(),
                RequestStatus.RESOLVED.name(),
                RequestStatus.REJECTED.name()
        ));
        issueStatusFilterCombo.getSelectionModel().selectFirst();
        issueStatusFilterCombo.setOnAction(e -> applyFilter());

        colReqType.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getRequestType().name()));
        colReqTitle.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getTitle()));
        colReqDescription.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getDescription()));
        colReqTime.setCellValueFactory(cell -> new SimpleStringProperty(UiFormat.timestamp(cell.getValue().getRequestedTime())));
        colReqStatus.setCellValueFactory(cell -> new SimpleStringProperty(cell.getValue().getRequestStatus().name()));
        UiFormat.applyRequestStatusCell(colReqStatus);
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
                currentRoomHintLabel.setText("Student profile not found.");
                submitIssueBtn.setDisable(true);
                return;
            }
            currentStudentId = studentOpt.get().getStudentId();

            Optional<Contract> contractOpt = contractService.getActiveContractByStudent(currentStudentId);
            if (contractOpt.isEmpty()) {
                currentRoomId = null;
                currentRoomHintLabel.setText("You do not have an active room yet.");
                submitIssueBtn.setDisable(true);
            } else {
                currentRoomId = contractOpt.get().getRoomId();
                submitIssueBtn.setDisable(false);
                Optional<Room> roomOpt = roomService.getRoomById(currentRoomId);
                roomOpt.ifPresent(r -> currentRoomHintLabel.setText("Room: Dorm " + r.getBuilding() + " - " + r.getRoomNumber()));
            }

            myRequests = requestService.getRequestsByStudent(currentStudentId);
            applyFilter();
        } catch (ServiceException e) {
            submitStatusLabel.setStyle("-fx-text-fill: #C62828;");
            submitStatusLabel.setText(e.getMessage());
        }
    }

    private void applyFilter() {
        String filter = issueStatusFilterCombo.getValue();
        if (filter == null || "All Statuses".equals(filter)) {
            roomIssuesTable.setItems(FXCollections.observableArrayList(myRequests));
            return;
        }
        List<Request> filtered = new ArrayList<>();
        for (Request r : myRequests) {
            if (r.getRequestStatus().name().equals(filter)) {
                filtered.add(r);
            }
        }
        roomIssuesTable.setItems(FXCollections.observableArrayList(filtered));
    }

    @FXML
    private void handleSubmitIssue() {
        if (currentStudentId == null || currentRoomId == null) {
            submitStatusLabel.setStyle("-fx-text-fill: #C62828;");
            submitStatusLabel.setText("You must be assigned to a room first.");
            return;
        }

        try {
            requestService.submitRequest(
                    currentStudentId,
                    currentRoomId,
                    requestTypeCombo.getValue(),
                    issueTitleInput.getText(),
                    issueDescriptionInput.getText()
            );
            issueTitleInput.clear();
            issueDescriptionInput.clear();
            submitStatusLabel.setStyle("-fx-text-fill: #2E7D32;");
            submitStatusLabel.setText("Request submitted successfully.");
            refresh();
        } catch (ServiceException e) {
            submitStatusLabel.setStyle("-fx-text-fill: #C62828;");
            submitStatusLabel.setText(e.getMessage());
        }
    }
}
